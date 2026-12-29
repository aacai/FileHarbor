import { runLocalOperation } from './LocalFileOperation';
import { Configuration, ConfigurationConstant } from '@kit.AbilityKit';
import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
import { fileIo as fs, picker, fileUri } from '@kit.CoreFileKit';
import pasteboard from '@ohos.pasteboard';
import { buffer } from '@kit.ArkTS';
import { hilog } from '@kit.PerformanceAnalysisKit';
import { common } from '@kit.AbilityKit';

interface AppearanceResult {
  dark: boolean;
}

interface RootItem {
  label: string;
  path: string;
}

interface FileItem {
  name: string;
  path: string;
  isDir: boolean;
  size: number;
  modified: number;
  modifiedLabel: string;
}

interface RootListResult {
  dark: boolean;
  ok: boolean;
  roots: RootItem[];
}

interface FileListResult {
  ok: boolean;
  items: FileItem[];
  message?: string;
}

interface SimpleResult {
  ok: boolean;
  message?: string;
}

interface PathResult {
  path: string;
}

interface TextResult {
  ok: boolean;
  text?: string;
  message?: string;
}

interface SyncOpResult {
  ok?: boolean;
  exists?: boolean;
  isDirectory?: boolean;
  isFile?: boolean;
  length?: number;
  lastModified?: number;
  names?: string[];
  text?: string;
  base64?: string;
}

/**
 * Kuikly 自定义 Module：KRFileManagerModule 的鸿蒙 ArkTS 实现。
 * 与 ohos/kuikly-shared/.../filemanager/FileManagerNativeModule.kt 的 moduleName() 严格一致。
 */
export class FileManagerModuleAdapter extends KuiklyRenderBaseModule {
  static readonly MODULE_NAME = 'KRFileManagerModule';

  private environmentId: number = -1;
  private appearanceCallback: KuiklyRenderCallback | null = null;

  private watchAppearance(callback: KuiklyRenderCallback | null): void {
    const app = this.getContext()?.getApplicationContext();
    if (!app || !callback) return;
    this.appearanceCallback = callback;
    if (this.environmentId >= 0) return;
    this.environmentId = app.on('environment', {
      onConfigurationUpdated: (config: Configuration): void => {
        if (config.colorMode === undefined) return;
        const listener = this.appearanceCallback;
        this.appearanceCallback = null;
        const result: AppearanceResult = { dark: config.colorMode === ConfigurationConstant.ColorMode.COLOR_MODE_DARK };
        listener?.(result);
      },
      onMemoryLevel: (): void => {}
    });
  }

  onDestroy(): void {
    this.appearanceCallback = null;
    if (this.environmentId >= 0) {
      this.getContext()?.getApplicationContext().off('environment', this.environmentId);
      this.environmentId = -1;
    }
    super.onDestroy();
  }

  syncMode(): boolean {
    return true;
  }

  call(method: string, params: KRAny, callback: KuiklyRenderCallback | null): KRAny {
    const args = typeof params === 'string' ? this.parseObject(params) : (params as Record<string, Object>);
    switch (method) {
      case 'watchAppearance':
        this.watchAppearance(callback);
        return null;
      case 'operate':
        runLocalOperation(args).then(result => callback?.(result));
        return null;
      case 'copyPath':
        pasteboard.getSystemPasteboard().setData(
          pasteboard.createData(pasteboard.MIMETYPE_TEXT_PLAIN, String(args['path'] ?? ''))
        ).then(() => callback?.({ ok: true } as SimpleResult))
          .catch(() => callback?.({ ok: false } as SimpleResult));
        return null;
      case 'getRoots':
        this.getRoots(callback);
        return null;
      case 'listDirectory':
        this.listDirectory(args, callback);
        return null;
      case 'pickDirectory':
        this.pickDirectory(callback);
        return null;
      case 'createDirectory':
        this.createDirectory(args, callback);
        return null;
      case 'readText':
        this.readText(args, callback);
        return null;
      case 'writeText':
        this.writeText(args, callback);
        return null;
      case 'syncFileOp':
        return this.syncFileOp(args);
      default:
        return null;
    }
  }

  private parseObject(raw: string): Record<string, Object> {
    try {
      return JSON.parse(raw) as Record<string, Object>;
    } catch (e) {
      return {};
    }
  }

  private getContext(): common.UIAbilityContext | undefined {
    return AppStorage.get<common.UIAbilityContext>('abilityContext');
  }

  private getRoots(callback: KuiklyRenderCallback | null): void {
    const ctx = this.getContext();
    const roots: RootItem[] = [];
    if (ctx) {
      roots.push({ label: '应用文件', path: ctx.filesDir });
      roots.push({ label: '应用缓存', path: ctx.cacheDir });
    }
    const dark = ctx?.config.colorMode === ConfigurationConstant.ColorMode.COLOR_MODE_DARK;
    const result: RootListResult = { ok: true, roots, dark };
    callback?.(result);
  }

  private formatModified(seconds: number): string {
    if (seconds <= 0) return '';
    const date = new Date(seconds * 1000);
    const pad = (value: number): string => String(value).padStart(2, '0');
    return `${date.getFullYear()}/${pad(date.getMonth() + 1)}/${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
  }

  private listDirectory(args: Record<string, Object>, callback: KuiklyRenderCallback | null): void {
    const path = String(args['path'] ?? '');
    try {
      const names = fs.listFileSync(path);
      const items: FileItem[] = [];
      for (const name of names) {
        const full = path.endsWith('/') ? `${path}${name}` : `${path}/${name}`;
        try {
          const stat = fs.statSync(full);
          const item: FileItem = {
            name,
            path: full,
            isDir: stat.isDirectory(),
            size: stat.isDirectory() ? 0 : stat.size,
            modified: stat.mtime,
            modifiedLabel: this.formatModified(stat.mtime),
          };
          items.push(item);
        } catch (err) {
          const item: FileItem = { name, path: full, isDir: false, size: 0, modified: 0, modifiedLabel: '' };
          items.push(item);
        }
      }
      const result: FileListResult = { ok: true, items };
      callback?.(result);
    } catch (err) {
      hilog.error(0x30, 'FileHarbor', 'listDirectory failed: %{public}s', JSON.stringify(err));
      const result: FileListResult = { ok: false, message: String(err), items: [] };
      callback?.(result);
    }
  }

  private async pickDirectory(callback: KuiklyRenderCallback | null): Promise<void> {
    try {
      const ctx = this.getContext();
      if (!ctx) {
        const empty: PathResult = { path: '' };
        callback?.(empty);
        return;
      }
      const documentPicker = new picker.DocumentViewPicker(ctx);
      const result = await documentPicker.select({ maxSelectNumber: 1, selectMode: picker.DocumentSelectMode.FOLDER });
      const uri = result && result.length > 0 ? result[0] : '';
      const out: PathResult = { path: uri ? new fileUri.FileUri(uri).path : '' };
      callback?.(out);
    } catch (err) {
      hilog.error(0x30, 'FileHarbor', 'pickDirectory failed: %{public}s', JSON.stringify(err));
      const out: PathResult = { path: '' };
      callback?.(out);
    }
  }

  private createDirectory(args: Record<string, Object>, callback: KuiklyRenderCallback | null): void {
    const parent = String(args['parent'] ?? '');
    const name = String(args['name'] ?? '');
    try {
      const target = parent.endsWith('/') ? `${parent}${name}` : `${parent}/${name}`;
      if (!name || name.includes('/') || name === '.' || name === '..') throw new Error('Invalid directory name');
      fs.mkdirSync(target);
      const result: SimpleResult = { ok: true };
      callback?.(result);
    } catch (err) {
      hilog.error(0x30, 'FileHarbor', 'createDirectory failed: %{public}s', JSON.stringify(err));
      const result: SimpleResult = { ok: false, message: String(err) };
      callback?.(result);
    }
  }

  private readText(args: Record<string, Object>, callback: KuiklyRenderCallback | null): void {
    const path = String(args['path'] ?? '');
    try {
      const file = fs.openSync(path, fs.OpenMode.READ_ONLY);
      const stat = fs.statSync(file.fd);
      const data = new ArrayBuffer(Math.min(stat.size, 1024 * 1024));
      fs.readSync(file.fd, data, { offset: 0, length: data.byteLength });
      fs.closeSync(file);
      const text = buffer.from(data).toString('utf-8');
      const result: TextResult = { ok: true, text };
      callback?.(result);
    } catch (err) {
      hilog.error(0x30, 'FileHarbor', 'readText failed: %{public}s', JSON.stringify(err));
      const result: TextResult = { ok: false, message: String(err) };
      callback?.(result);
    }
  }

  private syncFileOp(args: Record<string, Object>): string {
    const op = String(args['op'] ?? '');
    const path = String(args['path'] ?? '');
    const out: SyncOpResult = {};
    try {
      switch (op) {
        case 'exists':
          out.exists = fs.accessSync(path);
          break;
        case 'isDirectory':
        case 'isFile': {
          const stat = fs.statSync(path);
          const isDir = stat.isDirectory();
          out.isDirectory = isDir;
          out.isFile = !isDir;
          break;
        }
        case 'length':
          out.length = fs.statSync(path).size;
          break;
        case 'lastModified':
          out.lastModified = fs.statSync(path).mtime;
          break;
        case 'list':
          out.names = fs.listFileSync(path);
          break;
        case 'mkdir':
        case 'mkdirs':
          fs.mkdirSync(path, true);
          out.ok = true;
          break;
        case 'delete':
          if (fs.lstatSync(path).isDirectory()) fs.rmdirSync(path);
          else fs.unlinkSync(path);
          out.ok = true;
          break;
        case 'readText': {
          const file = fs.openSync(path, fs.OpenMode.READ_ONLY);
          const stat = fs.statSync(file.fd);
          const data = new ArrayBuffer(Math.min(stat.size, 1024 * 1024));
          fs.readSync(file.fd, data, { offset: 0, length: data.byteLength });
          fs.closeSync(file);
          out.text = buffer.from(data).toString('utf-8');
          break;
        }
        case 'writeText': {
          const text = String(args['text'] ?? '');
          const file = fs.openSync(path, fs.OpenMode.CREATE | fs.OpenMode.TRUNC | fs.OpenMode.WRITE_ONLY);
          fs.writeSync(file.fd, buffer.from(text, 'utf-8').buffer);
          fs.closeSync(file);
          out.ok = true;
          break;
        }
        case 'readBytes': {
          const file = fs.openSync(path, fs.OpenMode.READ_ONLY);
          const stat = fs.statSync(file.fd);
          const data = new ArrayBuffer(Math.min(stat.size, 8 * 1024 * 1024));
          const len = fs.readSync(file.fd, data, { offset: 0, length: data.byteLength });
          fs.closeSync(file);
          out.base64 = buffer.from(data, 0, len).toString('base64');
          break;
        }
        case 'readChunk': {
          const off = Math.max(0, Number(args['offset'] ?? 0));
          const len = Math.min(Math.max(0, Number(args['length'] ?? 4096)), 256 * 1024);
          const file = fs.openSync(path, fs.OpenMode.READ_ONLY);
          const data = new ArrayBuffer(len);
          const actual = fs.readSync(file.fd, data, { offset: off, length: len });
          fs.closeSync(file);
          out.base64 = buffer.from(data, 0, actual).toString('base64');
          break;
        }
        case 'writeBytes': {
          const b64 = String(args['base64'] ?? '');
          const bytes = buffer.from(b64, 'base64');
          const file = fs.openSync(path, fs.OpenMode.CREATE | fs.OpenMode.TRUNC | fs.OpenMode.WRITE_ONLY);
          fs.writeSync(file.fd, bytes.buffer);
          fs.closeSync(file);
          out.ok = true;
          break;
        }
        case 'rename': {
          const newPath = String(args['newPath'] ?? '');
          fs.renameSync(path, newPath);
          out.ok = true;
          break;
        }
        default:
          break;
      }
    } catch (err) {
      hilog.error(0x30, 'FileHarbor', 'syncFileOp %{public}s failed: %{public}s', op, JSON.stringify(err));
    }
    return JSON.stringify(out);
  }

  private writeText(args: Record<string, Object>, callback: KuiklyRenderCallback | null): void {
    const path = String(args['path'] ?? '');
    const text = String(args['text'] ?? '');
    try {
      const file = fs.openSync(path, fs.OpenMode.CREATE | fs.OpenMode.TRUNC | fs.OpenMode.WRITE_ONLY);
      fs.writeSync(file.fd, buffer.from(text, 'utf-8').buffer);
      fs.closeSync(file);
      const result: SimpleResult = { ok: true };
      callback?.(result);
    } catch (err) {
      hilog.error(0x30, 'FileHarbor', 'writeText failed: %{public}s', JSON.stringify(err));
      const result: SimpleResult = { ok: false, message: String(err) };
      callback?.(result);
    }
  }
}
