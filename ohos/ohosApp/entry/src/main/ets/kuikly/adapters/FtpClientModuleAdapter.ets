import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
import { AccessOptions, Client, FileInfo, FileType } from '@ohos/basic-ftp';
import common from '@ohos.app.ability.common';
import { fileIo as fs } from '@kit.CoreFileKit';
import { hilog } from '@kit.PerformanceAnalysisKit';

const TAG = 'FileHarborFtpClient';

interface FtpClientItem {
  name: string;
  size: number;
  isDir: boolean;
  modifiedAt: string;
}

/**
 * Kuikly 自定义 Module：KRFtpClientModule 的鸿蒙 ArkTS 实现。
 * 基于 ohpm 现成库 @ohos/basic-ftp（basic-ftp 的 OpenHarmony 移植），
 * 提供 FTP/FTPS 客户端连接、列目录、上传下载、删除/建目录/重命名。
 * 与 FtpClientNativeModule.kt 的 moduleName() 严格一致。
 */
export class FtpClientModuleAdapter extends KuiklyRenderBaseModule {
  static readonly MODULE_NAME = 'KRFtpClientModule';

  private client: Client | null = null;

  syncMode(): boolean {
    return true;
  }

  call(method: string, params: KRAny, callback: KuiklyRenderCallback | null): KRAny {
    const args = typeof params === 'string' ? this.parseObject(params) : (params as Record<string, Object>);
    switch (method) {
      case 'connect':
        this.connect(
          String(args['host'] ?? ''),
          Number(args['port'] ?? 21),
          String(args['user'] ?? 'anonymous'),
          String(args['password'] ?? ''),
          args['secure'] === true,
          callback,
        );
        return null;
      case 'list':
        this.list(String(args['remotePath'] ?? ''), callback);
        return null;
      case 'downloadTo':
        this.transfer('downloadTo', String(args['localPath'] ?? ''), String(args['remotePath'] ?? ''), callback);
        return null;
      case 'uploadFrom':
        this.transfer('uploadFrom', String(args['localPath'] ?? ''), String(args['remotePath'] ?? ''), callback);
        return null;
      case 'remove':
        this.simple('remove', String(args['remotePath'] ?? ''), callback);
        return null;
      case 'removeEmptyDir':
        this.simple('removeEmptyDir', String(args['remotePath'] ?? ''), callback);
        return null;
      case 'mkdir':
        this.mkdir(String(args['remotePath'] ?? ''), callback);
        return null;
      case 'rename':
        this.rename(String(args['sourcePath'] ?? ''), String(args['targetPath'] ?? ''), callback);
        return null;
      case 'pwd':
        this.pwd(callback);
        return null;
      case 'close':
        this.close(callback);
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

  private async closeClient(): Promise<void> {
    const client = this.client;
    this.client = null;
    if (client) {
      try {
        await client.close();
      } catch (err) {
        hilog.warn(0x30, TAG, 'close failed: %{public}s', JSON.stringify(err));
      }
    }
  }

  private async connect(
    host: string,
    port: number,
    user: string,
    password: string,
    secure: boolean,
    callback: KuiklyRenderCallback | null,
  ): Promise<void> {
    if (!host) {
      callback?.({ ok: false, message: 'FTP 主机地址为空' });
      return;
    }
    const ctx = this.getContext();
    if (!ctx) {
      callback?.({ ok: false, message: '无法获取 AbilityContext' });
      return;
    }
    await this.closeClient();
    try {
      const client = new Client(ctx);
      const options: AccessOptions = {
        host: host,
        port: port,
        user: user,
        password: password,
        secure: secure,
      };
      await client.access(options);
      this.client = client;
      callback?.({ ok: true });
    } catch (err) {
      hilog.error(0x30, TAG, 'connect failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async list(remotePath: string, callback: KuiklyRenderCallback | null): Promise<void> {
    const client = this.client;
    if (!client) {
      callback?.({ ok: false, items: [], message: 'FTP 尚未连接' });
      return;
    }
    try {
      const files: FileInfo[] = await client.list(remotePath);
      const items: FtpClientItem[] = files.map((f: FileInfo): FtpClientItem => ({
        name: f.name,
        size: f.size,
        isDir: f.type === FileType.Directory,
        modifiedAt: f.rawModifiedAt ?? '',
      }));
      callback?.({ ok: true, items });
    } catch (err) {
      hilog.error(0x30, TAG, 'list failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, items: [], message: String(err) });
    }
  }

  private async transfer(
    op: 'downloadTo' | 'uploadFrom',
    localPath: string,
    remotePath: string,
    callback: KuiklyRenderCallback | null,
  ): Promise<void> {
    const client = this.client;
    if (!client) {
      callback?.({ ok: false, message: 'FTP 尚未连接' });
      return;
    }
    if (!localPath || !remotePath) {
      callback?.({ ok: false, message: '本地路径或远端路径为空' });
      return;
    }
    try {
      if (op === 'downloadTo') {
        const parent = localPath.substring(0, localPath.lastIndexOf('/'));
        if (parent) fs.mkdirSync(parent, true);
        await client.downloadTo(localPath, remotePath);
      } else {
        await client.uploadFrom(localPath, remotePath);
      }
      callback?.({ ok: true });
    } catch (err) {
      hilog.error(0x30, TAG, '%{public}s failed: %{public}s', op, JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async simple(
    op: 'remove' | 'removeEmptyDir',
    remotePath: string,
    callback: KuiklyRenderCallback | null,
  ): Promise<void> {
    const client = this.client;
    if (!client) {
      callback?.({ ok: false, message: 'FTP 尚未连接' });
      return;
    }
    if (!remotePath) {
      callback?.({ ok: false, message: '远端路径为空' });
      return;
    }
    try {
      if (op === 'remove') {
        await client.remove(remotePath);
      } else {
        await client.removeEmptyDir(remotePath);
      }
      callback?.({ ok: true });
    } catch (err) {
      hilog.error(0x30, TAG, '%{public}s failed: %{public}s', op, JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async mkdir(remotePath: string, callback: KuiklyRenderCallback | null): Promise<void> {
    const client = this.client;
    if (!client) {
      callback?.({ ok: false, message: 'FTP 尚未连接' });
      return;
    }
    if (!remotePath) {
      callback?.({ ok: false, message: '远端路径为空' });
      return;
    }
    try {
      await client.send('MKD ' + remotePath);
      callback?.({ ok: true });
    } catch (err) {
      hilog.error(0x30, TAG, 'mkdir failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async rename(sourcePath: string, targetPath: string, callback: KuiklyRenderCallback | null): Promise<void> {
    const client = this.client;
    if (!client) {
      callback?.({ ok: false, message: 'FTP 尚未连接' });
      return;
    }
    if (!sourcePath || !targetPath) {
      callback?.({ ok: false, message: '源路径或目标路径为空' });
      return;
    }
    try {
      await client.rename(sourcePath, targetPath);
      callback?.({ ok: true });
    } catch (err) {
      hilog.error(0x30, TAG, 'rename failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async pwd(callback: KuiklyRenderCallback | null): Promise<void> {
    const client = this.client;
    if (!client) {
      callback?.({ ok: false, message: 'FTP 尚未连接' });
      return;
    }
    try {
      const path = await client.pwd();
      callback?.({ ok: true, path });
    } catch (err) {
      hilog.error(0x30, TAG, 'pwd failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async close(callback: KuiklyRenderCallback | null): Promise<void> {
    await this.closeClient();
    callback?.({ ok: true });
  }
}
