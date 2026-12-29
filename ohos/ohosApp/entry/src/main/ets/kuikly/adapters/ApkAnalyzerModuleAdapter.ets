import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
import { common } from '@kit.AbilityKit';
import { fileIo as fs } from '@kit.CoreFileKit';
import Napi from 'libkuikly_entry.so';

/**
 * Kuikly 自定义 Module：KRApkAnalyzerModule 的鸿蒙 ArkTS 实现。
 * 底层为 Rust 库 fh_apk_rs（基于 Apache-2.0 的 apkscope，纯 Rust 零外部工具），
 * 经 C ABI + NAPI（libkuikly_entry.so）提供 DEX 类/成员浏览、Dalvik 指令反汇编、
 * APK 概览与 AXML 清单解码。与 ApkAnalyzerNativeModule.kt 的 moduleName() 严格一致。
 */
export class ApkAnalyzerModuleAdapter extends KuiklyRenderBaseModule {
  static readonly MODULE_NAME = 'KRApkAnalyzerModule';

  syncMode(): boolean {
    return true;
  }

  call(method: string, params: KRAny, callback: KuiklyRenderCallback | null): KRAny {
    const args = typeof params === 'string' ? this.parseObject(params) : (params as Record<string, Object>);
    let json: string;
    switch (method) {
      case 'dexJava':
        this.javaPreview(String(args['filePath'] ?? ''), String(args['descriptor'] ?? ''), callback);
        return null;
      case 'dexInfo':
        json = Napi.fhDexInfo(String(args['filePath'] ?? ''));
        break;
      case 'dexDisasm':
        json = Napi.fhDexDisasm(String(args['filePath'] ?? ''), String(args['descriptor'] ?? ''));
        break;
      case 'dexDisasmSmali':
        json = Napi.fhDexDisasmSmali(String(args['filePath'] ?? ''), String(args['descriptor'] ?? ''));
        break;
      case 'apkInfo':
        json = Napi.fhApkInfo(String(args['filePath'] ?? ''));
        break;
      case 'axmlText':
        json = Napi.fhAxmlText(String(args['filePath'] ?? ''));
        break;
      case 'arscText':
        json = Napi.fhArscText(String(args['filePath'] ?? ''));
        break;
      case 'smaliAssemble':
        json = Napi.fhSmaliAssemble(String(args['smaliText'] ?? ''), String(args['outPath'] ?? ''));
        break;
      case 'abcInfo':
        json = Napi.fhAbcInfo(String(args['filePath'] ?? ''));
        break;
      case 'abcDisasm':
        json = Napi.fhAbcDisasm(String(args['filePath'] ?? ''), String(args['filter'] ?? ''));
        break;
      case 'abcExport':
        json = Napi.fhAbcExport(String(args['filePath'] ?? ''), String(args['outPath'] ?? ''));
        break;
      case 'abcAssemble':
        json = Napi.fhAbcAssemble(String(args['paPath'] ?? ''), String(args['outPath'] ?? ''));
        break;
      case 'abcMethods':
        json = Napi.fhAbcMethods(String(args['filePath'] ?? ''), String(args['filter'] ?? ''));
        break;
      case 'abcPatch':
        json = Napi.fhAbcPatch(String(args['filePath'] ?? ''), String(args['patches'] ?? ''), String(args['outPath'] ?? ''));
        break;
      case 'extractMember':
        json = this.extractMember(String(args['filePath'] ?? ''), String(args['member'] ?? ''));
        break;
      default:
        return null;
    }
    try {
      callback?.(JSON.parse(json) as Record<string, Object>);
    } catch (e) {
      callback?.({ ok: false, message: '解析原生结果失败: ' + String(e) });
    }
    return null;
  }

  private previewDirectory(): string {
    const ctx = AppStorage.get<common.UIAbilityContext>('abilityContext');
    const base = ctx ? ctx.cacheDir : '/data/storage/el2/base/cache';
    const dir = base + '/fh_extract';
    if (!fs.accessSync(dir)) fs.mkdirSync(dir, true);
    this.expirePreviews(dir);
    return dir;
  }

  private async javaPreview(path: string, descriptor: string, callback: KuiklyRenderCallback | null): Promise<void> {
    let result: Record<string, Object>;
    try {
      const out = this.previewDirectory() + '/' + Date.now() + '_' + Math.floor(Math.random() * 100000) + '_class.java';
      const raw = await Napi.fhDexJava(path, descriptor, out);
      result = JSON.parse(raw) as Record<string, Object>;
      if (result['ok'] === true) result['path'] = out;
    } catch (e) {
      callback?.({ ok: false, message: String(e) });
      return;
    }
    callback?.(result);
  }

  private lastSweep: number = 0;

  private expirePreviews(dir: string): void {
    const now = Date.now();
    const hour = 3600000;
    if (now - this.lastSweep < hour) return;
    this.lastSweep = now;
    for (const name of fs.listFileSync(dir)) {
      if (!/^[0-9]{13}_[0-9]+_/.test(name) || now - Number(name.substring(0, 13)) < 24 * hour) continue;
      try {
        fs.unlinkSync(dir + '/' + name);
      } catch (_) {
        // A concurrent cache eviction may already have removed it.
      }
    }
  }

  /** 将包内条目解压到应用缓存目录下的专用临时目录，返回 { ok, path } 或 { ok: false, message }。 */
  private extractMember(filePath: string, member: string): string {
    if (!filePath || !member || member.startsWith('/') || member.includes('\u0000') ||
        member.includes('\\') || member.includes('//') || member.split('/').includes('.') || member.split('/').includes('..')) {
      return JSON.stringify({ ok: false, message: 'Invalid archive entry' });
    }
    try {
      const dir = this.previewDirectory();
      const leaf = member.substring(member.lastIndexOf('/') + 1).replace(/[^A-Za-z0-9._-]/g, '_').substring(0, 64);
      const out = dir + '/' + Date.now() + '_' + Math.floor(Math.random() * 100000) + '_' + (leaf || 'entry');
      const result = JSON.parse(Napi.fhExtractMember(filePath, member, out)) as Record<string, Object>;
      if (result['ok'] === true) {
        result['path'] = out;
      }
      return JSON.stringify(result);
    } catch (e) {
      return JSON.stringify({ ok: false, message: String(e) });
    }
  }

  private parseObject(raw: string): Record<string, Object> {
    try {
      const obj: Object = JSON.parse(raw);
      return obj as Record<string, Object>;
    } catch (e) {
      return {};
    }
  }
}
