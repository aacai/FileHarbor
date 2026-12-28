import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
import { scanBarcode, generateBarcode } from '@kit.ScanKit';
import { scanCore } from '@kit.ScanKit';
import { image } from '@kit.ImageKit';
import common from '@ohos.app.ability.common';
import { fileIo as fs } from '@kit.CoreFileKit';
import { hilog } from '@kit.PerformanceAnalysisKit';

const TAG = 'FileHarborScan';

/**
 * Kuikly 自定义 Module：KRScanModule 的鸿蒙 ArkTS 实现。
 * 基于 @kit.ScanKit 的 scanBarcode（默认 UI 扫码，系统预授相机权限）与
 * generateBarcode（生成 QR_CODE 等码图，经 @kit.ImageKit ImagePacker 保存为 PNG）。
 * 与 ScanNativeModule.kt 的 moduleName() 严格一致。
 */
export class ScanModuleAdapter extends KuiklyRenderBaseModule {
  static readonly MODULE_NAME = 'KRScanModule';

  syncMode(): boolean {
    return true;
  }

  call(method: string, params: KRAny, callback: KuiklyRenderCallback | null): KRAny {
    const args = typeof params === 'string' ? this.parseObject(params) : (params as Record<string, Object>);
    switch (method) {
      case 'startScan':
        this.startScan(callback);
        return null;
      case 'generateBarcode':
        this.generateBarcode(
          String(args['content'] ?? ''),
          String(args['outPath'] ?? ''),
          Number(args['width'] ?? 600),
          Number(args['height'] ?? 600),
          callback,
        );
        return null;
      default:
        return null;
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

  private getContext(): common.UIAbilityContext | undefined {
    return AppStorage.get<common.UIAbilityContext>('abilityContext');
  }

  private async startScan(callback: KuiklyRenderCallback | null): Promise<void> {
    const ctx = this.getContext();
    if (!ctx) {
      callback?.({ ok: false, message: '无法获取 AbilityContext' });
      return;
    }
    try {
      const result: scanBarcode.ScanResult = await scanBarcode.startScanForResult(ctx);
      callback?.({ ok: true, value: result.originalValue, scanType: result.scanType });
    } catch (err) {
      hilog.error(0x30, TAG, 'startScan failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async generateBarcode(
    content: string,
    outPath: string,
    width: number,
    height: number,
    callback: KuiklyRenderCallback | null,
  ): Promise<void> {
    if (!content || !outPath) {
      callback?.({ ok: false, message: '内容或输出路径为空' });
      return;
    }
    try {
      const parent = outPath.substring(0, outPath.lastIndexOf('/'));
      if (parent) fs.mkdirSync(parent, true);
      const opts: generateBarcode.CreateOptions = {
        scanType: scanCore.ScanType.QR_CODE,
        width: width,
        height: height,
      };
      const pixelMap: image.PixelMap = await generateBarcode.createBarcode(content, opts);
      const file = fs.openSync(outPath, fs.OpenMode.CREATE | fs.OpenMode.TRUNC | fs.OpenMode.WRITE_ONLY);
      try {
        const packer = image.createImagePacker();
        const packing: image.PackingOption = { format: 'image/png', quality: 100 };
        await packer.packToFile(pixelMap, file.fd, packing);
        packer.release();
      } finally {
        fs.closeSync(file);
        await pixelMap.release();
      }
      callback?.({ ok: true, outPath });
    } catch (err) {
      hilog.error(0x30, TAG, 'generateBarcode failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }
}
