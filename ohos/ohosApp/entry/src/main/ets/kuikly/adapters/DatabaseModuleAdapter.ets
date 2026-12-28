import { KRAny, KuiklyRenderBaseModule, KuiklyRenderCallback } from '@kuikly-open/render';
import { relationalStore } from '@kit.ArkData';
import { common } from '@kit.AbilityKit';
import { fileIo as fs } from '@kit.CoreFileKit';
import { hilog } from '@kit.PerformanceAnalysisKit';

const TAG = 'FileHarborDatabase';

/**
 * Kuikly 自定义 Module：KRDatabaseModule 的鸿蒙 ArkTS 实现。
 * 基于 @ohos.data.relationalStore（RDB / SQLite），
 * 与 ohos/kuikly-shared/.../database/DatabaseNativeModule.kt 的 moduleName() 严格一致。
 */
export class DatabaseModuleAdapter extends KuiklyRenderBaseModule {
  static readonly MODULE_NAME = 'KRDatabaseModule';

  private stores: Map<string, relationalStore.RdbStore> = new Map();
  private opening: Map<string, Promise<relationalStore.RdbStore>> = new Map();

  syncMode(): boolean {
    return true;
  }

  call(method: string, params: KRAny, callback: KuiklyRenderCallback | null): KRAny {
    const args = typeof params === 'string' ? this.parseObject(params) : (params as Record<string, Object>);
    switch (method) {
      case 'open':
        this.open(String(args['dbName'] ?? ''), callback);
        return null;
      case 'execute':
        this.execute(args, callback);
        return null;
      case 'query':
        this.query(args, callback);
        return null;
      case 'executeBatch':
        this.executeBatch(args, callback);
        return null;
      case 'close':
        this.close(String(args['dbName'] ?? ''), callback);
        return null;
      case 'importFile':
        this.importFile(String(args['sourcePath'] ?? ''), String(args['dbName'] ?? ''), callback);
        return null;
      case 'exportFile':
        this.exportFile(String(args['dbName'] ?? ''), String(args['destPath'] ?? ''), callback);
        return null;
      case 'listTables':
        this.listTables(String(args['dbName'] ?? ''), callback);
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

  private parseArgs(raw: string): relationalStore.ValueType[] {
    try {
      const arr: Object = JSON.parse(raw);
      if (Array.isArray(arr)) {
        return arr.map((v: Object) => v as relationalStore.ValueType);
      }
      return [];
    } catch (e) {
      return [];
    }
  }

  private getContext(): common.UIAbilityContext | undefined {
    return AppStorage.get<common.UIAbilityContext>('abilityContext');
  }

  private async open(dbName: string, callback: KuiklyRenderCallback | null): Promise<void> {
    if (!dbName) {
      callback?.({ ok: false, message: 'dbName 为空' });
      return;
    }
    try {
      await this.getStore(dbName);
      callback?.({ ok: true });
    } catch (err) {
      hilog.error(0x30, TAG, 'open %{public}s failed: %{public}s', dbName, JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private getStore(dbName: string): Promise<relationalStore.RdbStore> {
    const existing = this.stores.get(dbName);
    if (existing) return Promise.resolve(existing);
    const pending = this.opening.get(dbName);
    if (pending) return pending;
    const ctx = this.getContext();
    if (!ctx) return Promise.reject(new Error('abilityContext not initialized'));
    const config: relationalStore.StoreConfig = {
      name: dbName,
      securityLevel: relationalStore.SecurityLevel.S1,
    };
    const p = relationalStore.getRdbStore(ctx, config).then((store) => {
      this.stores.set(dbName, store);
      this.opening.delete(dbName);
      return store;
    }).catch((err: Object) => {
      this.opening.delete(dbName);
      throw new Error(String(err));
    });
    this.opening.set(dbName, p);
    return p;
  }

  private async execute(args: Record<string, Object>, callback: KuiklyRenderCallback | null): Promise<void> {
    const dbName = String(args['dbName'] ?? '');
    const sql = String(args['sql'] ?? '');
    const bind = this.parseArgs(String(args['args'] ?? '[]'));
    try {
      const store = await this.getStore(dbName);
      await store.executeSql(sql, bind);
      callback?.({ ok: true, changes: 0 });
    } catch (err) {
      hilog.error(0x30, TAG, 'execute failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private async query(args: Record<string, Object>, callback: KuiklyRenderCallback | null): Promise<void> {
    const dbName = String(args['dbName'] ?? '');
    const sql = String(args['sql'] ?? '');
    const bind = this.parseArgs(String(args['args'] ?? '[]'));
    try {
      const store = await this.getStore(dbName);
      const resultSet = await store.querySql(sql, bind);
      const columns = resultSet.columnNames;
      // 统一以字符串取值（getString 对 SQLite 的 INTEGER/REAL 列同样返回文本表示），
      // 避免依赖 API 18+ 的异步 getColumnType；数值由 Kotlin 侧按列解析。
      const rows: (string | null)[][] = [];
      while (resultSet.goToNextRow()) {
        const row: (string | null)[] = [];
        for (let i = 0; i < columns.length; i++) {
          row.push(resultSet.isColumnNull(i) ? null : resultSet.getString(i));
        }
        rows.push(row);
      }
      resultSet.close();
      callback?.({ ok: true, columns, rows });
    } catch (err) {
      hilog.error(0x30, TAG, 'query failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, columns: [], rows: [], message: String(err) });
    }
  }

  private async executeBatch(args: Record<string, Object>, callback: KuiklyRenderCallback | null): Promise<void> {
    const dbName = String(args['dbName'] ?? '');
    let sqls: string[] = [];
    try {
      const parsed: Object = JSON.parse(String(args['sqls'] ?? '[]'));
      if (Array.isArray(parsed)) sqls = parsed.map((v: Object) => String(v));
    } catch (e) {
      sqls = [];
    }
    try {
      const store = await this.getStore(dbName);
      await store.executeSql('BEGIN TRANSACTION');
      try {
        for (const sql of sqls) {
          await store.executeSql(sql);
        }
        await store.executeSql('COMMIT');
        callback?.({ ok: true });
      } catch (inner) {
        try {
          await store.executeSql('ROLLBACK');
        } catch (rb) {
          hilog.warn(0x30, TAG, 'rollback failed: %{public}s', JSON.stringify(rb));
        }
        throw new Error(String(inner));
      }
    } catch (err) {
      hilog.error(0x30, TAG, 'executeBatch failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  private close(dbName: string, callback: KuiklyRenderCallback | null): void {
    const store = this.stores.get(dbName);
    if (store) {
      store.close();
      this.stores.delete(dbName);
    }
    callback?.({ ok: true });
  }

  /** RdbStore 只能打开沙箱 database 目录下的库，故先把外部 .db 文件复制为指定 dbName 再打开。 */
  private async importFile(sourcePath: string, dbName: string, callback: KuiklyRenderCallback | null): Promise<void> {
    if (!sourcePath || !dbName) {
      callback?.({ ok: false, message: '源文件或库名为空' });
      return;
    }
    const ctx = this.getContext();
    if (!ctx) {
      callback?.({ ok: false, message: '无法获取 AbilityContext' });
      return;
    }
    try {
      this.close(dbName, null);
      const target = `${ctx.databaseDir}/${dbName}`;
      await fs.copyFile(sourcePath, target);
      await this.getStore(dbName);
      callback?.({ ok: true, dbName });
    } catch (err) {
      hilog.error(0x30, TAG, 'importFile failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  /** 关闭库并把沙箱内 database/<dbName> 导出到目标路径。 */
  private async exportFile(dbName: string, destPath: string, callback: KuiklyRenderCallback | null): Promise<void> {
    const ctx = this.getContext();
    if (!ctx || !dbName || !destPath) {
      callback?.({ ok: false, message: '参数或 AbilityContext 缺失' });
      return;
    }
    try {
      this.close(dbName, null);
      const source = `${ctx.databaseDir}/${dbName}`;
      const parent = destPath.substring(0, destPath.lastIndexOf('/'));
      if (parent) fs.mkdirSync(parent, true);
      await fs.copyFile(source, destPath);
      callback?.({ ok: true, destPath });
    } catch (err) {
      hilog.error(0x30, TAG, 'exportFile failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, message: String(err) });
    }
  }

  /** 列出用户表名（排除 sqlite_ 内部表与_sequence 等）。 */
  private async listTables(dbName: string, callback: KuiklyRenderCallback | null): Promise<void> {
    try {
      const store = await this.getStore(dbName);
      const resultSet = await store.querySql("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name", []);
      const tables: string[] = [];
      while (resultSet.goToNextRow()) {
        tables.push(resultSet.getString(0));
      }
      resultSet.close();
      callback?.({ ok: true, tables });
    } catch (err) {
      hilog.error(0x30, TAG, 'listTables failed: %{public}s', JSON.stringify(err));
      callback?.({ ok: false, tables: [], message: String(err) });
    }
  }
}
