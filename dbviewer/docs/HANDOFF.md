# dbviewer 开发交接 · 2026-12-23

**接手位置：1A 主流程及[凭据保存和 PostgreSQL 结构管理](schema-and-credentials.md)已实现，两个桌面入口默认连接本机 PostgreSQL，保留 MySQL。** [工作台重构研讨稿](workbench-review.md)的主要交互已在两个入口共用的 Compose 界面落地。当前 SQL 仍限单条只读 SELECT。

后续按 [产品目标与分区验收](product-roadmap.md)推进。先确认启动，再评审数据网格。

## 用户已经确定的方向

- 项目叫 **dbviewer**，以后会单独拆仓。独立版和嵌入版共用同一套界面与逻辑。FileHarbor 只负责装配、导航和宿主能力，工作台不能反向依赖宿主。
- 用户已安装本机 PostgreSQL 19，优先支持 PostgreSQL。用户明确希望能直接管理和编辑真实数据。运行界面只显示服务器数据，测试替身只放在测试源集。密码不写入代码、配置、文档或日志。
- 参考 Navicat 的功能覆盖，布局自行设计。用户认为现版偏旧、像 SaaS 后台。新版减少大色块、宣传区、重复标题和占满整行的搜索框。重点留给对象树、标签、网格和 SQL。常用命令配现有图标，危险操作保留文字。
- 遵守仓库根目录 AGENTS.md。用 okui / OinkTheme / OinkMetrics 和已有 Outlined 图标。不要引入 Material 3 或依赖宿主 ui/m3 代理。窗口与组件按可用宽度布局。

## 表格体验更新

- 标签按名称调整宽度，数据与结构通过表格工具栏里的浅底选项切换。宽屏显示「＋ SQL」。
- 表上方可按列筛选。支持文本等于、包含和 NULL。筛选失败会恢复上次的结果与条件，保留输入供重试。Ctrl/⌘ F 查找当前页。
- 表下方显示未提交的行和字段数，可核对更改或放弃。提交继续使用现有单行事务。
- 拖动列右边缘、对象树边缘和宽屏检查器边缘可调宽。宽度在会话内保留。
- 网格横向滚动时固定行号，宽屏在首列是主键时也固定该列。Shift 配合方向键或点击可选择一块单元格，Ctrl/⌘ C 复制为制表符文本。

## 已经能用的功能

| 区域 | 当前实现 | 还没有 |
| --- | --- | --- |
| 启动与连接 | 独立桌面窗口、FileHarbor 桌面侧边栏「DB 管理」。固定 127.0.0.1，默认 PostgreSQL 5432 / postgres，可切换 MySQL 3306 / root，可改端口和用户名，两个桌面入口共享本地 App 凭据目录，支持更新与忘记密码 | 远程主机、连接档案、SSH、自动重连。Android 仍走原入口 |
| 对象浏览 | 按需展开库、表和视图，目录可搜索名称和注释。支持单个可替换的预览标签、编辑自动保留、固定、同名消歧、标签清单、最近访问、Ctrl+K 分词查找，PostgreSQL 显示 schema | 收藏、函数和事件管理、持久化工作区 |
| 表格 | 每页 50 行，点表头排序，输入关键词后点击放大镜执行服务端搜索。窄屏按记录摘要展示。结构页展示字段、类型、默认值、注释和定位键 | 多列筛选、自定义冻结列 |
| 表与列 | PostgreSQL 普通表可新建、查找、重命名、删除，多列建表、列检索、增删列、改列名、类型、非空及默认值。类型选择、表与列注释、直接依赖提示、SQL 预览、删除校验、锁内复核、事务回滚 | MySQL 结构管理、索引、外键、自定义转换表达式 |
| 写入 | 单击选中、双击或 F2 原地编辑、记录检查器，支持新增、修改、删除、NULL、空串、默认值、差异预览和单行提交。按键加锁复核原值，冲突时回滚并对照变化字段 | 跨页草稿、多行批量提交、外键跳转 |
| SQL | 独立查询页，行号、基础高亮、查找、可拖动的上下分隔线、当前语句或选区执行、范围高亮、耗时、消息、错误定位、停止、预览复制、打开与保存 .sql | 脚本队列、自由 DML 和 DDL、手动事务、历史、补全和执行计划 |

**写入边界。** PostgreSQL 普通业务表要求可用主键，分区父表、继承父表和外部表只读。MySQL 要求 InnoDB 和可用主键或非空唯一键。系统库、视图、无可靠定位键和超长截断记录只读。已有记录的定位键、自增、生成列及二进制字段锁定。表格写入通过参数化 JDBC 单行事务完成。SQL 页只读不影响表格编辑。提交结果未知时先重读核对，不自动重试。

## 代码入口

以下路径以 dbviewer 为根，Kotlin 包为 `zhiqiu.dbviewer`。

| 文件 | 从这里接手 |
| --- | --- |
| [Catalog.kt](../workbench-core/src/commonMain/kotlin/zhiqiu/dbviewer/Catalog.kt) | Catalog 接口、Table、TableInfo、Browse、Field、Schema、Page、Change 与写入校验 |
| [Sql.kt](../workbench-core/src/commonMain/kotlin/zhiqiu/dbviewer/Sql.kt) | 方言、词法扫描与执行范围，QueryTask 停止接口 |
| [Structure.kt](../workbench-core/src/commonMain/kotlin/zhiqiu/dbviewer/Structure.kt) / [PostgresStructure.kt](../postgres-jdbc/src/main/kotlin/zhiqiu/dbviewer/PostgresStructure.kt) | 变更请求、校验、预览和 DDL 生成。执行时复用同一生成器 |
| [StructureDialog.kt](../workbench-ui/src/commonMain/kotlin/zhiqiu/dbviewer/StructureDialog.kt) | 建表、修改与删除预览，Documents.structureApplied 负责标签和缓存 |
| [LocalCredentials.kt](../workbench-ui/src/jvmMain/kotlin/zhiqiu/dbviewer/LocalCredentials.kt) | 本地 App 凭据文件，两个桌面入口显式注入，两个桌面入口显式注入 |
| [LocalPostgres.kt](../postgres-jdbc/src/main/kotlin/zhiqiu/dbviewer/LocalPostgres.kt) | PostgreSQL 短连接、按 schema 读写、错误字符位置与取消 |
| [LocalMySql.kt](../mysql-jdbc/src/main/kotlin/zhiqiu/dbviewer/LocalMySql.kt) | MySQL Connector/J，元数据、定位键、分页、冲突检查、事务写入、SELECT 预览 |
| [DatabaseWorkbench.kt](../workbench-ui/src/commonMain/kotlin/zhiqiu/dbviewer/DatabaseWorkbench.kt) | 公开入口、数据库类型与登录表单、Session 和共用尺寸 |
| [Documents.kt](../workbench-ui/src/commonMain/kotlin/zhiqiu/dbviewer/Documents.kt) / [Workspace.kt](../workbench-ui/src/commonMain/kotlin/zhiqiu/dbviewer/Workspace.kt) | 单连接的文档与最近访问、元数据缓存、树和快捷键 |
| [DocumentStrip.kt](../workbench-ui/src/commonMain/kotlin/zhiqiu/dbviewer/DocumentStrip.kt) / [ObjectTree.kt](../workbench-ui/src/commonMain/kotlin/zhiqiu/dbviewer/ObjectTree.kt) | 标签、对象树、快速打开、标签清单 |
| [SqlEditor.kt](../workbench-ui/src/commonMain/kotlin/zhiqiu/dbviewer/SqlEditor.kt) | 编辑区、视觉高亮、行号、查找与选区滚动 |
| [Console.kt](../workbench-ui/src/commonMain/kotlin/zhiqiu/dbviewer/Console.kt) / [ScriptFiles.kt](../workbench-ui/src/jvmMain/kotlin/zhiqiu/dbviewer/ScriptFiles.kt) | SQL 标签、选区、执行任务、输出面板与桌面文件对话框 |
| [Overview.kt](../workbench-ui/src/commonMain/kotlin/zhiqiu/dbviewer/Overview.kt) | 库目录与对象搜索 |
| [TableView.kt](../workbench-ui/src/commonMain/kotlin/zhiqiu/dbviewer/TableView.kt) | 数据与结构切换、记录选择、[Grid.kt](../workbench-ui/src/commonMain/kotlin/zhiqiu/dbviewer/Grid.kt) 单元格导航与原地编辑 |
| [EditRecord.kt](../workbench-ui/src/commonMain/kotlin/zhiqiu/dbviewer/EditRecord.kt) | 记录表单、字段草稿、确认删除、差异预览和提交反馈 |
| [Main.kt](../desktop-app/src/main/kotlin/zhiqiu/dbviewer/Main.kt) | 独立窗口、主题与两种数据库装配，初始窗口 1180 × 760 dp |

宿主接入从 FileHarbor 根目录的 `settings.gradle.kts` 看四个库模块的 projectDir 映射。桌面端 `desktopApp/src/main/kotlin/zhiqiu/app/fileharbor/main.kt` 创建 DatabaseWorkbench，经 App.kt 的 databasePage 参数传给 AppNavHost.kt 的 DbManagerRoute。没有注入时保留原入口。新增数据库功能放在 dbviewer 内。

独立工程有自己的 Wrapper、版本目录、settings 和构建输出。宿主和独立版复用 okui 源码，输出目录已隔离。独立版需要指定 okui 路径，拆仓后的依赖准备见 [README](../README.md)。

## 后续工程约束与待办

本轮已完成工作台、表格、结构和查询的主要交互。后续优先补齐[研讨稿](workbench-review.md#还欠哪些功能)中的验收缺口，跨阶段功能详见[长期功能清单](workbench-design.md)。

1. **补齐 1A 的边界。** 关闭标签、断开、工作台返回和桌面窗口关闭已接入草稿与任务检查。FileHarbor 其他导航路径仍需统一拦截。标签固定限当前会话。文件按当前标签的库打开，不自动执行。检查器可收起，宽度暂不可拖动。
2. **回归重点。** 切页保留 SQL 选区、表筛选与草稿。运行按快照执行，每个查询只能有一个活动任务。JDBC 取消区分未发送、驱动中断、服务器中断和未知结果。错误消息只显示分类、位置或代码，不输出原始 SQL 和驱动异常。两种方言均需保留只读连接、只读校验和单条限制。
3. **1B 再开放自由写入。** 当前两个适配器每次调用都开短连接。手动事务需要每个 SQL 标签独立持有连接、串行执行、显式提交或回滚、关闭检查和资源释放。不能仅删除 SELECT 限制。脚本需处理 DDL 隐式提交、部分成功和首错停止。Ctrl+S 在 SQL 页保存文本，不提交事务。
4. **后续阶段。** 多行批量草稿 → 导入导出 → 索引与外键设计、视图、函数、过程、触发器、事件、关系图 → 用户权限、监控、备份恢复 → 报表模板、快照和自动运行。跨阶段验收参考长期功能清单第 09 节。

## 启动与验证

Windows PowerShell，从 FileHarbor 根目录执行。也可直接选择 VS Code 任务 `dbviewer: Run`。本机之前使用 JDK 17 启动 Wrapper，Gradle 守护进程使用 JDK 21。离线依赖缺失时去掉 `--offline`。

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
Set-Location dbviewer
.\gradlew.bat "-PokuiDir=../okui" --offline :desktop-app:classes :workbench-core:jvmTest :workbench-ui:jvmTest
.\gradlew.bat "-PokuiDir=../okui" --offline :desktop-app:run
```

宿主验证在 FileHarbor 根目录另开终端执行 `.\gradlew.bat :desktopApp:compileKotlin`，启动用 `.\gradlew.bat :desktopApp:run`。独立应用启动任务会持续占用终端。

macOS 在 dbviewer 目录使用 `sh gradlew -PokuiDir=../okui :desktop-app:run`。测试环境通过进程变量传递密码，不要在仓库、命令行参数或日志中写入密码。

- PostgreSQL 使用 `DBVIEWER_PG_TEST_PASSWORD`，可覆盖 `DBVIEWER_PG_TEST_PORT`、`DBVIEWER_PG_TEST_USER`。执行 `sh gradlew -PokuiDir=../okui :postgres-jdbc:test :workbench-core:jvmTest :workbench-ui:jvmTest :desktop-app:classes`。JDBC 测试随机建库并在 finally 删除和复查，嵌入式 UI 测试只读查询 postgres 库。
- MySQL 使用 `DBVIEWER_TEST_PASSWORD`，可覆盖 `DBVIEWER_TEST_PORT`，执行 `:mysql-jdbc:test`。两种测试缺少相应变量都会直接返回，构建成功本身不能证明做过真实联调。

### 最近一次验证记录

- macOS / JDK 21，独立版编译并启动，FileHarbor 桌面编译通过。宿主进程启动过，但未在真实窗口点进侧栏。嵌入式 Compose 测试覆盖 PostgreSQL 登录、选区执行、结果和返回前的草稿确认。
- PostgreSQL 19.0 真实 JDBC 测试通过。随机库内验证跨 schema 同名表、只读视图和无主键表、新增、重复键、NULL 与空串、布尔字段、并发冲突、筛选排序、错误位置、只读事务、预览上限、中断 pg_sleep 和删除。测试结束确认随机库已清理。
- 4 项核心、9 项普通工作台、1 项本地凭据、2 项真实 PostgreSQL UI 和 1 项真实 PostgreSQL JDBC 测试通过。包含预览复用、固定与最近访问、关窗回调、原地编辑、浅色 SQL 查找、两库同名表、两张查询页、切页选区保持、迟到结果、脚本保存、停止状态，以及 320、360、599、600、839、840 dp 和宽窗口、150% / 200% 字号。截图在 `workbench-ui/build/screenshots/`。尚未验收百万行、百列压力、原生文件选择器和全套系统关窗保护。
- 本批验证了本地凭据保存、更新、删除与文件权限。结构 UI 测试与 JDBC 测试分别创建并清理随机库，覆盖 DDL 预览返回、窄屏建表、改名跟随、增删改列、表列注释及并发保护、同名重建复核、直接依赖读取、依赖阻止删除和事务回滚。未验证 MySQL DDL 和其他系统的持久凭据，入口只展示已实现能力。
- 临时 MySQL 8.4 测试在取消慢查询时收到驱动错误码 0，未通过中断状态断言。已增加 Connector/J 专用取消异常映射，按用户切换 PostgreSQL 的计划关闭临时服务，修复后未重新跑真实 MySQL。
