package zhiqiu.app.fileharbor.ohos.database

import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * 鸿蒙端关系型数据库原生能力桥接（Kuikly Module）。
 * ArkTS 侧基于 @ohos.data.relationalStore（RDB / SQLite），在 KuiklyViewDelegate 中以同名注册。
 * RDB 为异步 API，因此所有方法走 asyncToNativeMethod + 回调。
 */
class DatabaseNativeModule : Module() {

    override fun moduleName(): String = MODULE_NAME

    /** 打开/创建数据库，回调 result["ok"] / result["message"]。 */
    fun open(dbName: String, callback: CallbackFn) {
        asyncToNativeMethod("open", JSONObject().apply { put("dbName", dbName) }, callback)
    }

    /** 执行写 SQL（CREATE/INSERT/UPDATE/DELETE），argsJson 为参数数组 JSON 字符串。
     * 回调 result["ok"] / result["changes"] / result["message"]。 */
    fun execute(dbName: String, sql: String, argsJson: String = "[]", callback: CallbackFn) {
        asyncToNativeMethod(
            "execute",
            JSONObject().apply {
                put("dbName", dbName)
                put("sql", sql)
                put("args", argsJson)
            },
            callback,
        )
    }

    /** 执行查询 SQL，回调 result["ok"] / result["columns"] / result["rows"]（行数组，每行为列值数组）/ result["message"]。 */
    fun query(dbName: String, sql: String, argsJson: String = "[]", callback: CallbackFn) {
        asyncToNativeMethod(
            "query",
            JSONObject().apply {
                put("dbName", dbName)
                put("sql", sql)
                put("args", argsJson)
            },
            callback,
        )
    }

    /** 批量执行写 SQL（同一事务），sqlsJson 为 SQL 字符串数组，回调 result["ok"] / result["message"]。 */
    fun executeBatch(dbName: String, sqlsJson: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "executeBatch",
            JSONObject().apply {
                put("dbName", dbName)
                put("sqls", sqlsJson)
            },
            callback,
        )
    }

    /** 关闭数据库，回调 result["ok"]。 */
    fun close(dbName: String, callback: CallbackFn) {
        asyncToNativeMethod("close", JSONObject().apply { put("dbName", dbName) }, callback)
    }

    /** 导入外部 .db 文件到沙箱并以 dbName 打开（RDB 只能打开沙箱 database 目录内的库）。 */
    fun importFile(sourcePath: String, dbName: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "importFile",
            JSONObject().apply {
                put("sourcePath", sourcePath)
                put("dbName", dbName)
            },
            callback,
        )
    }

    /** 关闭并导出沙箱内 database/<dbName> 到目标路径，回调 result["ok"] / result["destPath"]。 */
    fun exportFile(dbName: String, destPath: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "exportFile",
            JSONObject().apply {
                put("dbName", dbName)
                put("destPath", destPath)
            },
            callback,
        )
    }

    /** 列出用户表，回调 result["ok"] / result["tables"]。 */
    fun listTables(dbName: String, callback: CallbackFn) {
        asyncToNativeMethod("listTables", JSONObject().apply { put("dbName", dbName) }, callback)
    }

    companion object {
        const val MODULE_NAME = "KRDatabaseModule"
    }
}
