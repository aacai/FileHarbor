import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
import { FtpSrv } from '@ohos/ftp-srv';
import wifiManager from '@ohos.wifiManager';
import { fileIo as fs } from '@kit.CoreFileKit';
import { hilog } from '@kit.PerformanceAnalysisKit';

const TAG = 'FileHarborFtpServer';

interface FtpLoginInfo {
  connection: Object;
  username: string;
  password: string;
}

interface FtpLoginRoot {
  root: string;
}

/**
 * Kuikly 自定义 Module：KRFtpServerModule 的鸿蒙 ArkTS 实现。
 * 基于 ohpm 现成库 @ohos/ftp-srv（开源 ftp-srv 的 OpenHarmony 移植）提供 LAN FTP 文件服务，
 * 匿名登录，支持上传/下载/目录浏览/目录创建删除等标准 FTP 命令。
 * 与 ohos/kuikly-shared/.../ftpserver/FtpServerNativeModule.kt 的 moduleName() 严格一致。
 */
export class FtpServerModuleAdapter extends KuiklyRenderBaseModule {
  static readonly MODULE_NAME = 'KRFtpServerModule';

  private server: FtpSrv | null = null;
  private running = false;
  private port = 0;
  private rootDir = '';
  private localIp = '';

  syncMode(): boolean {
    return true;
  }

  call(method: string, params: KRAny, callback: KuiklyRenderCallback | null): KRAny {
    const args = typeof params === 'string' ? this.parseObject(params) : (params as Record<string, Object>);
    switch (method) {
      case 'start':
        this.start(
          Number(args['port'] ?? 2121),
          Number(args['pasvMin'] ?? 2122),
          Number(args['pasvMax'] ?? 2130),
          String(args['rootDir'] ?? ''),
          callback,
        );
        return null;
      case 'stop':
        this.stop(callback);
        return null;
      case 'status':
        callback?.({
          running: this.running,
          port: this.port,
          url: this.running ? `ftp://${this.localIp || '0.0.0.0'}:${this.port}/` : '',
          rootDir: this.rootDir,
        });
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

  private async start(
    port: number,
    pasvMin: number,
    pasvMax: number,
    rootDir: string,
    callback: KuiklyRenderCallback | null,
  ): Promise<void> {
    if (this.running) {
      callback?.({ ok: true, port: this.port, url: `ftp://${this.localIp || '0.0.0.0'}:${this.port}/`, message: '服务已在运行' });
      return;
    }
    if (!rootDir) {
      callback?.({ ok: false, message: '共享根目录为空' });
      return;
    }
    try {
      fs.mkdirSync(rootDir, true);
    } catch (err) {
      callback?.({ ok: false, message: `无法访问共享目录: ${String(err)}` });
      return;
    }
    this.localIp = this.detectLocalIp();
    const srv = new FtpSrv({
      url: `ftp://0.0.0.0:${port}`,
      anonymous: true,
      pasvUrl: this.localIp || '127.0.0.1',
      pasvMin: pasvMin,
      pasvMax: pasvMax,
    });
    srv.on('login', (info: FtpLoginInfo, resolve: Function, reject: Function) => {
      const root: FtpLoginRoot = { root: this.rootDir };
      resolve(root);
    });
    srv.on('server-error', (payload: Object) => {
      hilog.error(0x30, TAG, 'server-error: %{public}s', JSON.stringify(payload));
    });
    srv.on('client-error', (payload: Object) => {
      hilog.warn(0x30, TAG, 'client-error: %{public}s', JSON.stringify(payload));
    });
    try {
      await srv.listen();
      this.server = srv;
      this.running = true;
      this.port = port;
      this.rootDir = rootDir;
      callback?.({
        ok: true,
        port: this.port,
        url: `ftp://${this.localIp || '0.0.0.0'}:${this.port}/`,
        rootDir: this.rootDir,
      });
    } catch (err) {
      hilog.error(0x30, TAG, 'listen failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async stop(callback: KuiklyRenderCallback | null): Promise<void> {
    const srv = this.server;
    this.server = null;
    this.running = false;
    this.port = 0;
    if (srv) {
      try {
        await srv.quit();
      } catch (err) {
        hilog.warn(0x30, TAG, 'quit failed: %{public}s', JSON.stringify(err));
      }
    }
    callback?.({ ok: true });
  }

  private detectLocalIp(): string {
    try {
      const ip = wifiManager.getIpInfo().ipAddress;
      return `${ip & 0xFF}.${(ip >> 8) & 0xFF}.${(ip >> 16) & 0xFF}.${(ip >> 24) & 0xFF}`;
    } catch (e) {
      return '';
    }
  }
}
