import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
import { fileIo as fs } from '@kit.CoreFileKit';
import { http } from '@kit.NetworkKit';
import { buffer } from '@kit.ArkTS';
import { hilog } from '@kit.PerformanceAnalysisKit';
import { common } from '@kit.AbilityKit';

type TaskStatus = 'running' | 'paused' | 'done' | 'error' | 'canceled';

interface ProgressInfo {
  taskId: string;
  url: string;
  fileName: string;
  destPath: string;
  status: TaskStatus;
  total: number;
  downloaded: number;
  percent: number;
  threadCount: number;
  isM3u8: boolean;
  message: string;
}

interface DownloadTask {
  info: ProgressInfo;
  cancelFlag: boolean;
  pausedFlag: boolean;
  partsDone: number;
  partsTotal: number;
}

interface ChunkRange {
  index: number;
  start: number;
  end: number;
}

interface SegmentJob {
  index: number;
  url: string;
}

const TAG = 'FileHarborDownload';

/**
 * Kuikly 自定义 Module：KRDownloadModule 的鸿蒙 ArkTS 实现。
 * 支持多线程分块下载（HTTP Range）与 m3u8/HLS 分片下载并合并为 .ts 文件。
 */
export class DownloadModuleAdapter extends KuiklyRenderBaseModule {
  static readonly MODULE_NAME = 'KRDownloadModule';

  private tasks: Map<string, DownloadTask> = new Map();
  private seq: number = 0;

  syncMode(): boolean {
    return true;
  }

  call(method: string, params: KRAny, callback: KuiklyRenderCallback | null): KRAny {
    const args = typeof params === 'string' ? this.parseObject(params) : (params as Record<string, Object>);
    switch (method) {
      case 'start':
        this.start(args, callback);
        return null;
      case 'getProgress':
        return this.getProgress(String(args['taskId'] ?? ''));
      case 'listTasks':
        return this.listTasks();
      case 'pause':
        return this.pause(String(args['taskId'] ?? ''));
      case 'resume':
        return this.resume(String(args['taskId'] ?? ''));
      case 'cancel':
        return this.cancel(String(args['taskId'] ?? ''));
      case 'getDefaultDir':
        return this.getDefaultDir();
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

  private start(args: Record<string, Object>, callback: KuiklyRenderCallback | null): void {
    const url = String(args['url'] ?? '').trim();
    const destDir = String(args['destDir'] ?? '').trim();
    const threads = Math.max(1, Math.min(16, Number(args['threads'] ?? 4)));
    if (url.length === 0 || destDir.length === 0) {
      callback?.({ ok: false, message: 'URL 或保存目录为空' });
      return;
    }
    const isM3u8 = url.toLowerCase().split('?')[0].endsWith('.m3u8');
    const taskId = `dl_${Date.now()}_${++this.seq}`;
    const fileName = this.guessFileName(url, isM3u8);
    const info: ProgressInfo = {
      taskId,
      url,
      fileName,
      destPath: '',
      status: 'running',
      total: 0,
      downloaded: 0,
      percent: 0,
      threadCount: threads,
      isM3u8,
      message: '准备中',
    };
    const task: DownloadTask = {
      info,
      cancelFlag: false,
      pausedFlag: false,
      partsDone: 0,
      partsTotal: 0,
    };
    this.tasks.set(taskId, task);
    callback?.({ ok: true, taskId });

    if (isM3u8) {
      void this.runM3u8(task, url, destDir, fileName);
    } else {
      void this.runPlain(task, url, destDir, fileName, threads);
    }
  }

  private getDefaultDir(): string {
    const ctx = AppStorage.get<common.UIAbilityContext>('abilityContext');
    const base = ctx ? ctx.filesDir : '';
    const dir = base ? `${base}/Downloads` : '';
    if (dir) {
      try {
        fs.mkdirSync(dir, true);
      } catch (err) {
        hilog.warn(0x30, TAG, 'mkdir Downloads failed: %{public}s', JSON.stringify(err));
      }
    }
    return JSON.stringify({ dir });
  }

  private getProgress(taskId: string): string {
    const t = this.tasks.get(taskId);
    return JSON.stringify(t ? t.info : { taskId, status: 'error', message: '任务不存在' });
  }

  private listTasks(): string {
    const arr: ProgressInfo[] = [];
    this.tasks.forEach((t) => arr.push(t.info));
    return JSON.stringify({ tasks: arr });
  }

  private pause(taskId: string): string {
    const t = this.tasks.get(taskId);
    if (t && t.info.status === 'running') {
      t.pausedFlag = true;
      t.info.status = 'paused';
      t.info.message = '已暂停';
    }
    return JSON.stringify({ ok: t !== undefined });
  }

  private resume(taskId: string): string {
    const t = this.tasks.get(taskId);
    if (t && t.info.status === 'paused') {
      t.pausedFlag = false;
      t.info.status = 'running';
      t.info.message = '续传中';
    }
    return JSON.stringify({ ok: t !== undefined });
  }

  private cancel(taskId: string): string {
    const t = this.tasks.get(taskId);
    if (t) {
      t.cancelFlag = true;
      t.pausedFlag = false;
      t.info.status = 'canceled';
      t.info.message = '已取消';
    }
    return JSON.stringify({ ok: t !== undefined });
  }

  private guessFileName(url: string, isM3u8: boolean): string {
    const clean = url.split('?')[0];
    const last = clean.substring(clean.lastIndexOf('/') + 1);
    if (isM3u8) {
      const base = last.replace(/\.m3u8$/i, '');
      return `${base || 'playlist'}.ts`;
    }
    return last || `download_${Date.now()}`;
  }

  private async fetchBuffer(url: string, range?: ChunkRange): Promise<ArrayBuffer> {
    const client = http.createHttp();
    const headers: Record<string, string> = {};
    if (range) {
      headers['Range'] = `bytes=${range.start}-${range.end}`;
    }
    try {
      const resp = await client.request(url, {
        method: http.RequestMethod.GET,
        header: headers,
        expectDataType: http.HttpDataType.ARRAY_BUFFER,
        usingCache: false,
        connectTimeout: 20000,
        readTimeout: 60000,
      });
      const code = resp.responseCode;
      if (code < 200 || code >= 300) {
        throw new Error(`HTTP ${code}`);
      }
      if (typeof resp.result === 'string') {
        return buffer.from(resp.result, 'utf-8').buffer;
      }
      return resp.result as ArrayBuffer;
    } finally {
      client.destroy();
    }
  }

  private async fetchText(url: string): Promise<string> {
    const client = http.createHttp();
    try {
      const resp = await client.request(url, {
        method: http.RequestMethod.GET,
        usingCache: false,
        connectTimeout: 20000,
        readTimeout: 60000,
      });
      if (resp.responseCode < 200 || resp.responseCode >= 300) {
        throw new Error(`HTTP ${resp.responseCode}`);
      }
      if (typeof resp.result === 'string') {
        return resp.result;
      }
      return buffer.from(resp.result as ArrayBuffer).toString('utf-8');
    } finally {
      client.destroy();
    }
  }

  private async probeLength(url: string): Promise<number> {
    const client = http.createHttp();
    try {
      const resp = await client.request(url, {
        method: http.RequestMethod.HEAD,
        usingCache: false,
        connectTimeout: 20000,
        readTimeout: 30000,
      });
      const header = resp.header as Record<string, string>;
      const len = header['content-length'] ?? header['Content-Length'] ?? '0';
      return Number(len) || 0;
    } catch (e) {
      return 0;
    } finally {
      client.destroy();
    }
  }

  /** 普通文件多线程分块下载。 */
  private async runPlain(task: DownloadTask, url: string, destDir: string, fileName: string, threads: number): Promise<void> {
    const info = task.info;
    try {
      info.message = '探测文件大小';
      const total = await this.probeLength(url);
      const destPath = `${destDir.endsWith('/') ? destDir : destDir + '/'}${fileName}`;
      info.destPath = destPath;
      info.total = total;
      if (task.cancelFlag) return;

      if (total <= 0 || threads <= 1) {
        await this.runSingleStream(task, url, destPath);
        return;
      }

      // 预分配文件，各线程按 offset 并行写入
      const fd = fs.openSync(destPath, fs.OpenMode.CREATE | fs.OpenMode.TRUNC | fs.OpenMode.WRITE_ONLY).fd;
      fs.truncateSync(fd, total);
      fs.closeSync(fd);

      const chunkSize = Math.ceil(total / threads);
      const ranges: ChunkRange[] = [];
      for (let i = 0; i < threads; i++) {
        const start = i * chunkSize;
        const end = Math.min(total - 1, start + chunkSize - 1);
        if (start <= end) ranges.push({ index: i, start, end });
      }
      task.partsTotal = ranges.length;
      info.message = `${ranges.length} 线程下载中`;
      info.threadCount = ranges.length;

      const writers = ranges.map((r) => this.downloadChunk(task, url, destPath, r));
      await Promise.all(writers);
      if (task.cancelFlag) return;
      if (task.pausedFlag) {
        info.message = '已暂停（可继续）';
        return;
      }
      if (info.downloaded >= total) {
        info.status = 'done';
        info.percent = 100;
        info.message = '下载完成';
      }
    } catch (err) {
      hilog.error(0x30, TAG, 'runPlain failed: %{public}s', JSON.stringify(err));
      info.status = 'error';
      info.message = String(err);
    }
  }

  private async downloadChunk(task: DownloadTask, url: string, destPath: string, range: ChunkRange): Promise<void> {
    if (task.cancelFlag || task.pausedFlag) return;
    const fd = fs.openSync(destPath, fs.OpenMode.WRITE_ONLY).fd;
    try {
      const data = await this.fetchBuffer(url, range);
      if (task.cancelFlag || task.pausedFlag) return;
      const bytes = new Uint8Array(data);
      await fs.write(fd, data, { offset: range.start });
      task.info.downloaded += bytes.byteLength;
      task.partsDone++;
      task.info.percent = task.info.total > 0
        ? Math.min(100, Math.floor(task.info.downloaded * 100 / task.info.total))
        : 100;
    } finally {
      fs.closeSync(fd);
    }
  }

  /** 不支持 Range 或单线程时，流式下载。 */
  private async runSingleStream(task: DownloadTask, url: string, destPath: string): Promise<void> {
    const fd = fs.openSync(destPath, fs.OpenMode.CREATE | fs.OpenMode.TRUNC | fs.OpenMode.WRITE_ONLY).fd;
    try {
      const data = await this.fetchBuffer(url);
      if (task.cancelFlag) return;
      await fs.write(fd, data, { offset: 0 });
      const len = new Uint8Array(data).byteLength;
      task.info.downloaded = len;
      task.info.total = len;
      task.info.percent = 100;
      task.info.status = 'done';
      task.info.message = '下载完成';
    } finally {
      fs.closeSync(fd);
    }
  }

  /** m3u8/HLS 下载：解析播放列表，并发下载分片，按序合并为 .ts。 */
  private async runM3u8(task: DownloadTask, url: string, destDir: string, fileName: string): Promise<void> {
    const info = task.info;
    try {
      info.message = '解析播放列表';
      let playlist = await this.fetchText(url);
      if (task.cancelFlag) return;

      // master playlist：选最高带宽变体
      if (playlist.includes('#EXT-X-STREAM-INF')) {
        let bestBandwidth = -1;
        let bestUrl = '';
        const lines = playlist.split(/\r?\n/).map((l) => l.trim());
        for (let i = 0; i < lines.length; i++) {
          if (lines[i].startsWith('#EXT-X-STREAM-INF:')) {
            const m = lines[i].match(/BANDWIDTH=(\d+)/);
            const bw = m ? Number(m[1]) : 0;
            for (let j = i + 1; j < lines.length; j++) {
              if (lines[j].length === 0) continue;
              if (!lines[j].startsWith('#') && bw > bestBandwidth) {
                bestBandwidth = bw;
                bestUrl = this.resolveUrl(url, lines[j]);
              }
              break;
            }
          }
        }
        if (bestUrl.length === 0) throw new Error('未找到可用码率流');
        playlist = await this.fetchText(bestUrl);
        info.url = bestUrl;
      }

      // 检测 AES-128 加密
      const keyLine = playlist.split(/\r?\n/).find((l) => l.startsWith('#EXT-X-KEY:'));
      if (keyLine && !keyLine.includes('METHOD=NONE')) {
        throw new Error('暂不支持加密的 m3u8 (AES-128)');
      }

      const segments: SegmentJob[] = [];
      const lines = playlist.split(/\r?\n/).map((l) => l.trim());
      for (const line of lines) {
        if (line.length > 0 && !line.startsWith('#')) {
          segments.push({ index: segments.length, url: this.resolveUrl(info.url, line) });
        }
      }
      if (segments.length === 0) throw new Error('播放列表无分片');

      const destPath = `${destDir.endsWith('/') ? destDir : destDir + '/'}${fileName}`;
      info.destPath = destPath;
      info.total = segments.length;
      task.partsTotal = segments.length;
      info.message = `下载 ${segments.length} 个分片 (${info.threadCount} 并发)`;

      // 并发下载分片到临时目录
      const tmpDir = `${destPath}.parts`;
      fs.mkdirSync(tmpDir, true);
      await this.downloadSegmentsConcurrent(task, segments, tmpDir);

      if (task.cancelFlag || task.pausedFlag) {
        info.message = task.cancelFlag ? '已取消' : '已暂停（可继续）';
        return;
      }

      // 按序合并分片
      info.message = '合并分片';
      const outFd = fs.openSync(destPath, fs.OpenMode.CREATE | fs.OpenMode.TRUNC | fs.OpenMode.WRITE_ONLY).fd;
      try {
        for (const seg of segments) {
          const partPath = `${tmpDir}/${seg.index}.ts`;
          const partFile = fs.openSync(partPath, fs.OpenMode.READ_ONLY);
          try {
            const stat = fs.statSync(partFile.fd);
            const buf = new ArrayBuffer(stat.size);
            fs.readSync(partFile.fd, buf, { offset: 0, length: stat.size });
            await fs.write(outFd, buf);
          } finally {
            fs.closeSync(partFile);
          }
        }
      } finally {
        fs.closeSync(outFd);
      }
      this.removeDirRecursive(tmpDir);
      info.downloaded = segments.length;
      info.percent = 100;
      info.status = 'done';
      info.message = `完成 (${segments.length} 分片)`;
    } catch (err) {
      hilog.error(0x30, TAG, 'runM3u8 failed: %{public}s', JSON.stringify(err));
      info.status = 'error';
      info.message = String(err);
    }
  }

  private async downloadSegmentsConcurrent(task: DownloadTask, segments: SegmentJob[], tmpDir: string): Promise<void> {
    const concurrency = infoConcurrency(task.info.threadCount, segments.length);
    let cursor = 0;
    const workers: Promise<void>[] = [];
    for (let w = 0; w < concurrency; w++) {
      workers.push((async () => {
        while (cursor < segments.length) {
          if (task.cancelFlag || task.pausedFlag) return;
          const idx = cursor++;
          const seg = segments[idx];
          try {
            const data = await this.fetchBuffer(seg.url);
            if (task.cancelFlag || task.pausedFlag) return;
            const partPath = `${tmpDir}/${seg.index}.ts`;
            const fd = fs.openSync(partPath, fs.OpenMode.CREATE | fs.OpenMode.TRUNC | fs.OpenMode.WRITE_ONLY).fd;
            try {
              await fs.write(fd, data, { offset: 0 });
            } finally {
              fs.closeSync(fd);
            }
            task.info.downloaded++;
            task.partsDone++;
            task.info.percent = Math.min(99, Math.floor(task.info.downloaded * 100 / segments.length));
          } catch (err) {
            hilog.warn(0x30, TAG, 'segment %{public}d failed: %{public}s', idx, JSON.stringify(err));
          }
        }
      })());
    }
    await Promise.all(workers);
  }

  private resolveUrl(base: string, ref: string): string {
    if (ref.startsWith('http://') || ref.startsWith('https://')) return ref;
    const schemeEnd = base.indexOf('://');
    if (schemeEnd < 0) return ref;
    const scheme = base.substring(0, schemeEnd + 3);
    const rest = base.substring(schemeEnd + 3);
    const slash = rest.indexOf('/');
    const host = slash < 0 ? rest : rest.substring(0, slash);
    const path = slash < 0 ? '' : rest.substring(slash);
    if (ref.startsWith('/')) return `${scheme}${host}${ref}`;
    const lastSlash = path.lastIndexOf('/');
    const dir = lastSlash < 0 ? '' : path.substring(0, lastSlash);
    return `${scheme}${host}${dir}/${ref}`;
  }

  private removeDirRecursive(path: string): void {
    try {
      const names = fs.listFileSync(path);
      for (const name of names) {
        const full = `${path}/${name}`;
        const stat = fs.statSync(full);
        if (stat.isDirectory()) this.removeDirRecursive(full);
        else fs.unlinkSync(full);
      }
      fs.rmdirSync(path);
    } catch (err) {
      hilog.warn(0x30, TAG, 'cleanup failed: %{public}s', JSON.stringify(err));
    }
  }
}

function infoConcurrency(threads: number, total: number): number {
  return Math.max(1, Math.min(threads, total));
}
