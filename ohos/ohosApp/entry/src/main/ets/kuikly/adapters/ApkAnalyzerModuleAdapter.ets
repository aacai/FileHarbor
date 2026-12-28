import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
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

  private parseObject(raw: string): Record<string, Object> {
    try {
      const obj: Object = JSON.parse(raw);
      return obj as Record<string, Object>;
    } catch (e) {
      return {};
    }
  }
}
