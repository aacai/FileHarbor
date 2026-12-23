# dbviewer

继续开发请先读 [当前进度与 AI 交接说明](docs/HANDOFF.md)。

Kotlin / Compose Desktop 的 MySQL 工作台。独立窗口和 FileHarbor 桌面侧边栏共用 `DatabaseWorkbench`。Android 暂时保留原入口。

参阅 [工作台设计、完整功能地图与 ASCII 线框图](docs/workbench-design.md)，了解后续 SQL 执行、对象管理、报表设计和任务中心的规划。

## 启动

可以从 FileHarbor 桌面侧边栏打开「DB 管理」，或在 VS Code 选择「任务 → 运行任务 → dbviewer: Run」。命令行启动时在 dbviewer 目录执行以下命令。Wrapper 需要可用的 Java 启动环境，Gradle 守护进程使用 JDK 21。okui 当前包含 Android 目标，需沿用其 Android SDK 配置。

```powershell
.\gradlew.bat "-PokuiDir=../okui" :desktop-app:run
.\gradlew.bat "-PokuiDir=../okui" :workbench-core:jvmTest :workbench-ui:jvmTest
```

如果单独检出 dbviewer，可通过 `-PokuiDir` 提供 okui 的绝对路径，或把以下依赖放在默认目录。检出后运行上面的命令时去掉 `-PokuiDir` 参数。

```powershell
git clone https://github.com/aacai/okui.git vendor/okui
git -C vendor/okui checkout f1258ca1ccdde2ac1d7e8ff82e42bdd0dafa8c9c
```

## 当前可用

- 仅连接本机 MySQL，默认 127.0.0.1、3306、root，可改端口和用户名。手动输入密码，断开时释放会话，不持久化密码。库表和记录全部来自 MySQL。
- 在宽窗口选库后，从对象目录搜索表名或注释。点表打开数据，点列名排序，点放大镜执行全表文本搜索。每页 50 行。结构页展示列类型、定位键、默认值和注释。无唯一定位键的表无法保证翻页顺序。
- 点记录打开编辑器。修改后点「查看更改」，核对库表、定位键和原值再提交。新增时未填字段使用数据库默认值，可显式区分 NULL 和空串。删除单独确认。每次提交一行，写入前加锁核对原值。提交结果未知时先刷新核对。
- 允许编辑具有可用主键或非空唯一索引的 InnoDB 业务表。视图、系统库、无可靠定位键的表和含截断值的记录只读。字段预览上限为 65536 个字符，二进制以十六进制只读显示。已有记录的定位键、自增和生成列锁定。
- SQL 页在所选库运行单条 SELECT，预览前 50 行。每次操作使用独立短连接。暂未提供批量提交、结构修改、任意 SQL 写入或关闭窗口时的草稿恢复。

## 验证

普通 UI 测试使用测试源集内的固定数据，覆盖 320 至 1000 dp 和 150% 字号。截图在 `workbench-ui/build/screenshots`。真实 MySQL 集成测试单独运行，需提供当前进程的 `DBVIEWER_TEST_PASSWORD` 环境变量，连接本机 3306 的 root 账号。在 `dbviewer` 目录执行 `.\gradlew.bat "-PokuiDir=../okui" :mysql-jdbc:test`。测试仅在随机命名的新建库内执行写入，结束时删除该测试库。未配置密码时不访问 MySQL。

## 集成边界

- workbench-core 定义 Catalog、Schema、Page、Change 等模型及写入校验。mysql-jdbc 实现元数据、分页、查询和事务写入。
- workbench-ui 只接收 Catalog 工厂和宿主返回回调。desktop-app 负责独立窗口和主题。
- FileHarbor 的 settings 将三个库模块映射到本目录，桌面端注入页面。独立工程有自己的 Wrapper、版本目录和构建输出。更换宿主时只需重新组装入口。
