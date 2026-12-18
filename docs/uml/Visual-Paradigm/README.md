# 校园资源预约系统 UML 类图

用 Visual Paradigm 16.2 打开 [校园资源预约系统.vpp](校园资源预约系统.vpp)，在图表导航器中按编号选择类图。三个版本各有独立的模型，修改某一版的同名类不会改变另外两版。PNG 可直接插入报告，SVG 适合放大阅读。

| 课程任务 | GitHub 源码 | 图稿 | 建模范围 |
| --- | --- | --- | --- |
| 10 · 三层架构 | [v3.1 · e5c72a6](https://github.com/NobelKing0126/software-construction/tree/v3.1/src) | [PNG](01-V3.1-三层架构.png) · [SVG](01-V3.1-三层架构.svg) | 控制台、业务服务、DAO 接口与文件实现、实体、异常及工具 |
| 13 · MVC | [v4.0 · 4eaa7fa](https://github.com/NobelKing0126/software-construction/tree/v4.0/src) | [PNG](02-V4.0-MVC架构.png) · [SVG](02-V4.0-MVC架构.svg) | 视图、控制器、服务接口与实现、两级工厂、单例 DAO 及领域类型 |
| 19 · 双持久化 | [v5.2 · 00ca11d](https://github.com/NobelKing0126/software-construction/tree/v5.2/src) | [PNG](03-V5.2-双持久化.png) · [SVG](03-V5.2-双持久化.svg) | 配置选择、DAO 工厂、用户、资源、预约和日志的四组文件与 JDBC 实现 |

## 从登录流程看架构变化

V3.1 的 `SystemMain` 负责组装对象、读取输入和显示结果。登录时，它调用 `UserService.login`，服务通过 `UserDao.findByUsername` 查找用户，实际读取文件的是 `FileUserDao` 和 `FileUtil`。

V4.0 将输入和展示移到 `view` 包。登录请求从 `MainView` 进入 `UserController`，再交给 `UserService`。控制器通过 `ServiceFactory` 获取服务，服务实现通过 `DaoFactory` 获取 DAO。文件 DAO 用私有构造方法、静态 `INSTANCE` 和 `getInstance()` 维护单例。图中的分层箭头表示业务调用，启动时 `SystemMain.initializeData()` 还会调用 DAO 工厂检查存储。

V5.2 的 `DaoFactory` 读取 `ConfigUtil.getStorageType()`。配置值为 `db` 时选用 JDBC 实现，缺失、无法读取或取值无效时默认使用文件。以日志查询为例，`OperationLogServiceImpl` 持有 `OperationLogDao`，工厂返回 `FileOperationLogDao` 或 `DBOperationLogDao`。八个实现类均位于该标签的 `dao.impl` 包。

## 读图约定

类框按名称、属性、操作排列，仅列核心成员。方法显示参数类型，省略参数名。可见性符号 `+`、`-`、`#`、`~` 分别表示公开、私有、受保护、包内可见。下划线表示静态成员。

实线箭头表示可导航关联，虚线箭头表示依赖。实线空心三角指向父类或父接口，虚线空心三角指向实现的接口。连接包边界的虚线汇总多个类的共同依赖。同名包框是同一个包在图上的多个视图。
