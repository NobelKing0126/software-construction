# 任务14：函数式编程学习材料

本目录配合本次讲解使用，依据《实践/项目任务列表.docx》的任务8与任务14编写。
目标是独立理解、编写和验证 Lambda、函数式接口、Stream 分组统计，而不是把参考答案粘贴进正式系统。

## 材料与学习顺序

1. 先读聊天中的讲解：行为作为参数 → 函数式接口 → Lambda/方法引用 → Stream 类型变化 → 分组与聚合 → 四项统计。
2. 运行 `FunctionalProgrammingLesson.java`，把真实输出与自己手算的结果对照。
3. 按 `练习题.md` 完成第1～3题，先检查输入输出类型。
4. 完成第4～8题，独立生成统计结果。
5. 完成第9～10题，用错误分析和新数据检验理解。
6. 做完再查看 `参考要点.md`。Java 示例也包含参考实现，应在独立练习时暂时收起。

`FunctionalProgrammingLesson.java` 是自包含的教学程序，内部同名实体是简化教学模型，不依赖正式 `src/`；不执行登录、预约或文件持久化。教学模型采用构造器和只读字段，正式课程 DTO 仍按任务书实现 getter/setter/toString。

## 先记住这些类型

| 写法 | 含义或结果 |
| --- | --- |
| `Predicate<ReserveRecord>` | 输入一条预约，返回 boolean，调用 `test` |
| `Function<ReserveRecord, String>` | 输入一条预约，返回字符串，调用 `apply` |
| `Consumer<String>` | 输入字符串，执行动作，没有返回值，调用 `accept` |
| `Supplier<List<ReserveRecord>>` | 无输入，提供一个列表，调用 `get` |
| `filter(r -> ...)` | 根据 boolean 决定保留哪些元素 |
| `map(r -> ...)` | 把每个元素变成另一个值 |
| `groupingBy(ReserveRecord::getResourceId)` | 收集结果为 `Map<String, List<ReserveRecord>>` |
| `groupingBy(ReserveRecord::getStatus, counting())` | 收集结果为 `Map<ReserveStatus, Long>` |
| `entrySet().stream()` | 流的每个元素是一项键值对，不再是单条预约 |
| `count()` | 终止操作，直接得到 long |
| `Collectors.counting()` | 计数收集规则，可交给 `collect` 或作为下游收集器 |
| `findFirst()` | 结束 Stream，得到 Optional |
| `Optional.map(...).orElse(...)` | 有值时转换，无值时给出默认结果 |

特别注意：`Map` 是数据结构，`Stream.map` 和 `Optional.map` 是两种不同容器上的转换方法。

## 统计口径

- 总申请数包含四种状态；不能先过滤 PASS 再算总申请数。
- 通过数按当前 PASS 状态统计；通过后取消的记录现在计入 CANCEL。
- 通过率字段保存 0～1 的比例，展示百分比时才乘 100。
- 使用 `(double) passed / total`，转换应发生在除法之前。
- 按预约分组，所以没有任何预约的 R5 不产生资源统计行。
- 已删除资源 R4 的历史预约仍参与统计，名称回退为“资源已删除”。
- 热度指标为 PASS 数降序；本示例约定并列时资源 ID 升序。
- 本示例规定 N 必须为正数；`limit(0)` 本身是合法 API 调用，拒绝 0 属于本示例的业务约定。
- 全局汇总补齐四种状态。`groupingBy` 本身不会补出没有出现的键。
- 统计只读输入数据，每次调用重新计算，不保存或缓存报表。

## 在本项目 PowerShell 终端运行

以下命令从项目根目录执行。使用本机已有的 Temurin JDK 8；如果以后移动到其他电脑，需要把 JDK 路径改成该电脑实际安装位置。

```powershell
rtk proxy powershell -NoProfile -Command "New-Item -ItemType Directory -Force -Path 'out/task14-functional/classes' | Out-Null"
rtk proxy 'C:\Users\22614\AppData\Local\Programs\Temurin8\jdk8u504-b01\bin\javac.exe' -encoding UTF-8 -d out/task14-functional/classes docs/study/task14-functional/FunctionalProgrammingLesson.java
rtk proxy 'C:\Users\22614\AppData\Local\Programs\Temurin8\jdk8u504-b01\bin\java.exe' -Dfile.encoding=UTF-8 -cp out/task14-functional/classes FunctionalProgrammingLesson
```

编译后运行 `main`，会展示教学数据的统计输出并执行内置检查。第一次先预测输出，第二次改变一条输入再预测，不要只看“通过”提示。

本次实际验证环境为 Temurin JDK 8 `1.8.0_504`，编译和运行退出码均为 0，27 项教学自检通过。覆盖基础统计、通过率、空集合、缺失状态、已删除资源、非法 TopN、乱序输入排行、取消后的重算和原数据不变。真实日志位于 `out/task14-functional/environment.txt`、`compile.log`、`run.log`；它们按仓库现有规则不纳入版本提交。这是独立教学程序的验证，不表示正式项目已通过回归。

## 与任务书和正式项目的区别

任务书中的 `Collectors.summarizingCount()` 是笔误，Java 8 没有这个方法，应使用 `Collectors.counting()`；原文的 `filter(...).count()` 示例也可运行。

这份独立示例讲集合统计；正式接入时仍需由 View 接收输入和展示，由 Controller 转发，由 Service 检查管理员权限、统计并返回 `Result<T>`。资源统计和排行的结果是资源 DTO 列表，用户统计是用户 DTO 列表，全局汇总是状态到数量的 Map，不能把四种结果都硬写成同一种 DTO。

本次只新增学习材料，没有修改或完成正式任务14代码，也没有替学生撰写实验报告。

## 官方资料

- [Java 8 Lambda 教程](https://docs.oracle.com/javase/tutorial/java/javaOO/lambdaexpressions.html)
- [函数式接口输入输出约定](https://docs.oracle.com/javase/8/docs/api/java/util/function/package-summary.html)
- [Stream API](https://docs.oracle.com/javase/8/docs/api/java/util/stream/Stream.html)
- [Collectors API](https://docs.oracle.com/javase/8/docs/api/java/util/stream/Collectors.html)
- [Optional API](https://docs.oracle.com/javase/8/docs/api/java/util/Optional.html)
- [Comparator API](https://docs.oracle.com/javase/8/docs/api/java/util/Comparator.html)
