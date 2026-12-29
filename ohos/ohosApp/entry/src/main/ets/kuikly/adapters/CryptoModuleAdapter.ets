import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
import { cryptoFramework } from '@kit.CryptoArchitectureKit';
import { buffer } from '@kit.ArkTS';
import { hilog } from '@kit.PerformanceAnalysisKit';
import { fileIo as fs } from '@kit.CoreFileKit';

const TAG = 'FileHarborCrypto';
const EMPTY_AAD = new Uint8Array(0);

/**
 * Kuikly 自定义 Module：KRCryptoModule 的鸿蒙 ArkTS 实现。
 * 基于 @kit.CryptoArchitectureKit（cryptoFramework），提供系统安全随机数、SHA-256 与 AES-256-GCM。
 * 与 ohos/kuikly-shared/.../crypto/CryptoNativeModule.kt 的 moduleName() 严格一致。
 */
export class CryptoModuleAdapter extends KuiklyRenderBaseModule {
  static readonly MODULE_NAME = 'KRCryptoModule';

  syncMode(): boolean {
    return true;
  }

  call(method: string, params: KRAny, callback: KuiklyRenderCallback | null): KRAny {
    const args = typeof params === 'string' ? this.parseObject(params) : (params as Record<string, Object>);
    switch (method) {
      case 'randomBytes':
        this.randomBytes(args, callback);
        return null;
      case 'sha256':
        this.sha256(args, callback);
        return null;
      case 'hashFile':
        this.hashFile(args, callback);
        return null;
      case 'aesGcmEncrypt':
        this.aesGcm('aesGcmEncrypt', args, callback);
        return null;
      case 'aesGcmDecrypt':
        this.aesGcm('aesGcmDecrypt', args, callback);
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

  private async randomBytes(args: Record<string, Object>, callback: KuiklyRenderCallback | null): Promise<void> {
    const size = Math.max(1, Math.min(4096, Number(args['size'] ?? 32)));
    try {
      const rand = cryptoFramework.createRandom();
      const blob = await rand.generateRandom(size);
      callback?.({ ok: true, base64: buffer.from(blob.data).toString('base64') });
    } catch (err) {
      hilog.error(0x30, TAG, 'randomBytes failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async sha256(args: Record<string, Object>, callback: KuiklyRenderCallback | null): Promise<void> {
    try {
      const data = buffer.from(String(args['base64'] ?? ''), 'base64');
      const md = cryptoFramework.createMd('SHA256');
      await md.update({ data: new Uint8Array(data.buffer as ArrayBuffer) });
      const digest = await md.digest();
      callback?.({ ok: true, base64: buffer.from(digest.data).toString('base64') });
    } catch (err) {
      hilog.error(0x30, TAG, 'sha256 failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private static toHex(data: Uint8Array): string {
    const digits = '0123456789abcdef';
    let out = '';
    data.forEach((byte: number): void => {
      out += digits.charAt((byte >> 4) & 0x0f) + digits.charAt(byte & 0x0f);
    });
    return out;
  }

  private async hashFile(args: Record<string, Object>, callback: KuiklyRenderCallback | null): Promise<void> {
    const path = String(args['path'] ?? '');
    let file: fs.File | undefined;
    try {
      file = fs.openSync(path, fs.OpenMode.READ_ONLY);
      const md5 = cryptoFramework.createMd('MD5');
      const sha256 = cryptoFramework.createMd('SHA256');
      const sha1 = cryptoFramework.createMd('SHA1');
      const chunkSize = 256 * 1024;
      const buf = new ArrayBuffer(chunkSize);
      let offset = 0;
      while (true) {
        const len = fs.readSync(file.fd, buf, { offset: offset, length: chunkSize });
        if (len <= 0) break;
        offset += len;
        const slice = new Uint8Array(buf.slice(0, len));
        await md5.update({ data: slice });
        await sha256.update({ data: slice });
        await sha1.update({ data: slice });
      }
      const d5 = await md5.digest();
      const d256 = await sha256.digest();
      const d1 = await sha1.digest();
      callback?.({
        ok: true,
        md5: CryptoModuleAdapter.toHex(d5.data),
        sha256: CryptoModuleAdapter.toHex(d256.data),
        sha1: CryptoModuleAdapter.toHex(d1.data),
      });
    } catch (err) {
      hilog.error(0x30, TAG, 'hashFile failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    } finally {
      if (file) fs.closeSync(file);
    }
  }

  private async aesGcm(
    op: 'aesGcmEncrypt' | 'aesGcmDecrypt',
    args: Record<string, Object>,
    callback: KuiklyRenderCallback | null,
  ): Promise<void> {
    try {
      const keyBytes = new Uint8Array(buffer.from(String(args['key'] ?? ''), 'base64').buffer);
      const ivBytes = new Uint8Array(buffer.from(String(args['iv'] ?? ''), 'base64').buffer);
      const payload = new Uint8Array(buffer.from(String(args[op === 'aesGcmEncrypt' ? 'plain' : 'cipher'] ?? ''), 'base64').buffer);
      const keyGen = cryptoFramework.createSymKeyGenerator('AES256');
      const symKey = await keyGen.convertKey({ data: keyBytes });
      const cipher = cryptoFramework.createCipher('AES256|GCM');
      // 与其他平台互通：AAD 置空；加密时 authTag 为输出占位，解密时取密文末尾 16 字节。
      let dataInput = payload;
      let authTag = new Uint8Array(16);
      if (op === 'aesGcmDecrypt') {
        if (payload.length < 16) throw new Error('密文长度不足（缺少 GCM tag）');
        dataInput = payload.subarray(0, payload.length - 16);
        authTag = payload.subarray(payload.length - 16);
      }
      const gcmParams: cryptoFramework.GcmParamsSpec = {
        algName: 'GcmParamsSpec',
        iv: { data: ivBytes },
        aad: { data: EMPTY_AAD },
        authTag: { data: authTag },
      };
      const mode = op === 'aesGcmEncrypt'
        ? cryptoFramework.CryptoMode.ENCRYPT_MODE
        : cryptoFramework.CryptoMode.DECRYPT_MODE;
      await cipher.init(mode, symKey, gcmParams);
      const out = await cipher.doFinal({ data: dataInput });
      callback?.({ ok: true, base64: buffer.from(out.data).toString('base64') });
    } catch (err) {
      hilog.error(0x30, TAG, '%{public}s failed: %{public}s', op, JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }
}
