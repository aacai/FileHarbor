import { IKuiklyViewDelegate, IKuiklyRenderViewLifecycleCallback, KRRenderViewExportCreator, KRRenderModuleExportCreator } from '@kuikly-open/render';
import { hilog } from '@kit.PerformanceAnalysisKit';
import { SignatureModuleAdapter } from './adapters/SignatureModuleAdapter';
import { FileManagerModuleAdapter } from './adapters/FileManagerModuleAdapter';
import { DownloadModuleAdapter } from './adapters/DownloadModuleAdapter';

export class KuiklyViewDelegate extends IKuiklyViewDelegate {
  getCustomRenderViewCreatorRegisterMap(): Map<string, KRRenderViewExportCreator> {
    return new Map<string, KRRenderViewExportCreator>();
  }

  getCustomRenderModuleCreatorRegisterMap(): Map<string, KRRenderModuleExportCreator> {
    return new Map<string, KRRenderModuleExportCreator>([
      [SignatureModuleAdapter.MODULE_NAME, () => new SignatureModuleAdapter()],
      [FileManagerModuleAdapter.MODULE_NAME, () => new FileManagerModuleAdapter()],
      [DownloadModuleAdapter.MODULE_NAME, () => new DownloadModuleAdapter()],
    ]);
  }

  getKuiklyRenderViewLifecycleCallback(): IKuiklyRenderViewLifecycleCallback | null {
    return new FileHarborLifecycleCallback();
  }
}

class FileHarborLifecycleCallback implements IKuiklyRenderViewLifecycleCallback {
  onInit(): void {
    hilog.debug(0x30, 'FileHarbor', 'Kuikly onInit');
  }

  onInitCoreStart(): void {
    hilog.debug(0x30, 'FileHarbor', 'Kuikly onInitCoreStart');
  }

  onInitCoreFinish(): void {
    hilog.debug(0x30, 'FileHarbor', 'Kuikly onInitCoreFinish');
  }

  onInitContextStart(): void {
    hilog.debug(0x30, 'FileHarbor', 'Kuikly onInitContextStart');
  }

  onInitContextFinish(): void {
    hilog.debug(0x30, 'FileHarbor', 'Kuikly onInitContextFinish');
  }

  onCreateInstanceStart(): void {
    hilog.debug(0x30, 'FileHarbor', 'Kuikly onCreateInstanceStart');
  }

  onCreateInstanceFinish(): void {
    hilog.debug(0x30, 'FileHarbor', 'Kuikly onCreateInstanceFinish');
  }

  onFirstFramePaint(): void {
    hilog.info(0x30, 'FileHarbor', 'Kuikly onFirstFramePaint');
  }
}
