# Java 8 回归测试

在项目根目录执行：

```powershell
rtk proxy python -u tests/run_regression.py
```

默认使用本机实际安装的 Temurin JDK 8 `1.8.0_504`。其他机器可通过 `--java-home <JDK8目录>` 指定；脚本会读取 `java -version`，拒绝用较新 JDK 的编译结果冒充 JDK 8 验证。无需 Maven、JUnit 或第三方 Python 包。

脚本把指定源码和 `RegressionDriver.java` 编译到本次独立的 `out/regression/<label>-<随机后缀>/classes`。每个场景使用该目录下的独立工作目录和新 JVM；不会读取或覆盖项目根目录的真实 `user.txt`、`resource.txt`、`reserve.txt`。每个通过的 Service/DAO 场景还会启动第二个 JVM，将重载实体的字段与退出前快照逐字段比较，验证持久化与重启一致性。

覆盖范围：

- 登录、注册、密码校验、角色权限、空参数业务校验。
- 资源增改删、按 ID 和名称查询、可预约筛选、ID 排序。
- 预约提交、审核、驳回、取消、按字段查询、重叠冲突、相邻时段、多条 PASS 取消、审核信息保留。
- 八字段历史记录、十字段审核记录、分隔符/反斜杠/换行/中文转义、DAO 浅拷贝和单例。
- 注册、资源增改删、预约提交及状态更新保存失败后的内存回滚、双文件补偿、恢复写入后的重试、原始 I/O 异常 cause。
- 第二条记录序列化失败时保留旧文件、替换非空目录失败时保留目标并清理临时文件、Windows DOS 只读属性下删除失败保留缓存次序且解除属性后可重试。
- CLI 严格日期与时间校验、多处 EOF、正常登录退出、文本 trim、密码/备注/驳回原因保留空格、越权菜单读参前拒绝、损坏数据启动提示。

故障注入在 DAO 完成初始化后，把场景目录中的目标 txt 移为 `.backup`，再用同名目录阻止写入；操作后移除测试目录并恢复备份。保存保护场景还会临时把第二个实体的描述设为 null，或设置目标文件的 Windows `dos:readonly` 属性，均在重试和重启校验前恢复。这验证可重复的序列化/打开/替换失败与业务回滚，不模拟磁盘满、进程中断或跨文件原子事务。DOS 只读场景需要 Windows 文件系统支持。

查看输出目录中的 `environment.json`、`compile.log`、`results.json`，以及各场景的 `transcript.log` 和 `restart.log`。失败时退出码为 1，环境或编译失败时为 2。

比较冻结的旧版源码：

```powershell
rtk proxy python -u tests/run_regression.py --source-root out/refactor-20261119/baseline-src --label baseline
rtk proxy python -u tests/run_regression.py --source-root out/refactor-20261119/baseline-src --label baseline-red --known-only
```

基线预期会在已修复的保存失败残留、空参数、统一数据异常、非法日期、EOF 场景失败；断言始终使用预期正确行为，不按版本放宽。驱动只对本次有意变更的枚举参数做反射适配，业务数据校验不依赖实体 `toString()` 或 UI 展示格式。
