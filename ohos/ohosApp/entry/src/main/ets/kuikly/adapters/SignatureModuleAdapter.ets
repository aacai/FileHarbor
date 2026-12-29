import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
import { fileIo as fs, picker } from '@kit.CoreFileKit';
import { buffer } from '@kit.ArkTS';
import { hilog } from '@kit.PerformanceAnalysisKit';
import { common } from '@kit.AbilityKit';

import Napi from 'libkuikly_entry.so';

interface PackageRequest {
  operation: string;
  key: Record<string, Object>;
  input: string;
  output: string;
  member: string;
  replacement: string;
  profileDir: string;
  profilePath?: string;
}

export class SignatureModuleAdapter extends KuiklyRenderBaseModule {
  static readonly MODULE_NAME = 'KRSignatureModule';

  syncMode(): boolean {
    return true;
  }

  call(method: string, params: KRAny, callback: KuiklyRenderCallback | null): KRAny {
    const args = typeof params === 'string' ? this.parseObject(params) : (params as Record<string, Object>);
    switch (method) {
      case 'pickJksFile':
        this.pickJksFile(callback);
        return null;
      case 'verifyJks':
        this.runJob('verify', args, callback);
        return null;
      case 'readFileBase64':
        return this.readFileBase64(args);
      case 'signHap':
        this.runJob('sign', args, callback);
        return null;
      case 'listProfiles':
      case 'importProfile':
      case 'deleteProfile':
      case 'replace':
      case 'smali':
        this.runJob(method, args, callback);
        return null;
      default:
        return null;
    }
  }

  private parseObject(raw: string): Record<string, Object> {
    try {
      return JSON.parse(raw) as Record<string, Object>;
    } catch (e) {
      return {};
    }
  }

  private async pickJksFile(callback: KuiklyRenderCallback | null): Promise<void> {
    try {
      const context = AppStorage.get<common.UIAbilityContext>('abilityContext');
      if (!context) {
        throw new Error('abilityContext not initialized');
      }
      const documentPicker = new picker.DocumentViewPicker(context);
      const result = await documentPicker.select({
        maxSelectNumber: 1,
        fileSuffixFilters: ['.jks', '.keystore', '.p12', '.pfx'],
      });
      const path = result && result.length > 0 ? result[0] : '';
      callback?.({ path });
    } catch (err) {
      hilog.error(0x30, 'FileHarbor', 'pickJksFile failed: %{public}s', JSON.stringify(err));
      callback?.({ path: '' });
    }
  }

  private readFileBase64(args: Record<string, Object>): string {
    const path = String(args['path'] ?? '');
    try {
      const file = fs.openSync(path, fs.OpenMode.READ_ONLY);
      const stat = fs.statSync(file.fd);
      const data = new ArrayBuffer(stat.size);
      fs.readSync(file.fd, data, { offset: 0, length: stat.size });
      fs.closeSync(file);
      return JSON.stringify({ base64: buffer.from(data).toString('base64') });
    } catch (err) {
      hilog.error(0x30, 'FileHarbor', 'readFileBase64 failed: %{public}s', JSON.stringify(err));
      return JSON.stringify({ base64: '' });
    }
  }

  private async runJob(operation: string, args: Record<string, Object>, callback: KuiklyRenderCallback | null): Promise<void> {
    let keyFile: fs.File | undefined = undefined;
    let profileFile: fs.File | undefined = undefined;
    try {
      const key = operation === 'verify' ? args : this.parseObject(String(args['key'] ?? '{}'));
      const uri = String(key['filePath'] ?? '');
      if (uri.startsWith('file://')) {
        keyFile = fs.openSync(uri, fs.OpenMode.READ_ONLY);
        key['filePath'] = '/proc/self/fd/' + keyFile.fd;
      }
      let output = '';
      if (operation === 'smali') {
        const ctx = AppStorage.get<common.UIAbilityContext>('abilityContext');
        if (!ctx) throw new Error('Missing application context');
        const dir = ctx.cacheDir + '/fh_extract';
        if (!fs.accessSync(dir)) fs.mkdirSync(dir, true);
        output = dir + '/' + Date.now() + '_' + Math.floor(Math.random() * 100000) + '_smali.java';
      }
      const context = AppStorage.get<common.UIAbilityContext>('abilityContext');
      const job: PackageRequest = {
        operation: operation, key: key, input: String(args['inputPath'] ?? ''), output: output,
        member: String(args['member'] ?? ''), replacement: String(args['replacement'] ?? ''),
        profileDir: context?.filesDir ?? ''
      };
      let result: Record<string, Object> = {};
      if (operation !== 'importProfile') {
        result = JSON.parse(await Napi.fhPackageJob(JSON.stringify(job))) as Record<string, Object>;
      }
      if ((operation === 'importProfile' || (operation === 'sign' && result['pickProfile'] === true)) && context) {
        const chooser = new picker.DocumentViewPicker(context);
        const files = await chooser.select({ maxSelectNumber: 1, fileSuffixFilters: ['.p7b'] });
        if (!files.length) {
          callback?.({ ok: false, message: '已取消选择' });
          return;
        }
        profileFile = fs.openSync(files[0], fs.OpenMode.READ_ONLY);
        job.profilePath = '/proc/self/fd/' + profileFile.fd;
        result = JSON.parse(await Napi.fhPackageJob(JSON.stringify(job))) as Record<string, Object>;
      }
      callback?.(result);
    } catch (_) {
      callback?.({ ok: false, message: '操作失败，请检查文件访问权限' });
    } finally {
      if (profileFile) fs.closeSync(profileFile);
      if (keyFile) fs.closeSync(keyFile);
    }
  }
}
