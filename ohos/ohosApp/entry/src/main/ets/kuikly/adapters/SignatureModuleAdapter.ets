import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
import { fileIo as fs, picker } from '@kit.CoreFileKit';
import { buffer } from '@kit.ArkTS';
import { hilog } from '@kit.PerformanceAnalysisKit';
import { common } from '@kit.AbilityKit';

/**
 * Kuikly 自定义 Module：KRSignatureModule 的鸿蒙 ArkTS 实现。
 * 与 ohos/kuikly-shared/.../SignatureNativeModule.kt 的 moduleName() 严格一致。
 *
 * 文件选择、文件读取与 HAP 签名识别（纯 KMP 核心）在此完整可用；
 * JKS 密码深度校验与 HAP CMS 签名需要鸿蒙侧加密库（CryptoArchitectureKit / OpenSSL NAPI），
 * 已预留 verifyJks / signHap 入口，可按项目安全要求接入。
 */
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
        this.verifyJks(args, callback);
        return null;
      case 'readFileBase64':
        return this.readFileBase64(args);
      case 'signHap':
        this.signHap(args, callback);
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
        fileSuffixFilters: ['.jks', '.keystore', '.bks'],
      });
      const path = result && result.length > 0 ? result[0] : '';
      callback?.({ path });
    } catch (err) {
      hilog.error(0x30, 'FileHarbor', 'pickJksFile failed: %{public}s', JSON.stringify(err));
      callback?.({ path: '' });
    }
  }

  private verifyJks(args: Record<string, Object>, callback: KuiklyRenderCallback | null): void {
    const path = String(args['filePath'] ?? '');
    const storePwd = String(args['storePassword'] ?? '');
    const keyPwd = String(args['keyPassword'] ?? '');
    const alias = String(args['alias'] ?? '');
    let ok = false;
    try {
      if (path.length > 0 && storePwd.length > 0 && alias.length > 0) {
        const file = fs.openSync(path, fs.OpenMode.READ_ONLY);
        const stat = fs.statSync(file.fd);
        const head = new ArrayBuffer(4);
        fs.readSync(file.fd, head, { offset: 0, length: 4 });
        fs.closeSync(file);
        const bytes = new Uint8Array(head);
        const magic = ((bytes[0] << 24) | (bytes[1] << 16) | (bytes[2] << 8) | bytes[3]) >>> 0;
        // JKS: 0xFEEDFEED, PKCS#12: 0x3082xxxx
        ok = stat.size > 64 && (magic === 0xFEEDFEED || (bytes[0] === 0x30 && bytes[1] === 0x82));
      }
    } catch (err) {
      hilog.error(0x30, 'FileHarbor', 'verifyJks failed: %{public}s', JSON.stringify(err));
    }
    callback?.({ ok });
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

  private signHap(args: Record<string, Object>, callback: KuiklyRenderCallback | null): void {
    const inputPath = String(args['inputPath'] ?? '');
    const outputPath = String(args['outputPath'] ?? '');
    hilog.info(0x30, 'FileHarbor', 'signHap requested: %{public}s -> %{public}s', inputPath, outputPath);
    callback?.({
      ok: false,
      message: 'HAP signing on OHOS requires CryptoArchitectureKit / OpenSSL NAPI integration',
    });
  }
}
