import { IKuiklyViewDelegate, IKuiklyRenderViewLifecycleCallback, KRRenderViewExportCreator, KRRenderModuleExportCreator } from '@kuikly-open/render';
import { hilog } from '@kit.PerformanceAnalysisKit';

export class KuiklyViewDelegate extends IKuiklyViewDelegate {
  getCustomRenderViewCreatorRegisterMap(): Map<string, KRRenderViewExportCreator> {
    return new Map<string, KRRenderViewExportCreator>();
  }

  getCustomRenderModuleCreatorRegisterMap(): Map<string, KRRenderModuleExportCreator> {
    return new Map<string, KRRenderModuleExportCreator>();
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
