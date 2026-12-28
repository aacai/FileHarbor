import { IKuiklyViewDelegate, IKuiklyRenderViewLifecycleCallback, KRRenderViewExportCreator, KRRenderModuleExportCreator } from '@kuikly-open/render';
import { hilog } from '@kit.PerformanceAnalysisKit';
import { SignatureModuleAdapter } from './adapters/SignatureModuleAdapter';
import { FileManagerModuleAdapter } from './adapters/FileManagerModuleAdapter';
import { DownloadModuleAdapter } from './adapters/DownloadModuleAdapter';
import { ArchiveModuleAdapter } from './adapters/ArchiveModuleAdapter';
import { DatabaseModuleAdapter } from './adapters/DatabaseModuleAdapter';
import { HttpModuleAdapter } from './adapters/HttpModuleAdapter';
import { CryptoModuleAdapter } from './adapters/CryptoModuleAdapter';
import { HttpServerModuleAdapter } from './adapters/HttpServerModuleAdapter';
import { FtpServerModuleAdapter } from './adapters/FtpServerModuleAdapter';
import { WebDavClientModuleAdapter } from './adapters/WebDavClientModuleAdapter';
import { FtpClientModuleAdapter } from './adapters/FtpClientModuleAdapter';
import { LanDiscoveryModuleAdapter } from './adapters/LanDiscoveryModuleAdapter';
import { ScanModuleAdapter } from './adapters/ScanModuleAdapter';
import { MediaModuleAdapter } from './adapters/MediaModuleAdapter';
import { ApkAnalyzerModuleAdapter } from './adapters/ApkAnalyzerModuleAdapter';

export class KuiklyViewDelegate extends IKuiklyViewDelegate {
  getCustomRenderViewCreatorRegisterMap(): Map<string, KRRenderViewExportCreator> {
    return new Map<string, KRRenderViewExportCreator>();
  }

  getCustomRenderModuleCreatorRegisterMap(): Map<string, KRRenderModuleExportCreator> {
    return new Map<string, KRRenderModuleExportCreator>([
      [SignatureModuleAdapter.MODULE_NAME, () => new SignatureModuleAdapter()],
      [FileManagerModuleAdapter.MODULE_NAME, () => new FileManagerModuleAdapter()],
      [DownloadModuleAdapter.MODULE_NAME, () => new DownloadModuleAdapter()],
      [ArchiveModuleAdapter.MODULE_NAME, () => new ArchiveModuleAdapter()],
      [DatabaseModuleAdapter.MODULE_NAME, () => new DatabaseModuleAdapter()],
      [HttpModuleAdapter.MODULE_NAME, () => new HttpModuleAdapter()],
      [CryptoModuleAdapter.MODULE_NAME, () => new CryptoModuleAdapter()],
      [HttpServerModuleAdapter.MODULE_NAME, () => new HttpServerModuleAdapter()],
      [FtpServerModuleAdapter.MODULE_NAME, () => new FtpServerModuleAdapter()],
      [WebDavClientModuleAdapter.MODULE_NAME, () => new WebDavClientModuleAdapter()],
      [FtpClientModuleAdapter.MODULE_NAME, () => new FtpClientModuleAdapter()],
      [LanDiscoveryModuleAdapter.MODULE_NAME, () => new LanDiscoveryModuleAdapter()],
      [ScanModuleAdapter.MODULE_NAME, () => new ScanModuleAdapter()],
      [MediaModuleAdapter.MODULE_NAME, () => new MediaModuleAdapter()],
      [ApkAnalyzerModuleAdapter.MODULE_NAME, () => new ApkAnalyzerModuleAdapter()],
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
