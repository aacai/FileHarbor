import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
import { http } from '@kit.NetworkKit';
import { buffer } from '@kit.ArkTS';
import { hilog } from '@kit.PerformanceAnalysisKit';

const TAG = 'FileHarborHttp';

/**
 * Kuikly 自定义 Module：KRHttpModule 的鸿蒙 ArkTS 实现。
 * 本项目鸿蒙端不使用 Ktor，统一经 @ohos.net.http 发起 HTTP 请求。
 * 与 ohos/kuikly-shared/.../http/HttpNativeModule.kt 的 moduleName() 严格一致。
 */
export class HttpModuleAdapter extends KuiklyRenderBaseModule {
  static readonly MODULE_NAME = 'KRHttpModule';

  syncMode(): boolean {
    return true;
  }

  call(method: string, params: KRAny, callback: KuiklyRenderCallback | null): KRAny {
    const args = typeof params === 'string' ? this.parseObject(params) : (params as Record<string, Object>);
    if (method === 'request') {
      this.request(args, callback);
    }
    return null;
  }

  private parseObject(raw: string): Record<string, Object> {
    try {
      const obj: Object = JSON.parse(raw);
      return obj as Record<string, Object>;
    } catch (e) {
      return {};
    }
  }

  private resolveMethod(method: string): http.RequestMethod | null {
    switch (method) {
      case 'GET': return http.RequestMethod.GET;
      case 'POST': return http.RequestMethod.POST;
      case 'PUT': return http.RequestMethod.PUT;
      case 'DELETE': return http.RequestMethod.DELETE;
      case 'HEAD': return http.RequestMethod.HEAD;
      case 'PATCH': return http.RequestMethod.PATCH;
      case 'OPTIONS': return http.RequestMethod.OPTIONS;
      default: return null;
    }
  }

  private async request(args: Record<string, Object>, callback: KuiklyRenderCallback | null): Promise<void> {
    const method = String(args['method'] ?? 'GET').toUpperCase();
    const url = String(args['url'] ?? '').trim();
    const timeoutMs = Math.max(1000, Number(args['timeoutMs'] ?? 20000));
    const headers: Record<string, string> = {};
    try {
      const parsed: Object = JSON.parse(String(args['headers'] ?? '{}'));
      const map = parsed as Record<string, Object>;
      for (const k of Object.keys(map)) {
        headers[k] = String(map[k]);
      }
    } catch (e) {
      // 请求头为空时使用默认
    }
    if (!url) {
      callback?.({ ok: false, message: 'URL 为空' });
      return;
    }
    const reqMethod = this.resolveMethod(method);
    if (reqMethod === null) {
      callback?.({ ok: false, message: `不支持的 HTTP 方法: ${method}` });
      return;
    }
    const client = http.createHttp();
    try {
      const bodyB64 = String(args['base64'] ?? '');
      const options: http.HttpRequestOptions = {
        method: reqMethod,
        header: headers,
        expectDataType: http.HttpDataType.ARRAY_BUFFER,
        usingCache: false,
        connectTimeout: timeoutMs,
        readTimeout: timeoutMs,
      };
      if (bodyB64.length > 0 && method !== 'GET' && method !== 'HEAD') {
        options.extraData = buffer.from(bodyB64, 'base64').buffer;
      }
      const resp = await client.request(url, options);
      const code = resp.responseCode;
      let bodyB64Out = '';
      if (resp.result instanceof ArrayBuffer) {
        bodyB64Out = buffer.from(resp.result).toString('base64');
      } else if (typeof resp.result === 'string') {
        bodyB64Out = buffer.from(resp.result, 'utf-8').toString('base64');
      }
      const respHeaders: Record<string, string> = {};
      const rawHeader = resp.header as Record<string, Object>;
      if (rawHeader) {
        for (const k of Object.keys(rawHeader)) {
          respHeaders[k] = String(rawHeader[k]);
        }
      }
      callback?.({
        ok: code >= 200 && code < 300,
        statusCode: code,
        headers: JSON.stringify(respHeaders),
        base64: bodyB64Out,
      });
    } catch (err) {
      hilog.error(0x30, TAG, 'request %{public}s failed: %{public}s', url, JSON.stringify(err));
      callback?.({ ok: false, statusCode: 0, headers: '{}', base64: '', message: String(err) });
    } finally {
      client.destroy();
    }
  }
}
