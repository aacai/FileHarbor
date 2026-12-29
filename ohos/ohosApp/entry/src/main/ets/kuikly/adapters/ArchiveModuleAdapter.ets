import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
import zlib from '@ohos.zlib';
import {
  gzipFile as ccGzipFile,
  unGzipFile as ccUnGzipFile,
  DeflateFile,
  InflateFile,
  zstdCompress,
  zstdDecompress,
  lz4Compressed,
  lz4Decompressed,
  snappyCompress,
  snappyUncompress,
  CompressorStreamFactory,
  InputStream,
  OutputStream,
  IOUtils,
  TarArchiveEntry,
  TarArchiveInputStream,
  TarArchiveOutputStream,
  Long,
} from '@ohos/commons-compress';
import { fileIo as fs } from '@kit.CoreFileKit';
import { buffer } from '@kit.ArkTS';
import { hilog } from '@kit.PerformanceAnalysisKit';

interface ZipEntryInfo {
  name: string;
  size: number;
  compressedSize: number;
  modified: number;
}

interface ZipChildInfo {
  name: string;
  path: string;
  isDir: boolean;
  size: number;
  modified: number;
}

const TAG = 'FileHarborArchive';

/**
 * Kuikly 自定义 Module：KRArchiveModule 的鸿蒙 ArkTS 实现。
 * zip 容器基于系统 @ohos.zlib，gzip/deflate/zstd/lz4/snappy/bzip2/xz/brotli/compress 单文件流
 * 与 tar 打包/解包基于 ohpm 现成库 @ohos/commons-compress，
 * 与 ohos/kuikly-shared/.../archive/ArchiveNativeModule.kt 的 moduleName() 严格一致。
 */
export class ArchiveModuleAdapter extends KuiklyRenderBaseModule {
  static readonly MODULE_NAME = 'KRArchiveModule';

  syncMode(): boolean {
    return true;
  }

  call(method: string, params: KRAny, callback: KuiklyRenderCallback | null): KRAny {
    const args = typeof params === 'string' ? this.parseObject(params) : (params as Record<string, Object>);
    switch (method) {
      case 'compressZip':
        this.compressZip(args, callback);
        return null;
      case 'compressFiles':
        this.compressFiles(args, callback);
        return null;
      case 'extractZip':
        this.extractZip(args, callback);
        return null;
      case 'listEntries':
        this.listEntries(args, callback);
        return null;
      case 'listArchiveChildren':
        this.listArchiveChildren(args, callback);
        return null;
      case 'gzipFile':
        this.gzipFile(args, callback);
        return null;
      case 'gunzipFile':
        this.gunzipFile(args, callback);
        return null;
      case 'compressStreamFile':
        this.compressStreamFile(args, callback);
        return null;
      case 'decompressStreamFile':
        this.decompressStreamFile(args, callback);
        return null;
      case 'compressTar':
        this.compressTar(args, callback);
        return null;
      case 'extractTar':
        this.extractTar(args, callback);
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

  private parseStringArray(raw: string): string[] {
    try {
      const arr: Object = JSON.parse(raw);
      if (Array.isArray(arr)) {
        return arr.map((v: Object) => String(v));
      }
      return [];
    } catch (e) {
      return [];
    }
  }

  private levelOf(args: Record<string, Object>): zlib.Options {
    // The HarmonyOS API accepts enum values only. Level 6 is zlib's default preset.
    const requested = Number(args['level'] ?? 6);
    const level = requested === 0 ? zlib.CompressLevel.COMPRESS_LEVEL_NO_COMPRESSION :
      requested === 1 ? zlib.CompressLevel.COMPRESS_LEVEL_BEST_SPEED :
      requested === 9 ? zlib.CompressLevel.COMPRESS_LEVEL_BEST_COMPRESSION :
      zlib.CompressLevel.COMPRESS_LEVEL_DEFAULT_COMPRESSION;
    const options: zlib.Options = { level };
    return options;
  }

  private ensureParent(outPath: string): void {
    const parent = outPath.substring(0, outPath.lastIndexOf('/'));
    if (parent && !fs.accessSync(parent)) fs.mkdirSync(parent, true);
  }

  private async compressZip(args: Record<string, Object>, callback: KuiklyRenderCallback | null): Promise<void> {
    const src = String(args['srcPath'] ?? '');
    const out = String(args['outZipPath'] ?? '');
    if (!src || !out) {
      callback?.({ ok: false, message: '源路径或目标 zip 路径为空' });
      return;
    }
    try {
      this.ensureParent(out);
      await zlib.compressFile(src, out, this.levelOf(args));
      callback?.({ ok: true });
    } catch (err) {
      hilog.error(0x30, TAG, 'compressZip failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async compressFiles(args: Record<string, Object>, callback: KuiklyRenderCallback | null): Promise<void> {
    const paths = this.parseStringArray(String(args['paths'] ?? '[]'));
    const out = String(args['outZipPath'] ?? '');
    if (paths.length === 0 || !out) {
      callback?.({ ok: false, message: '文件列表或目标 zip 路径为空' });
      return;
    }
    try {
      this.ensureParent(out);
      await zlib.compressFiles(paths, out, this.levelOf(args));
      callback?.({ ok: true });
    } catch (err) {
      hilog.error(0x30, TAG, 'compressFiles failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async extractZip(args: Record<string, Object>, callback: KuiklyRenderCallback | null): Promise<void> {
    const zipPath = String(args['zipPath'] ?? '');
    const outDir = String(args['outDir'] ?? '');
    if (!zipPath || !outDir) {
      callback?.({ ok: false, message: 'zip 路径或目标目录为空' });
      return;
    }
    try {
      const entries = this.readZipEntries(zipPath);
      if (entries.some((entry: ZipEntryInfo) => !this.safeMember(entry.name))) {
        throw new Error('Invalid archive entry path');
      }
      if (!fs.accessSync(outDir)) fs.mkdirSync(outDir, true);
      await zlib.decompressFile(zipPath, outDir);
      callback?.({ ok: true, entries });
    } catch (err) {
      hilog.error(0x30, TAG, 'extractZip failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private listEntries(args: Record<string, Object>, callback: KuiklyRenderCallback | null): void {
    const zipPath = String(args['zipPath'] ?? '');
    try {
      const entries = this.readZipEntries(zipPath);
      callback?.({ ok: true, entries });
    } catch (err) {
      hilog.error(0x30, TAG, 'listEntries failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, entries: [], message: String(err) });
    }
  }

  /** 列出 zip/apk 内当前目录的直接子项，仅折叠一层，不把全部条目塞进 UI。 */
  private listArchiveChildren(args: Record<string, Object>, callback: KuiklyRenderCallback | null): void {
    const zipPath = String(args['zipPath'] ?? '');
    const innerPath = String(args['innerPath'] ?? '');
    try {
      const normalized = innerPath.replace(/\\/g, '/').replace(/^\/+|\/+$/g, '');
      if (normalized.split('/').includes('..')) {
        callback?.({ ok: false, entries: [], message: 'Invalid inner path' });
        return;
      }
      const prefix = normalized ? normalized + '/' : '';
      const children = new Map<string, ZipChildInfo>();
      for (const entry of this.readZipEntries(zipPath)) {
        const name = entry.name;
        if (!this.safeMember(name)) continue;
        if (prefix && !name.startsWith(prefix)) continue;
        const remainder = name.substring(prefix.length);
        const childName = remainder.split('/')[0];
        if (!childName) continue;
        const path = prefix + childName;
        const isDir = remainder.includes('/') || name.endsWith('/');
        const current = children.get(path);
        if (!current || (isDir && !current.isDir)) {
          children.set(path, {
            name: childName,
            path: path,
            isDir: isDir,
            size: isDir ? 0 : entry.size,
            modified: entry.modified,
          });
        }
      }
      callback?.({ ok: true, entries: Array.from(children.values()) });
    } catch (err) {
      hilog.error(0x30, TAG, 'listArchiveChildren failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, entries: [], message: String(err) });
    }
  }

  /** 解析 zip 中央目录（EOCD 0x06054b50 -> CEN 0x02014b50），列出条目元数据。 */
  private safeMember(name: string): boolean {
    if (!name || name.startsWith('/') || name.includes('\\') || name.includes('\u0000') ||
        name.includes('//') || /^[A-Za-z]:/.test(name)) return false;
    const parts = name.split('/');
    return !parts.includes('..') && !parts.includes('.');
  }

  private readZipEntries(zipPath: string): ZipEntryInfo[] {
    const file = fs.openSync(zipPath, fs.OpenMode.READ_ONLY);
    try {
      // Only read the EOCD and central directory, even for a large APK.
      const length = fs.statSync(file.fd).size;
      const tailSize = Math.min(length, 65557);
      const tail = new ArrayBuffer(tailSize);
      if (fs.readSync(file.fd, tail, { offset: length - tailSize, length: tailSize }) !== tailSize) {
        throw new Error('Truncated ZIP');
      }
      const end = new DataView(tail);
      let eocd = tailSize - 22;
      while (eocd >= 0 && (end.getUint32(eocd, true) !== 0x06054b50 ||
          eocd + 22 + end.getUint16(eocd + 20, true) !== tailSize)) eocd--;
      if (eocd < 0) throw new Error('Invalid ZIP archive');
      const count = end.getUint16(eocd + 10, true);
      const size = end.getUint32(eocd + 12, true);
      const start = end.getUint32(eocd + 16, true);
      if (start + size > length - tailSize + eocd || size > 64 * 1024 * 1024 || count === 65535) {
        throw new Error('Invalid or unsupported ZIP directory');
      }
      if (!count) return [];
      const buf = new ArrayBuffer(size);
      if (fs.readSync(file.fd, buf, { offset: start, length: size }) !== size) throw new Error('Truncated ZIP directory');
      const u8 = new Uint8Array(buf);
      const dv = new DataView(buf);
      let off = 0;
      const entries: ZipEntryInfo[] = [];
      for (let n = 0; n < count; n++) {
        if (off + 46 > size || dv.getUint32(off, true) !== 0x02014b50 ||
            (dv.getUint16(off + 40, true) & 0xf000) === 0xa000) throw new Error('Invalid or symbolic ZIP entry');
        const dosTime = dv.getUint16(off + 12, true);
        const dosDate = dv.getUint16(off + 14, true);
        const compressedSize = dv.getUint32(off + 20, true);
        const uncompressedSize = dv.getUint32(off + 24, true);
        const nameLen = dv.getUint16(off + 28, true);
        const extraLen = dv.getUint16(off + 30, true);
        const commentLen = dv.getUint16(off + 32, true);
        if (off + 46 + nameLen + extraLen + commentLen > size) throw new Error('Truncated ZIP entry');
        const name = buffer.from(u8.subarray(off + 46, off + 46 + nameLen)).toString('utf-8');
        const modified = Date.UTC(
          1980 + ((dosDate >> 9) & 0x7f), ((dosDate >> 5) & 0x0f) - 1, dosDate & 0x1f,
          (dosTime >> 11) & 0x1f, (dosTime >> 5) & 0x3f, (dosTime & 0x1f) * 2,
        );
        entries.push({ name, size: uncompressedSize, compressedSize, modified });
        off += 46 + nameLen + extraLen + commentLen;
      }
      return entries;
    } finally {
      fs.closeSync(file);
    }
  }

  /** 使用 @ohos/commons-compress 的 gzipFile 压缩单个文件。 */
  private async gzipFile(args: Record<string, Object>, callback: KuiklyRenderCallback | null): Promise<void> {
    const src = String(args['srcPath'] ?? '');
    const out = String(args['outGzPath'] ?? '');
    if (!src || !out) {
      callback?.({ ok: false, message: '源路径或目标 gz 路径为空' });
      return;
    }
    try {
      this.ensureParent(out);
      const ok = await ccGzipFile(src, out);
      callback?.(ok ? { ok: true } : { ok: false, message: 'gzip 压缩失败' });
    } catch (err) {
      hilog.error(0x30, TAG, 'gzipFile failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  /** 使用 @ohos/commons-compress 的 unGzipFile 解压单个 .gz 文件。 */
  private async gunzipFile(args: Record<string, Object>, callback: KuiklyRenderCallback | null): Promise<void> {
    const gzPath = String(args['gzPath'] ?? '');
    const outPath = String(args['outPath'] ?? '');
    if (!gzPath || !outPath) {
      callback?.({ ok: false, message: 'gz 路径或目标路径为空' });
      return;
    }
    try {
      this.ensureParent(outPath);
      const ok = await ccUnGzipFile(gzPath, outPath);
      callback?.(ok ? { ok: true } : { ok: false, message: 'gzip 解压失败' });
    } catch (err) {
      hilog.error(0x30, TAG, 'gunzipFile failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  /** 通过 @ohos/commons-compress 压缩单个文件（gz / deflate / zstd / lz4 / snappy）。 */
  private async compressStreamFile(args: Record<string, Object>, callback: KuiklyRenderCallback | null): Promise<void> {
    const src = String(args['srcPath'] ?? '');
    const out = String(args['outPath'] ?? '');
    const format = String(args['format'] ?? 'gz').toLowerCase();
    if (!src || !out) {
      callback?.({ ok: false, message: '源路径或目标路径为空' });
      return;
    }
    try {
      this.ensureParent(out);
      let ok = false;
      switch (format) {
        case 'gz':
        case 'gzip':
          ok = await ccGzipFile(src, out);
          break;
        case 'deflate':
          ok = await DeflateFile(src, out);
          break;
        case 'zstd':
        case 'zst':
          ok = await zstdCompress(src, out);
          break;
        case 'lz4':
          ok = await lz4Compressed(src, out);
          break;
        case 'snappy':
        case 'sz':
          ok = await snappyCompress(src, out);
          break;
        case 'bzip2':
        case 'bz2':
          this.copyCompressed(src, out, CompressorStreamFactory.BZIP2, true);
          ok = true;
          break;
        case 'xz':
          this.copyCompressed(src, out, CompressorStreamFactory.XZ, true);
          ok = true;
          break;
        default:
          callback?.({ ok: false, message: `不支持的压缩格式: ${format}` });
          return;
      }
      callback?.(ok ? { ok: true } : { ok: false, message: `${format} 压缩失败` });
    } catch (err) {
      hilog.error(0x30, TAG, 'compressStreamFile failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  /** 通过 @ohos/commons-compress 解压单个文件（gz / deflate / zstd / lz4 / snappy）。 */
  private async decompressStreamFile(args: Record<string, Object>, callback: KuiklyRenderCallback | null): Promise<void> {
    const src = String(args['srcPath'] ?? '');
    const out = String(args['outPath'] ?? '');
    const format = String(args['format'] ?? 'gz').toLowerCase();
    if (!src || !out) {
      callback?.({ ok: false, message: '源路径或目标路径为空' });
      return;
    }
    try {
      this.ensureParent(out);
      let ok = false;
      switch (format) {
        case 'gz':
        case 'gzip':
          ok = await ccUnGzipFile(src, out);
          break;
        case 'deflate':
          ok = await InflateFile(src, out);
          break;
        case 'zstd':
        case 'zst':
          ok = await zstdDecompress(src, out);
          break;
        case 'lz4':
          ok = await lz4Decompressed(src, out);
          break;
        case 'snappy':
        case 'sz':
          ok = await snappyUncompress(src, out);
          break;
        case 'bzip2':
        case 'bz2':
          this.copyCompressed(src, out, CompressorStreamFactory.BZIP2, false);
          ok = true;
          break;
        case 'xz':
          this.copyCompressed(src, out, CompressorStreamFactory.XZ, false);
          ok = true;
          break;
        case 'br':
        case 'brotli':
          this.copyCompressed(src, out, CompressorStreamFactory.BROTLI, false);
          ok = true;
          break;
        case 'z':
          this.copyCompressed(src, out, CompressorStreamFactory.Z, false);
          ok = true;
          break;
        default:
          callback?.({ ok: false, message: `不支持的解压格式: ${format}` });
          return;
      }
      callback?.(ok ? { ok: true } : { ok: false, message: `${format} 解压失败` });
    } catch (err) {
      hilog.error(0x30, TAG, 'decompressStreamFile failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  /** 使用 CompressorStreamFactory 做单文件流压缩/解压（bzip2/xz/brotli/z）。 */
  private copyCompressed(src: string, out: string, format: string, compress: boolean): void {
    const input = new InputStream();
    input.setFilePath(src);
    const output = new OutputStream();
    output.setFilePath(out);
    const factory = CompressorStreamFactory.SINGLETON;
    try {
      if (compress) {
        const cos = factory.createCompressorOutputStream(format, output);
        IOUtils.copyStream(input, cos);
        cos.close();
      } else {
        const cis = factory.createCompressorNameInputStream(format, input);
        IOUtils.copyStream(cis, output);
        cis.close();
      }
    } finally {
      output.close();
    }
  }

  /** 使用 @ohos/commons-compress 的 TarArchiveOutputStream 打包文件/目录为 tar。 */
  private compressTar(args: Record<string, Object>, callback: KuiklyRenderCallback | null): void {
    const paths: string[] = this.parseStringArray(String(args['paths'] ?? '[]'));
    const outTarPath = String(args['outTarPath'] ?? '');
    if (paths.length === 0 || !outTarPath) {
      callback?.({ ok: false, message: '源路径列表或目标 tar 路径为空' });
      return;
    }
    try {
      this.ensureParent(outTarPath);
      const output = new OutputStream();
      output.setFilePath(outTarPath);
      const tarOut = new TarArchiveOutputStream(output, TarArchiveOutputStream.BLOCK_SIZE_UNSPECIFIED, 'UTF-8');
      for (const src of paths) {
        const base = this.leafName(src);
        this.writeTarEntry(tarOut, src, base);
      }
      tarOut.finish();
      tarOut.close();
      output.close();
      callback?.({ ok: true });
    } catch (err) {
      hilog.error(0x30, TAG, 'compressTar failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  /** 递归把文件/目录写入 TarArchiveOutputStream。 */
  private writeTarEntry(tarOut: TarArchiveOutputStream, path: string, entryName: string): void {
    const stat = fs.statSync(path);
    if (stat.isDirectory()) {
      const dirEntry = new TarArchiveEntry();
      dirEntry.tarArchiveEntryPreserveAbsolutePath2(entryName.endsWith('/') ? entryName : entryName + '/', false);
      tarOut.putArchiveEntry(dirEntry);
      tarOut.closeArchiveEntry();
      const names: string[] = fs.listFileSync(path);
      for (const name of names) {
        this.writeTarEntry(tarOut, `${path}/${name}`, `${entryName}/${name}`);
      }
    } else {
      const file = fs.openSync(path, fs.OpenMode.READ_ONLY);
      let data: Int8Array;
      try {
        const buf = new ArrayBuffer(stat.size);
        fs.readSync(file.fd, buf, { offset: 0, length: stat.size });
        data = new Int8Array(buf);
      } finally {
        fs.closeSync(file);
      }
      const entry = new TarArchiveEntry();
      entry.tarArchiveEntryPreserveAbsolutePath2(entryName, false);
      entry.setSize(Long.fromNumber(stat.size));
      tarOut.putArchiveEntry(entry);
      tarOut.writeBytes(data);
      tarOut.closeArchiveEntry();
    }
  }

  /** 使用 @ohos/commons-compress 的 TarArchiveInputStream 解包 tar 到目标目录。 */
  private extractTar(args: Record<string, Object>, callback: KuiklyRenderCallback | null): void {
    const tarPath = String(args['tarPath'] ?? '');
    const outDir = String(args['outDir'] ?? '');
    if (!tarPath || !outDir) {
      callback?.({ ok: false, message: 'tar 路径或目标目录为空' });
      return;
    }
    try {
      fs.mkdirSync(outDir, true);
      const input = new InputStream();
      input.setFilePath(tarPath);
      const tarIn = new TarArchiveInputStream(input, 10240, 512, 'UTF-8', true);
      let entry: TarArchiveEntry | null = tarIn.getNextTarEntry();
      while (entry !== null) {
        const name = entry.getName();
        if (name && name.indexOf('..') < 0) {
          const target = `${outDir}/${name.replace(/^\/+/, '')}`;
          if (entry.isDirectory()) {
            fs.mkdirSync(target, true);
          } else {
            this.ensureParent(target);
            const data = new Uint8Array(entry.getSize().toNumber());
            let offset = 0;
            let n = tarIn.readBytes(new Int8Array(data.buffer, offset, data.length - offset));
            while (n > 0 && offset + n < data.length) {
              offset += n;
              n = tarIn.readBytes(new Int8Array(data.buffer, offset, data.length - offset));
            }
            const file = fs.openSync(target, fs.OpenMode.CREATE | fs.OpenMode.TRUNC | fs.OpenMode.WRITE_ONLY);
            try {
              fs.writeSync(file.fd, data.buffer, { offset: 0, length: data.length });
            } finally {
              fs.closeSync(file);
            }
          }
        }
        entry = tarIn.getNextTarEntry();
      }
      tarIn.close();
      callback?.({ ok: true });
    } catch (err) {
      hilog.error(0x30, TAG, 'extractTar failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private leafName(path: string): string {
    const clean = path.replace(/\/+$/, '');
    const idx = clean.lastIndexOf('/');
    return idx >= 0 ? clean.substring(idx + 1) : clean;
  }
}
