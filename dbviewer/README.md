# dbviewer

当前分区、顺序和验收条件见 [产品目标与分区验收](docs/product-roadmap.md)。当前实现和验证见 [开发交接](docs/HANDOFF.md)。新版界面与设计记录见 [工作台重构研讨稿](docs/workbench-review.md) 和 [离线交互原型](docs/review/workbench.html)。

Kotlin / Compose Desktop 的 PostgreSQL / MySQL 工作台。独立窗口和 FileHarbor 桌面侧边栏共用 `DatabaseWorkbench`。Android 暂时保留原入口。

参阅 [工作台设计、完整功能地图与 ASCII 线框图](docs/workbench-design.md)，了解后续事务、对象管理、报表设计和任务中心的规划。

## 启动

可以从 FileHarbor 桌面侧边栏打开「DB 管理」，或在 VS Code 选择「任务 → 运行任务 → dbviewer: Run」。命令行启动时在 dbviewer 目录执行以下命令。Wrapper 需要可用的 Java 启动环境，Gradle 守护进程使用 JDK 21。okui 当前包含 Android 目标，需沿用其 Android SDK 配置。

```powershell
.\gradlew.bat "-PokuiDir=../okui" :desktop-app:run
.\gradlew.bat "-PokuiDir=../okui" :workbench-core:jvmTest :workbench-ui:jvmTest
```

macOS 可运行 `sh gradlew -PokuiDir=../okui :desktop-app:createDistributable` 生成应用包，位于 `build/desktop-app/compose/binaries/main/app/`。要在继续开发时保留当前窗口，可将应用包复制到构建目录以外再打开。开发任务 `:desktop-app:run` 会为每次启动复制依赖，窗口运行期间可以继续编译和测试。之前已启动的窗口需重新打开才能使用新版本。

如果单独检出 dbviewer，可通过 `-PokuiDir` 提供 okui 的绝对路径，或把以下依赖放在默认目录。检出后运行上面的命令时去掉 `-PokuiDir` 参数。

```powershell
git clone https://github.com/aacai/okui.git vendor/okui
git -C vendor/okui checkout f1258ca1ccdde2ac1d7e8ff82e42bdd0dafa8c9c
```

## 当前可用

- 连接本机 127.0.0.1。默认 PostgreSQL，端口 5432、用户 postgres。可切换至 MySQL，默认 3306、root。选择「保存到本地 App」后，连接成功才写入密码。两个桌面入口共用应用数据目录。下次可留空密码连接，也可输入新密码更新或点「忘记密码」删除。macOS 文件位于 `~/Library/Application Support/dbviewer/credentials/`，按当前用户设置目录权限 700、文件权限 600。内容是明文密码，拥有该账户文件访问权的程序可以读取。旧系统钥匙串条目不会自动迁移或删除。
- 点库名打开目录，点箭头展开表和视图。Ctrl+K 按库、schema 和对象名快速查找。单击对象复用预览标签，再点一次标签或开始编辑即可保留。右键可固定标签。目录、表和 SQL 可同时打开，Ctrl+Tab 切回最近文档，Ctrl+B 切换目录，Ctrl+W 关闭当前标签。macOS 同时支持 Command 修饰键。
- 点列名排序，点放大镜执行服务端文本搜索。每页 50 行。结构页展示类型、定位键、默认值和注释。无唯一定位键的表无法保证翻页顺序。
- PostgreSQL 在库目录点「新建表」，可填写 schema、表名并定义多列。打开普通表后点「结构」，可以查找列、增删改列、编辑表与列注释、重命名表和删表。先预览 SQL，删除时输入完整表名或列名确认。操作范围见[表结构与凭据设计](docs/schema-and-credentials.md)。
- 单击选中单元格，双击或 F2 编辑，Enter 写入草稿，Esc 取消本次输入。也可打开记录检查器。修改后点「查看更改」，核对库表、定位键和原值再提交。新增时未填字段使用数据库默认值，可显式区分 NULL 和空串。删除单独确认。每次提交一行，写入前加锁核对原值。提交结果未知时先刷新核对。
- 允许编辑有可用主键的 PostgreSQL 普通业务表，以及具有可用主键或非空唯一索引的 MySQL InnoDB 业务表。视图、系统库、无可靠定位键的表和含截断值的记录只读。字段预览上限为 65536 个字符，二进制以十六进制只读显示。已有记录的定位键、自增和生成列锁定。
- Ctrl+Shift+Q 在当前库新建 SQL，Ctrl+Enter 运行选区或光标所在的单条只读 SELECT，预览前 50 行。Ctrl+F 查找，宽屏拖动分隔线调整结果区。可停止、复制含表头的预览、定位错误。Ctrl+O 或工作台菜单可打开当前库的本地 UTF-8 .sql 文件（最多 8 MiB），Ctrl+S 仅保存脚本文本。每次操作使用独立短连接。暂未提供批量提交、MySQL 结构修改、任意 SQL 写入或关闭窗口时的草稿恢复。

## 验证

普通 UI 测试使用测试源集内的固定数据，覆盖窄屏和宽屏，以及 150% 和 200% 字号。截图在 `workbench-ui/build/screenshots`。真实 PostgreSQL 测试使用进程环境变量 `DBVIEWER_PG_TEST_PASSWORD`，可选 `DBVIEWER_PG_TEST_USER` 和 `DBVIEWER_PG_TEST_PORT`。运行 `:postgres-jdbc:test :workbench-ui:jvmTest`。账号需能在本机创建随机测试库并删除该库。

真实 MySQL 集成测试单独运行，需提供当前进程的 `DBVIEWER_TEST_PASSWORD` 环境变量，连接本机 3306 的 root 账号。在 `dbviewer` 目录执行 `.\gradlew.bat "-PokuiDir=../okui" :mysql-jdbc:test`。测试仅在随机命名的新建库内执行写入，结束时删除该测试库。未配置密码时不访问 MySQL。

## 集成边界

- workbench-core 定义 Catalog、Schema、Page、Change 等模型及写入校验。postgres-jdbc 和 mysql-jdbc 分别实现元数据、分页、查询和事务写入。
- workbench-ui 接收 Catalog 工厂、可选系统凭据服务和宿主返回回调。desktop-app 负责独立窗口和主题。
- FileHarbor 的 settings 将四个库模块映射到本目录，桌面端注入页面。独立工程有自己的 Wrapper、版本目录和构建输出。更换宿主时只需重新组装入口。
