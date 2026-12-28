import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
import { socket } from '@kit.NetworkKit';
import { buffer } from '@kit.ArkTS';
import { hilog } from '@kit.PerformanceAnalysisKit';

const TAG = 'FileHarborLanDiscovery';
const UDP_PORT = 53417;
const MULTICAST_ADDRESS = '224.0.0.167';
const PROTOCOL_VERSION = 'fileharbor-lan-1';
const BROADCAST_INTERVAL_MS = 2000;
const DISCOVERY_TIMEOUT_MS = 30000;

interface LanDeviceInfo {
  deviceId: string;
  deviceName: string;
  deviceType: string;
  ipAddress: string;
  port: number;
  wsPort: number;
  protocolVersion: string;
  protocol: string;
  lastSeenTime: number;
}

interface Announcement {
  appProtocol?: string;
  deviceId?: string;
  deviceName?: string;
  deviceType?: string;
  httpPort?: number;
  wsPort?: number;
  protocol?: string;
  announce?: boolean;
  timestamp?: number;
}

/**
 * Kuikly 自定义 Module：KRLanDiscoveryModule 的鸿蒙 ArkTS 实现。
 * 基于 @kit.NetworkKit 的 MulticastSocket 实现与主应用一致的 UDP 组播心跳协议
 * （224.0.0.167:53417、fileharbor-lan-1），补齐鸿蒙端局域网「发现层」。
 * 与 LanDiscoveryNativeModule.kt 的 moduleName() 严格一致。
 */
export class LanDiscoveryModuleAdapter extends KuiklyRenderBaseModule {
  static readonly MODULE_NAME = 'KRLanDiscoveryModule';

  private sock: socket.MulticastSocket | null = null;
  private running = false;
  private announceTimer: number = -1;
  private cleanupTimer: number = -1;
  private devices: Map<string, LanDeviceInfo> = new Map();
  private localDeviceId = '';
  private localAlias = '';
  private localPort = UDP_PORT;
  private localDeviceType = 'mobile';
  private localProtocol = 'http';

  syncMode(): boolean {
    return true;
  }

  call(method: string, params: KRAny, callback: KuiklyRenderCallback | null): KRAny {
    const args = typeof params === 'string' ? this.parseObject(params) : (params as Record<string, Object>);
    switch (method) {
      case 'setLocalInfo':
        this.localDeviceId = String(args['deviceId'] ?? '');
        this.localAlias = String(args['alias'] ?? '');
        this.localPort = Number(args['port'] ?? UDP_PORT);
        this.localDeviceType = String(args['deviceType'] ?? 'mobile');
        this.localProtocol = String(args['protocol'] ?? 'http');
        callback?.({ ok: true });
        return null;
      case 'start':
        this.start(callback);
        return null;
      case 'stop':
        this.stop(callback);
        return null;
      case 'getDevices':
        callback?.({ ok: true, devices: this.snapshot() });
        return null;
      case 'status':
        callback?.({
          running: this.running,
          deviceId: this.localDeviceId,
          port: this.localPort,
          count: this.snapshot().length,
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

  private async start(callback: KuiklyRenderCallback | null): Promise<void> {
    if (this.running) {
      callback?.({ ok: true, message: '发现服务已在运行' });
      return;
    }
    const srv = socket.constructMulticastSocketInstance();
    try {
      await srv.bind({ address: '0.0.0.0', port: UDP_PORT, family: 1 });
      await srv.setExtraOptions({ broadcast: true });
      await srv.setMulticastTTL(1);
      await srv.addMembership({ address: MULTICAST_ADDRESS, port: UDP_PORT, family: 1 });
      srv.on('message', (info: socket.SocketMessageInfo) => {
        this.handleMessage(info);
      });
      this.sock = srv;
      this.running = true;
      this.announceTimer = setInterval(() => {
        this.announce();
      }, BROADCAST_INTERVAL_MS);
      this.cleanupTimer = setInterval(() => {
        this.pruneExpired();
      }, BROADCAST_INTERVAL_MS);
      this.announce();
      callback?.({ ok: true, port: UDP_PORT, multicast: MULTICAST_ADDRESS });
    } catch (err) {
      hilog.error(0x30, TAG, 'start failed: %{public}s', JSON.stringify(err));
      try {
        srv.close();
      } catch (e) {
        // ignore
      }
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async stop(callback: KuiklyRenderCallback | null): Promise<void> {
    if (this.announceTimer >= 0) {
      clearInterval(this.announceTimer);
      this.announceTimer = -1;
    }
    if (this.cleanupTimer >= 0) {
      clearInterval(this.cleanupTimer);
      this.cleanupTimer = -1;
    }
    this.running = false;
    const srv = this.sock;
    this.sock = null;
    if (srv) {
      try {
        await srv.dropMembership({ address: MULTICAST_ADDRESS, port: UDP_PORT, family: 1 });
      } catch (e) {
        // ignore
      }
      try {
        await srv.close();
      } catch (e) {
        // ignore
      }
    }
    callback?.({ ok: true });
  }

  private announce(): void {
    const srv = this.sock;
    if (!srv || !this.localDeviceId) return;
    const ann: Announcement = {
      appProtocol: PROTOCOL_VERSION,
      deviceId: this.localDeviceId,
      deviceName: this.localAlias,
      deviceType: this.localDeviceType,
      httpPort: this.localPort,
      wsPort: UDP_PORT + 1,
      protocol: this.localProtocol,
      announce: true,
      timestamp: Date.now(),
    };
    try {
      srv.send({
        data: JSON.stringify(ann),
        address: { address: MULTICAST_ADDRESS, port: UDP_PORT, family: 1 },
      }).catch((err: Object) => {
        hilog.warn(0x30, TAG, 'announce failed: %{public}s', JSON.stringify(err));
      });
    } catch (err) {
      hilog.warn(0x30, TAG, 'announce failed: %{public}s', JSON.stringify(err));
    }
  }

  private handleMessage(info: socket.SocketMessageInfo): void {
    try {
      const text = buffer.from(info.message).toString('utf-8');
      const ann = JSON.parse(text) as Announcement;
      if (ann.appProtocol !== PROTOCOL_VERSION || !ann.deviceId || ann.deviceId === this.localDeviceId) {
        return;
      }
      const now = Date.now();
      const device: LanDeviceInfo = {
        deviceId: ann.deviceId,
        deviceName: ann.deviceName && ann.deviceName.length > 0 ? ann.deviceName : ann.deviceId,
        deviceType: ann.deviceType ?? 'mobile',
        ipAddress: info.remoteInfo.address,
        port: ann.httpPort && ann.httpPort > 0 ? ann.httpPort : UDP_PORT,
        wsPort: ann.wsPort && ann.wsPort > 0 ? ann.wsPort : UDP_PORT + 1,
        protocolVersion: ann.appProtocol,
        protocol: ann.protocol && ann.protocol.length > 0 ? ann.protocol : 'http',
        lastSeenTime: now,
      };
      this.devices.set(device.deviceId, device);
      this.pruneExpired();
    } catch (err) {
      hilog.warn(0x30, TAG, 'parse announcement failed: %{public}s', JSON.stringify(err));
    }
  }

  private pruneExpired(): void {
    const now = Date.now();
    const ids: string[] = Array.from(this.devices.keys());
    for (const id of ids) {
      const device = this.devices.get(id);
      if (device && now - device.lastSeenTime > DISCOVERY_TIMEOUT_MS) {
        this.devices.delete(id);
      }
    }
  }

  private snapshot(): LanDeviceInfo[] {
    this.pruneExpired();
    const result: LanDeviceInfo[] = [];
    for (const device of this.devices.values()) {
      result.push(device);
    }
    return result;
  }
}
