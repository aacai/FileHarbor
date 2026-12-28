import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
import { WebDavClient, WebDavConfig, WebDavManager, FileInfo } from '@ya520/webdav';
import common from '@ohos.app.ability.common';
import { fileIo as fs } from '@kit.CoreFileKit';
import { hilog } from '@kit.PerformanceAnalysisKit';

const TAG = 'FileHarborWebDav';

interface WebDavItem {
  name: string;
  path: string;
  isDir: boolean;
  size: number;
  lastModified: string;
}

/**
 * Kuikly 自定义 Module：KRWebDavModule 的鸿蒙 ArkTS 实现。
 * 基于 ohpm 现成库 @ya520/webdav（纯 ArkTS，底层 @hms.collaboration.rcp，
 * 支持 Basic/Digest/Bearer 认证与 PROPFIND/MKCOL/GET/PUT/DELETE/COPY/MOVE），
 * 提供 WebDAV 客户端能力。与 WebDavClientNativeModule.kt 的 moduleName() 严格一致。
 */
export class WebDavClientModuleAdapter extends KuiklyRenderBaseModule {
  static readonly MODULE_NAME = 'KRWebDavModule';

  private client: WebDavClient | null = null;
  private manager: WebDavManager | null = null;

  syncMode(): boolean {
    return true;
  }

  call(method: string, params: KRAny, callback: KuiklyRenderCallback | null): KRAny {
    const args = typeof params === 'string' ? this.parseObject(params) : (params as Record<string, Object>);
    switch (method) {
      case 'connect':
        this.connect(
          String(args['url'] ?? ''),
          String(args['username'] ?? ''),
          String(args['password'] ?? ''),
          Number(args['authType'] ?? 0),
          callback,
        );
        return null;
      case 'list':
        this.list(String(args['remotePath'] ?? ''), callback);
        return null;
      case 'writeTo':
        this.writeTo(String(args['remotePath'] ?? ''), String(args['localPath'] ?? ''), callback);
        return null;
      case 'put':
        this.put(String(args['remotePath'] ?? ''), String(args['localPath'] ?? ''), callback);
        return null;
      case 'delete':
        this.simple('delete', String(args['remotePath'] ?? ''), callback);
        return null;
      case 'mkdir':
        this.simple('mkdir', String(args['remotePath'] ?? ''), callback);
        return null;
      case 'mv':
      case 'cp':
        this.pair(method, String(args['sourcePath'] ?? ''), String(args['targetPath'] ?? ''), callback);
        return null;
      case 'close':
        this.close();
        callback?.({ ok: true });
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

  private close(): void {
    if (this.manager) {
      try {
        this.manager.destroy();
      } catch (err) {
        hilog.warn(0x30, TAG, 'destroy failed: %{public}s', JSON.stringify(err));
      }
      this.manager = null;
    }
    if (this.client) {
      try {
        this.client.destroy();
      } catch (err) {
        hilog.warn(0x30, TAG, 'destroy failed: %{public}s', JSON.stringify(err));
      }
      this.client = null;
    }
  }

  private authTypeOf(code: number): 'basic' | 'digest' | 'bearer' | 'none' {
    switch (code) {
      case 1: return 'digest';
      case 2: return 'bearer';
      case 3: return 'none';
      default: return 'basic';
    }
  }

  private async connect(
    url: string,
    username: string,
    password: string,
    authType: number,
    callback: KuiklyRenderCallback | null,
  ): Promise<void> {
    if (!url) {
      callback?.({ ok: false, message: 'WebDAV 地址为空' });
      return;
    }
    this.close();
    try {
      const config: WebDavConfig = {
        baseUrl: url,
        username: username,
        password: password,
        authType: this.authTypeOf(authType),
      };
      const client = new WebDavClient(config);
      const result = await client.testConnection();
      const ctx = this.getContext();
      this.client = client;
      this.manager = ctx ? new WebDavManager(client, ctx) : null;
      callback?.({ ok: result.success, message: result.message, statusCode: result.statusCode ?? 0 });
    } catch (err) {
      hilog.error(0x30, TAG, 'connect failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async list(remotePath: string, callback: KuiklyRenderCallback | null): Promise<void> {
    const client = this.client;
    if (!client) {
      callback?.({ ok: false, items: [], message: 'WebDAV 尚未连接' });
      return;
    }
    try {
      let files: FileInfo[];
      if (this.manager) {
        files = await this.manager.listDirectory(remotePath);
      } else {
        const resp = await client.propfind(remotePath, '1');
        if (resp.statusCode < 200 || resp.statusCode >= 300) {
          callback?.({ ok: false, items: [], message: `PROPFIND 返回 ${resp.statusCode}` });
          return;
        }
        callback?.({ ok: true, items: [], raw: typeof resp.data === 'string' ? resp.data : '' });
        return;
      }
      const items: WebDavItem[] = files.map((f: FileInfo): WebDavItem => ({
        name: f.name,
        path: f.path,
        isDir: f.isDirectory,
        size: f.size,
        lastModified: f.lastModified,
      }));
      callback?.({ ok: true, items });
    } catch (err) {
      hilog.error(0x30, TAG, 'list failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, items: [], message: String(err) });
    }
  }

  private async writeTo(remotePath: string, localPath: string, callback: KuiklyRenderCallback | null): Promise<void> {
    const client = this.client;
    if (!client) {
      callback?.({ ok: false, message: 'WebDAV 尚未连接' });
      return;
    }
    if (!remotePath || !localPath) {
      callback?.({ ok: false, message: '远端路径或本地路径为空' });
      return;
    }
    try {
      const resp = await client.get(remotePath);
      if (resp.statusCode < 200 || resp.statusCode >= 300 || typeof resp.data !== 'object' || !(resp.data instanceof ArrayBuffer)) {
        callback?.({ ok: false, message: `下载失败 (${resp.statusCode})` });
        return;
      }
      const data = resp.data as ArrayBuffer;
      const parent = localPath.substring(0, localPath.lastIndexOf('/'));
      if (parent) fs.mkdirSync(parent, true);
      const file = fs.openSync(localPath, fs.OpenMode.CREATE | fs.OpenMode.TRUNC | fs.OpenMode.WRITE_ONLY);
      try {
        fs.writeSync(file.fd, data, { offset: 0, length: data.byteLength });
      } finally {
        fs.closeSync(file);
      }
      callback?.({ ok: true });
    } catch (err) {
      hilog.error(0x30, TAG, 'writeTo failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async put(remotePath: string, localPath: string, callback: KuiklyRenderCallback | null): Promise<void> {
    const client = this.client;
    if (!client) {
      callback?.({ ok: false, message: 'WebDAV 尚未连接' });
      return;
    }
    if (!remotePath || !localPath) {
      callback?.({ ok: false, message: '远端路径或本地路径为空' });
      return;
    }
    try {
      const file = fs.openSync(localPath, fs.OpenMode.READ_ONLY);
      let data: ArrayBuffer;
      try {
        const stat = fs.statSync(file.fd);
        data = new ArrayBuffer(stat.size);
        fs.readSync(file.fd, data, { offset: 0, length: stat.size });
      } finally {
        fs.closeSync(file);
      }
      const resp = await client.put(remotePath, data);
      if (resp.statusCode < 200 || resp.statusCode >= 300) {
        callback?.({ ok: false, message: `上传失败 (${resp.statusCode})` });
        return;
      }
      callback?.({ ok: true });
    } catch (err) {
      hilog.error(0x30, TAG, 'put failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async simple(
    op: 'delete' | 'mkdir',
    remotePath: string,
    callback: KuiklyRenderCallback | null,
  ): Promise<void> {
    const client = this.client;
    if (!client) {
      callback?.({ ok: false, message: 'WebDAV 尚未连接' });
      return;
    }
    if (!remotePath) {
      callback?.({ ok: false, message: '远端路径为空' });
      return;
    }
    try {
      const resp = op === 'delete'
        ? await client.delete(remotePath)
        : await client.mkcol(remotePath);
      const ok = resp.statusCode >= 200 && resp.statusCode < 300;
      callback?.(ok ? { ok: true } : { ok: false, message: `${op} 失败 (${resp.statusCode})` });
    } catch (err) {
      hilog.error(0x30, TAG, '%{public}s failed: %{public}s', op, JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async pair(
    op: 'mv' | 'cp',
    sourcePath: string,
    targetPath: string,
    callback: KuiklyRenderCallback | null,
  ): Promise<void> {
    const client = this.client;
    if (!client) {
      callback?.({ ok: false, message: 'WebDAV 尚未连接' });
      return;
    }
    if (!sourcePath || !targetPath) {
      callback?.({ ok: false, message: '源路径或目标路径为空' });
      return;
    }
    try {
      const resp = op === 'mv'
        ? await client.move(sourcePath, targetPath, 'T')
        : await client.copy(sourcePath, targetPath, 'T');
      const ok = resp.statusCode >= 200 && resp.statusCode < 300;
      callback?.(ok ? { ok: true } : { ok: false, message: `${op} 失败 (${resp.statusCode})` });
    } catch (err) {
      hilog.error(0x30, TAG, '%{public}s failed: %{public}s', op, JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }
}
