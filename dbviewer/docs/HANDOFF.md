# dbviewer 开发交接 · 2026-12-23

**接手位置：真实 MySQL 单表编辑已跑通，下一步做工作台多标签和 SQL 执行。** 先启动现有独立版，再看[新版设计与 7 张 ASCII 线框图](workbench-design.md)第 02、04、09 节。设计稿中的完整对象树、多标签和事务工具栏还没实现。

## 可以直接交给下一位 AI 的任务

> 在现有 dbviewer 上继续开发第一批 1A。先把 Workspace 中单份库、表、查询状态拆成按文档保存的状态，接入多标签、对象树和快捷打开，再把 Console 做成能运行当前语句或选区、查看结果和错误、停止执行、保存脚本的 SQL 编辑器。保持现有真实 MySQL 增删改可用，同时验证独立窗口和 FileHarbor 桌面入口。不要回头研究旧数据库页或 SQLite 编辑器。不要加演示数据入口。用隔离测试库做真实写入验证。完成后更新本文的进度、验证记录和剩余问题。

## 用户已经确定的方向

- 项目叫 **dbviewer**，以后会单独拆仓。独立版和嵌入版共用同一套界面与逻辑。FileHarbor 只负责装配、导航和宿主能力，工作台不能反向依赖宿主。
- 当前目标是本机 MySQL。用户明确希望能直接管理和编辑真实数据。运行界面只显示服务器数据，测试替身只放在测试源集。密码不写入代码、配置、文档或日志。
- 参考 Navicat 的功能覆盖，布局自行设计。用户认为现版偏旧、像 SaaS 后台。下一版减少大色块、宣传区、重复标题和占满整行的搜索框。重点留给对象树、标签、网格和 SQL。常用命令配现有图标，危险操作保留文字。
- 遵守仓库根目录 AGENTS.md。用 okui / OinkTheme / OinkMetrics 和已有 Outlined 图标。不要引入 Material 3 或依赖宿主 ui/m3 代理。窗口与组件按可用宽度布局。

## 已经能用的功能

| 区域 | 当前实现 | 还没有 |
| --- | --- | --- |
| 启动与连接 | 独立桌面窗口、FileHarbor 桌面侧边栏「DB 管理」。固定 127.0.0.1，默认端口 3306、用户名 root，可改端口和用户名，密码手输 | 远程主机、连接档案、SSH、自动重连。Android 仍走原入口 |
| 对象浏览 | 选库后宽屏显示表与视图目录，可搜索名称和注释，展示引擎、估算行数。进入表后左侧切换对象 | 完整树形分类、多文档标签、收藏、快速跳转、函数和事件管理 |
| 表格 | 每页 50 行，点表头排序，输入关键词后点击放大镜执行服务端搜索。窄屏按记录摘要展示。结构页展示字段、类型、默认值、注释和定位键 | 单元格原地编辑、多列筛选、冻结列、结构设计器 |
| 写入 | 点行进入记录表单，支持新增、修改、删除、NULL、空串、默认值、差异预览和单行提交。按键加锁复核原值，冲突时回滚 | 跨页草稿、多行批量提交、关闭窗口保护、外键跳转 |
| SQL | 选库后点 SQL，运行单条 SELECT，预览前 50 行，字段可能截断 | 当前语句或选区执行、脚本、自由 DML 和 DDL、手动事务、停止、历史、补全和执行计划 |

**写入边界。** 当前仅对具备可用主键或非空唯一键的 InnoDB 业务表开放记录编辑。系统库、视图、无可靠定位键和超长截断记录只读。已有记录的定位键、自增、生成列及二进制字段锁定。表格写入通过参数化 JDBC 单行事务完成。SQL 页只读不影响表格编辑。提交结果未知时先重读核对，不自动重试。

## 代码入口

以下路径以 dbviewer 为根，Kotlin 包为 `zhiqiu.dbviewer`。

| 文件 | 从这里接手 |
| --- | --- |
| [Catalog.kt](../workbench-core/src/commonMain/kotlin/zhiqiu/dbviewer/Catalog.kt) | Catalog 接口、Table、TableInfo、Browse、Field、Schema、Page、Change 与写入校验 |
| [LocalMySql.kt](../mysql-jdbc/src/main/kotlin/zhiqiu/dbviewer/LocalMySql.kt) | MySQL Connector/J，元数据、定位键、分页、冲突检查、事务写入、SELECT 预览 |
| [DatabaseWorkbench.kt](../workbench-ui/src/commonMain/kotlin/zhiqiu/dbviewer/DatabaseWorkbench.kt) | 公开入口、登录表单、Session、Workspace、Directory 和共用尺寸。多标签优先改这里 |
| [Overview.kt](../workbench-ui/src/commonMain/kotlin/zhiqiu/dbviewer/Overview.kt) | 宽屏库目录与对象搜索 |
| [TableView.kt](../workbench-ui/src/commonMain/kotlin/zhiqiu/dbviewer/TableView.kt) | TableView、Grid、Structure、Console。建议把 Console 独立出来 |
| [EditRecord.kt](../workbench-ui/src/commonMain/kotlin/zhiqiu/dbviewer/EditRecord.kt) | 记录表单、字段草稿、确认删除、差异预览和提交反馈 |
| [Main.kt](../desktop-app/src/main/kotlin/zhiqiu/dbviewer/Main.kt) | 独立窗口、主题与 LocalMySql 装配，初始窗口 1180 × 760 dp |

宿主接入从 FileHarbor 根目录的 `settings.gradle.kts` 看三个库模块的 projectDir 映射。桌面端 `desktopApp/src/main/kotlin/zhiqiu/app/fileharbor/main.kt` 创建 DatabaseWorkbench，经 App.kt 的 databasePage 参数传给 AppNavHost.kt 的 DbManagerRoute。没有注入时保留原入口。新增数据库功能放在 dbviewer 内。

独立工程有自己的 Wrapper、版本目录、settings 和构建输出。宿主和独立版复用 okui 源码，输出目录已隔离。独立版需要指定 okui 路径，拆仓后的依赖准备见 [README](../README.md)。

## 下一批的具体拆法

1. **先保住状态。** 现在 Workspace 用 db、table、sql、sqlText、browse 等单份状态控制页面，编辑器打开时替换主区。抽出窗口级工作区状态，保存活动标签、已开文档和最近访问。表标签按连接、库、对象类型、名称定位，SQL 标签另设独立 ID。每页保存筛选、选区、滚动、输入和未保存状态。
2. **再做桌面布局。** 左侧树按需加载，点击分类打开中央目录，展开箭头不切走当前页。中央文档标签可固定、关闭、切换。检查器和结果区可收起。Ctrl+K 跳转，Ctrl+Shift+Q 新查询。切换目录不改变已开 SQL 的目标库。预留查询、报表、备份和模型的本地文档归属，不放无效按钮。
3. **完成 1A 的 SQL 体验。** Ctrl+Enter 优先运行选区，否则执行光标所在语句。识别字符串、引号、注释和语句边界，不能用分号直接切割。先保持单条只读范围，增加执行高亮、耗时、结果和消息、错误定位、停止、复制和保存。区分停止请求和服务端已停止。验证迟到结果不会覆盖其他标签。
4. **1B 再开放自由写入。** 当前 LocalMySql 每次调用都开短连接。手动事务需要每个 SQL 标签独立持有连接、串行执行、显式提交或回滚、关闭检查和资源释放。不能仅删除 SELECT 限制。脚本需处理 DDL 隐式提交、部分成功和首错停止。Ctrl+S 在 SQL 页保存文本，不提交事务。
5. **后续阶段。** 原地编辑与批量草稿 → 导入导出 → 表设计、视图、函数、过程、触发器、事件、关系图 → 用户权限、监控、备份恢复 → 报表模板、快照和自动运行。详细验收以新版设计第 09 节为准。

## 启动与验证

Windows PowerShell，从 FileHarbor 根目录执行。也可直接选择 VS Code 任务 `dbviewer: Run`。本机之前使用 JDK 17 启动 Wrapper，Gradle 守护进程使用 JDK 21。离线依赖缺失时去掉 `--offline`。

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
Set-Location dbviewer
.\gradlew.bat "-PokuiDir=../okui" --offline :desktop-app:classes :workbench-core:jvmTest :workbench-ui:jvmTest
.\gradlew.bat "-PokuiDir=../okui" --offline :desktop-app:run
```

宿主验证在 FileHarbor 根目录另开终端执行 `.\gradlew.bat :desktopApp:compileKotlin`，启动用 `.\gradlew.bat :desktopApp:run`。独立应用启动任务会持续占用终端。

真实集成测试在 dbviewer 目录执行 `.\gradlew.bat "-PokuiDir=../okui" :mysql-jdbc:test`。测试读取进程环境变量 `DBVIEWER_TEST_PASSWORD`，使用本机 3306 的 root 账号创建随机命名的测试库，在 finally 中删除本次创建的库。**未设置变量时测试直接返回，构建成功不能证明跑过真实 MySQL。** 仅使用隔离测试库，禁止拿业务表验证写入。

### 最近一次验证记录

- FileHarbor 桌面编译和 dbviewer 独立构建通过，独立窗口已实际启动。早期验证过复制到仓库外、仅指定 okui 后独立构建。最新功能完成后未重复整套拆仓演练。
- 本机 MySQL 8.0.46 真实 JDBC 集成测试通过，覆盖新增、重复键、修改、NULL 与空串、并发冲突、筛选排序、SELECT 和删除。测试结束后核对过临时库已清理。
- 当前测试为核心校验 1 项、Compose UI 2 项、真实 JDBC 1 项。UI 用测试替身覆盖新增、修改、删除、放弃与确认，检查 320、599、600、839、840、1000 dp 和 150% 字号。截图生成在 `dbviewer/workbench-ui/build/screenshots/`。未完成真实库端到端 UI 全流程、200% 字号和百万行性能验证。
- 1A 验收重点：同时打开两个库的同名表与两张查询页，切换后各自状态保持，选区执行不跑相邻语句，保存文档不触发写入，窄屏仍可运行、查看错误和返回原表。
