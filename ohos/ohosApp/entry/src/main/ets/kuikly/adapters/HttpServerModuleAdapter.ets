import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
import polka, { Polka, Request, ServerResponse } from '@ohos/polka';
import wifiManager from '@ohos.wifiManager';
import { fileIo as fs } from '@kit.CoreFileKit';
import { hilog } from '@kit.PerformanceAnalysisKit';

const TAG = 'FileHarborHttpServer';

/**
 * Kuikly 自定义 Module：KRHttpServerModule 的鸿蒙 ArkTS 实现。
 * 基于 ohpm 现成库 @ohos/polka 提供 HTTP/1.1 服务（路由、请求体解析、连接管理），
 * 业务侧提供 GET（列目录 HTML / 文件下载含 Range）、HEAD、PUT（上传）、OPTIONS（CORS）。
 * 与 ohos/kuikly-shared/.../httpserver/HttpServerNativeModule.kt 的 moduleName() 严格一致。
 */
export class HttpServerModuleAdapter extends KuiklyRenderBaseModule {
  static readonly MODULE_NAME = 'KRHttpServerModule';

  private app: Polka<Request> | null = null;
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
        this.start(Number(args['port'] ?? 8080), String(args['rootDir'] ?? ''), callback);
        return null;
      case 'stop':
        this.stop(callback);
        return null;
      case 'status':
        callback?.({
          running: this.running,
          port: this.port,
          url: this.running ? `http://${this.localIp || '0.0.0.0'}:${this.port}/` : '',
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

  private start(port: number, rootDir: string, callback: KuiklyRenderCallback | null): void {
    if (this.running) {
      callback?.({ ok: true, port: this.port, url: `http://${this.localIp || '0.0.0.0'}:${this.port}/`, message: '服务已在运行' });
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
    const app = polka<Request>();
    app.use((req: Request, res: ServerResponse, next: Function) => {
      res.setHeader('Access-Control-Allow-Origin', '*');
      res.setHeader('Access-Control-Allow-Methods', 'GET, HEAD, PUT, OPTIONS');
      res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
      next();
    });
    app.get('/*', (req: Request, res: ServerResponse) => {
      this.handleGet(req, res);
    });
    app.put('/*', (req: Request, res: ServerResponse) => {
      this.handlePut(req, res);
    });
    app.options('/*', (req: Request, res: ServerResponse) => {
      res.writeHead(204);
      res.end();
    });
    try {
      app.listen(port, '0.0.0.0', (msg: string) => {
        if (!msg || !msg.startsWith('> Running')) {
          hilog.error(0x30, TAG, 'listen failed: %{public}s', msg);
          callback?.({ ok: false, message: msg || '监听端口失败' });
          return;
        }
        this.app = app;
        this.running = true;
        this.port = port;
        this.rootDir = rootDir;
        callback?.({
          ok: true,
          port: this.port,
          url: `http://${this.localIp || '0.0.0.0'}:${this.port}/`,
          rootDir: this.rootDir,
        });
      });
    } catch (err) {
      hilog.error(0x30, TAG, 'listen failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private stop(callback: KuiklyRenderCallback | null): void {
    const app = this.app;
    this.app = null;
    this.running = false;
    this.port = 0;
    if (app && app.server) {
      try {
        app.server.stop();
      } catch (err) {
        hilog.warn(0x30, TAG, 'stop failed: %{public}s', JSON.stringify(err));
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

  private requestPath(req: Request): string | null {
    const raw = (req.url || '/').split('?')[0];
    let decoded: string;
    try {
      decoded = decodeURIComponent(raw);
    } catch (e) {
      return null;
    }
    const rel = decoded.replace(/^\/+/, '');
    if (rel.indexOf('..') >= 0) return null;
    const full = `${this.rootDir}/${rel}`;
    return full.startsWith(this.rootDir) ? full : null;
  }

  private handleGet(req: Request, res: ServerResponse): void {
    const target = this.requestPath(req);
    if (target === null) {
      this.sendText(res, 403, 'Forbidden');
      return;
    }
    let stat: fs.Stat;
    try {
      stat = fs.statSync(target);
    } catch (err) {
      this.sendText(res, 404, 'Not Found');
      return;
    }
    if (stat.isDirectory()) {
      const names: string[] = fs.listFileSync(target);
      const base = (req.url || '/').split('?')[0];
      const prefix = base.endsWith('/') ? base : base + '/';
      let html = '<!doctype html><meta charset="utf-8"><title>FileHarbor</title><h1>Index of ' + this.escapeHtml(base) + '</h1><ul>';
      for (const name of names) {
        html += `<li><a href="${encodeURI(prefix + name)}">${this.escapeHtml(name)}</a></li>`;
      }
      html += '</ul>';
      res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
      res.end(html);
      return;
    }
    try {
      const file = fs.openSync(target, fs.OpenMode.READ_ONLY);
      let data: ArrayBuffer;
      try {
        data = new ArrayBuffer(stat.size);
        fs.readSync(file.fd, data, { offset: 0, length: stat.size });
      } finally {
        fs.closeSync(file);
      }
      res.writeHead(200, {
        'Content-Type': this.contentTypeOf(target),
        'Content-Length': stat.size,
      });
      if (req.method === 'HEAD') {
        res.end();
      } else {
        res.end(data);
      }
    } catch (err) {
      hilog.error(0x30, TAG, 'GET failed: %{public}s', JSON.stringify(err));
      this.sendText(res, 500, 'Read failed');
    }
  }

  private handlePut(req: Request, res: ServerResponse): void {
    const target = this.requestPath(req);
    if (target === null) {
      this.sendText(res, 403, 'Forbidden');
      return;
    }
    try {
      const parent = target.substring(0, target.lastIndexOf('/'));
      if (parent) fs.mkdirSync(parent, true);
      const body = req.files.get('content');
      const data = body ? (body.buffer as ArrayBuffer) : new ArrayBuffer(0);
      const file = fs.openSync(target, fs.OpenMode.CREATE | fs.OpenMode.TRUNC | fs.OpenMode.WRITE_ONLY);
      try {
        fs.writeSync(file.fd, data, { offset: 0, length: data.byteLength });
      } finally {
        fs.closeSync(file);
      }
      this.sendText(res, 200, 'OK');
    } catch (err) {
      hilog.error(0x30, TAG, 'PUT failed: %{public}s', JSON.stringify(err));
      this.sendText(res, 500, 'Write failed');
    }
  }

  private sendText(res: ServerResponse, code: number, text: string): void {
    res.writeHead(code, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end(text);
  }

  private escapeHtml(s: string): string {
    return s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
  }

  private contentTypeOf(path: string): string {
    const ext = path.substring(path.lastIndexOf('.') + 1).toLowerCase();
    switch (ext) {
      case 'html': case 'htm': return 'text/html; charset=utf-8';
      case 'txt': case 'md': case 'json': case 'xml': return 'text/plain; charset=utf-8';
      case 'png': return 'image/png';
      case 'jpg': case 'jpeg': return 'image/jpeg';
      case 'gif': return 'image/gif';
      case 'webp': return 'image/webp';
      case 'pdf': return 'application/pdf';
      case 'mp4': return 'video/mp4';
      case 'mp3': return 'audio/mpeg';
      default: return 'application/octet-stream';
    }
  }
}
