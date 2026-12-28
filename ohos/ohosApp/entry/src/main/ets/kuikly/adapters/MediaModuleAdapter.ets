import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
import { image } from '@kit.ImageKit';
import { media } from '@kit.MediaKit';
import { abilityAccessCtrl } from '@kit.AbilityKit';
import common from '@ohos.app.ability.common';
import { fileIo as fs } from '@kit.CoreFileKit';
import { hilog } from '@kit.PerformanceAnalysisKit';

const TAG = 'FileHarborMedia';

/**
 * Kuikly 自定义 Module：KRMediaModule 的鸿蒙 ArkTS 实现。
 * 图片基于 @kit.ImageKit（ImageSource 宽高/格式、PixelMap 缩放 + ImagePacker 缩略图）；
 * 音频基于 @kit.MediaKit（AVPlayer 播放控制、AVRecorder 录音）。
 * 与 MediaNativeModule.kt 的 moduleName() 严格一致。
 */
export class MediaModuleAdapter extends KuiklyRenderBaseModule {
  static readonly MODULE_NAME = 'KRMediaModule';

  private player: media.AVPlayer | null = null;
  private playerFd: number = -1;
  private recorder: media.AVRecorder | null = null;
  private recordFd: number = -1;
  private recordOutPath = '';

  syncMode(): boolean {
    return true;
  }

  call(method: string, params: KRAny, callback: KuiklyRenderCallback | null): KRAny {
    const args = typeof params === 'string' ? this.parseObject(params) : (params as Record<string, Object>);
    switch (method) {
      case 'imageInfo':
        this.imageInfo(String(args['filePath'] ?? ''), callback);
        return null;
      case 'imageThumbnail':
        this.imageThumbnail(
          String(args['filePath'] ?? ''),
          String(args['outPath'] ?? ''),
          Number(args['maxSide'] ?? 320),
          callback,
        );
        return null;
      case 'audioPlay':
        this.audioPlay(String(args['filePath'] ?? ''), callback);
        return null;
      case 'audioPause':
        this.audioPause(callback);
        return null;
      case 'audioStop':
        this.audioStop(callback);
        return null;
      case 'audioSeek':
        this.audioSeek(Number(args['positionMs'] ?? 0), callback);
        return null;
      case 'audioStatus':
        this.audioStatus(callback);
        return null;
      case 'audioRecordStart':
        this.audioRecordStart(String(args['outPath'] ?? ''), callback);
        return null;
      case 'audioRecordStop':
        this.audioRecordStop(callback);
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

  private async imageInfo(filePath: string, callback: KuiklyRenderCallback | null): Promise<void> {
    if (!filePath) {
      callback?.({ ok: false, message: '图片路径为空' });
      return;
    }
    try {
      const file = fs.openSync(filePath, fs.OpenMode.READ_ONLY);
      const source = image.createImageSource(file.fd);
      try {
        const info: image.ImageInfo = await source.getImageInfo();
        callback?.({ ok: true, width: info.size.width, height: info.size.height, format: info.pixelFormat });
      } finally {
        await source.release();
        fs.closeSync(file);
      }
    } catch (err) {
      hilog.error(0x30, TAG, 'imageInfo failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async imageThumbnail(
    filePath: string,
    outPath: string,
    maxSide: number,
    callback: KuiklyRenderCallback | null,
  ): Promise<void> {
    if (!filePath || !outPath) {
      callback?.({ ok: false, message: '图片路径或输出路径为空' });
      return;
    }
    try {
      const parent = outPath.substring(0, outPath.lastIndexOf('/'));
      if (parent) fs.mkdirSync(parent, true);
      const file = fs.openSync(filePath, fs.OpenMode.READ_ONLY);
      const source = image.createImageSource(file.fd);
      let pixelMap: image.PixelMap | null = null;
      try {
        const info: image.ImageInfo = await source.getImageInfo();
        const w = info.size.width;
        const h = info.size.height;
        const scale = Math.min(1, maxSide / Math.max(w, h));
        pixelMap = await source.createPixelMap({
          desiredSize: { width: Math.max(1, Math.round(w * scale)), height: Math.max(1, Math.round(h * scale)) },
        });
        const out = fs.openSync(outPath, fs.OpenMode.CREATE | fs.OpenMode.TRUNC | fs.OpenMode.WRITE_ONLY);
        try {
          const packer = image.createImagePacker();
          const packing: image.PackingOption = { format: 'image/png', quality: 90 };
          await packer.packToFile(pixelMap, out.fd, packing);
          packer.release();
        } finally {
          fs.closeSync(out);
        }
        callback?.({ ok: true, outPath });
      } finally {
        if (pixelMap) await pixelMap.release();
        await source.release();
        fs.closeSync(file);
      }
    } catch (err) {
      hilog.error(0x30, TAG, 'imageThumbnail failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async closePlayer(): Promise<void> {
    const p = this.player;
    this.player = null;
    const fd = this.playerFd;
    this.playerFd = -1;
    if (p) {
      try {
        await p.release();
      } catch (err) {
        hilog.warn(0x30, TAG, 'release player failed: %{public}s', JSON.stringify(err));
      }
    }
    if (fd >= 0) {
      try {
        fs.closeSync(fd);
      } catch (err) {
        hilog.warn(0x30, TAG, 'close player fd failed: %{public}s', JSON.stringify(err));
      }
    }
  }

  private async audioPlay(filePath: string, callback: KuiklyRenderCallback | null): Promise<void> {
    if (!filePath) {
      callback?.({ ok: false, message: '音频路径为空' });
      return;
    }
    await this.closePlayer();
    try {
      const file = fs.openSync(filePath, fs.OpenMode.READ_ONLY);
      let player: media.AVPlayer | null = null;
      try {
        const stat = fs.statSync(file.fd);
        player = await media.createAVPlayer();
        player.fdSrc = { fd: file.fd, offset: 0, length: stat.size };
        await player.prepare();
        await player.play();
        this.player = player;
        this.playerFd = file.fd;
        callback?.({ ok: true, duration: player.duration });
      } catch (inner) {
        if (player) await player.release();
        fs.closeSync(file.fd);
        throw new Error(String(inner));
      }
    } catch (err) {
      hilog.error(0x30, TAG, 'audioPlay failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async audioPause(callback: KuiklyRenderCallback | null): Promise<void> {
    const p = this.player;
    if (!p) {
      callback?.({ ok: false, message: '当前没有播放中的音频' });
      return;
    }
    try {
      await p.pause();
      callback?.({ ok: true });
    } catch (err) {
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async audioStop(callback: KuiklyRenderCallback | null): Promise<void> {
    await this.closePlayer();
    callback?.({ ok: true });
  }

  private async audioSeek(positionMs: number, callback: KuiklyRenderCallback | null): Promise<void> {
    const p = this.player;
    if (!p) {
      callback?.({ ok: false, message: '当前没有播放中的音频' });
      return;
    }
    try {
      p.seek(positionMs);
      callback?.({ ok: true, position: positionMs });
    } catch (err) {
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async audioStatus(callback: KuiklyRenderCallback | null): Promise<void> {
    const p = this.player;
    if (!p) {
      callback?.({ ok: true, playing: false, position: 0, duration: 0 });
      return;
    }
    callback?.({ ok: true, playing: p.state === 'playing', position: p.currentTime, duration: p.duration });
  }

  private async ensureMicPermission(): Promise<boolean> {
    const ctx = this.getContext();
    if (!ctx) return false;
    try {
      const atManager = abilityAccessCtrl.createAtManager();
      const result = await atManager.requestPermissionsFromUser(ctx, ['ohos.permission.MICROPHONE']);
      return result.authResults[0] === 0;
    } catch (err) {
      hilog.error(0x30, TAG, 'request mic failed: %{public}s', JSON.stringify(err));
      return false;
    }
  }

  private async audioRecordStart(outPath: string, callback: KuiklyRenderCallback | null): Promise<void> {
    if (!outPath) {
      callback?.({ ok: false, message: '录音输出路径为空' });
      return;
    }
    const granted = await this.ensureMicPermission();
    if (!granted) {
      callback?.({ ok: false, message: '麦克风权限未授予' });
      return;
    }
    if (this.recorder) {
      callback?.({ ok: false, message: '录音已在进行中' });
      return;
    }
    try {
      const parent = outPath.substring(0, outPath.lastIndexOf('/'));
      if (parent) fs.mkdirSync(parent, true);
      const file = fs.openSync(outPath, fs.OpenMode.CREATE | fs.OpenMode.TRUNC | fs.OpenMode.WRITE_ONLY);
      let recorder: media.AVRecorder | null = null;
      try {
        const config: media.AVRecorderConfig = {
          audioSourceType: media.AudioSourceType.AUDIO_SOURCE_TYPE_MIC,
          profile: {
            audioCodec: media.CodecMimeType.AUDIO_AAC,
            audioBitrate: 128000,
            audioChannels: 1,
            audioSampleRate: 44100,
            fileFormat: media.ContainerFormatType.CFT_MPEG_4A,
          },
          url: `fd://${file.fd}`,
        };
        recorder = await media.createAVRecorder();
        await recorder.prepare(config);
        await recorder.start();
        this.recorder = recorder;
        this.recordFd = file.fd;
        this.recordOutPath = outPath;
        callback?.({ ok: true, outPath });
      } catch (inner) {
        if (recorder) await recorder.release();
        fs.closeSync(file.fd);
        throw new Error(String(inner));
      }
    } catch (err) {
      hilog.error(0x30, TAG, 'audioRecordStart failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async audioRecordStop(callback: KuiklyRenderCallback | null): Promise<void> {
    const r = this.recorder;
    this.recorder = null;
    const outPath = this.recordOutPath;
    this.recordOutPath = '';
    if (!r) {
      callback?.({ ok: false, message: '当前没有录音' });
      return;
    }
    const fd = this.recordFd;
    this.recordFd = -1;
    try {
      await r.stop();
      await r.release();
      if (fd >= 0) fs.closeSync(fd);
      callback?.({ ok: true, outPath });
    } catch (err) {
      if (fd >= 0) {
        try {
          fs.closeSync(fd);
        } catch (e) {
          // ignore
        }
      }
      hilog.error(0x30, TAG, 'audioRecordStop failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }
}
