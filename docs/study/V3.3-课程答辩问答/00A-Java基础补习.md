# Java 基础补习：先读懂代码，再解释设计

本章面向能打开项目、但对 Java 术语还不熟悉的同学。依据当前源码版本 `900b1fa`，核对时仓库 HEAD 为 `99f36d0`，共 36 个 Java 文件。先把本章概念学会，再读 [软件构造与系统分析设计基础](00B-软件构造与系统分析设计基础.md)，最后按 [阅读导航](00-阅读导航与核心知识.md) 做逐文件题目。

这里的 J01—J18 是课程小节，不是答辩题号。代码引用与教学片段用于阅读和手工推演，不是本轮程序运行记录；片段通常省略 import 和外围类。示例账号只是教学数据。遇到不认识的符号，先查本章，不需要同时背下 36 个文件。

<a id="j01"></a>
## J01. 从源码到运行：Java 程序究竟是什么

程序是一组让计算机按规则处理信息的指令。你的项目输入账号、密码、菜单选项和预约时间，经过判断，输出消息并保存用户、资源、预约数据。Java 源码是人能读的描述；计算机需要通过 Java 工具链执行它。

| 名词 | 入门解释 | 项目中的对应 |
| --- | --- | --- |
| 源文件 | 程序员写的文本，后缀 `.java` | `src/entity/User.java` |
| 编译 | 检查并把源码转换成字节码 | `javac` 生成 `.class` |
| JVM | 执行 Java 字节码的虚拟机 | `java` 启动应用 |
| JDK | 开发工具包，包含编译等工具 | 本课程项目使用 Temurin JDK 8 |
| JRE | Java 运行环境的概念 | 提供 JVM 和运行需要的基础类库；本项目使用 JDK 内运行工具 |
| 类路径 | 程序寻找已编译类的位置 | 启动参数 `-cp` 指向类文件目录 |
| 工作目录 | 程序解析相对文件路径时使用的目录 | 决定 `user.txt` 等实际读写位置 |

编译通过只说明语法和类型等检查通过，不说明预约规则正确。例如把“时间重叠”条件写反，只要类型正确也可能编译成功。运行时也可能因为文件不存在、权限不够或数据格式损坏而失败。

[SystemMain.java](../../../src/ui/console/SystemMain.java) 的入口是：

```java
public static void main(String[] args) {
    ConsoleApplication.start();
}
```

`main` 是启动入口；`String[] args` 可以接收命令行参数，但本项目目前没有使用这些参数。`main` 调用另一个方法后，控制会转入该方法；该方法正常结束后才回到调用处。菜单循环在后续对象中，不是因为写了 `main` 就自动出现菜单。

<a id="j02"></a>
## J02. 文件、包、类、import：先看清代码住在哪里

一个项目可以有多个文件，每个文件里的类型承担某种职责。`package` 为类型指定命名空间，`import` 让当前文件能用简短名称引用其他包的类型。

```java
package service.impl;

import service.UserService;

public class UserServiceImpl implements UserService {
    // 此处省略具体成员，仅用于认识声明。
}
```

这段声明中的完整类名是 `service.impl.UserServiceImpl`。`service.impl` 与 `service` 是不同包；子包不会自动继承父包的访问权限。`import service.UserService` 不会创建一个 Service 对象，也不是把另一个文件的源码复制进来。

本项目按包组织职责：`entity` 表示业务数据，`ui.console` 负责交互，`service` 定义业务能力，`service.impl` 完成业务算法，`dao` 定义数据操作，`dao.impl` 完成文件数据访问，`utils` 放共用工具，`exception` 表达不同业务失败。

这些名字本身没有魔法。把文件放进 `service` 不会自动完成权限检查，把类命名为 `Factory` 也不会自动实现工厂模式；仍然要阅读类中的代码。

<a id="j03"></a>
## J03. 变量、类型、值：每个名字都有可存放的信息种类

变量可以理解为带类型的存储位置。类型决定它可以存什么，以及能够使用哪些操作。

```java
int count = 3;
boolean approved = false;
String username = "alice";
User user = null;
```

`int` 保存整数，`boolean` 保存真假。`String`、`User`、`List` 是引用类型：变量中保存的是对象引用或 `null`。引用不是对象的全部字段，也不要把它当成程序可以直接操作的内存地址。

`null` 表示没有引用某个对象，不等于空字符串 `""`、字符串 `"null"`、数字 0 或空列表。对值为 `null` 的变量调用实例方法会产生空指针异常。例如查不到用户时，不能马上执行 `user.matchesPassword(...)`。

字段属于类或对象，局部变量声明在方法等局部范围中。例如 `User.username` 是字段，登录方法里的 `User user = ...` 是局部变量。未显式赋值的引用字段默认是 `null`，但局部变量必须在使用前完成明确赋值，不能把两类规则混用。

<a id="j04"></a>
## J04. 类、对象、构造器和 this：从用户信息开始理解

类定义某种对象有哪些状态和行为；对象是运行时实际创建出来的一个实例。`User` 定义用户名、密码、角色、注册时间，以及读取、设置和比较密码等行为。两个 User 对象可以有不同字段值。

教学片段：

```java
User user = new User("alice", "demo123", "student",
        LocalDateTime.of(2026, 1, 1, 9, 0));
```

`new` 创建对象，并调用对应构造器完成初始化。变量 `user` 随后引用这个对象。构造器与类同名，没有返回类型；它不是写成 `void User(...)` 的普通方法。

当前 [User.java](../../../src/entity/User.java) 的构造器中有：

```java
this.username = username;
```

左边的 `this.username` 是“当前对象的字段”，右边的 `username` 是传入的参数。`this` 用来指代当前对象，区分同名字段与参数；它不会创建新对象。

项目同时提供无参构造器和带参数构造器。前者允许先创建再设置字段，后者一次传入多个初始值。存在无参构造器不等于项目已经使用某个自动映射框架，也不表示创建出的对象立刻满足全部业务规则。

<a id="j05"></a>
## J05. 方法、参数、返回值：学会把一行声明读成一句话

Java 中通常称“方法”，日常说的“函数”在本项目里大多指方法。方法把一段有明确目的的操作命名，供其他代码调用。

以用户业务接口中的声明为例：

```java
Result<User> login(String username, String password);
```

可以读成：“调用 `login`，传入两个字符串，正常完成时返回一个携带 User 数据的业务结果。”声明里的参数名字是形参；调用 `login("alice", "demo123")` 时传入的字符串是实参。

| 方法部分 | 回答的问题 | 示例 |
| --- | --- | --- |
| 方法名 | 这一步做什么 | `login`、`cancelReserve` |
| 参数 | 需要调用者提供什么 | 用户、资源 ID、起止时间 |
| 返回类型 | 正常完成后交回什么 | `Result<User>`、`boolean` |
| 方法体 | 具体怎么完成 | 查找、校验、更新、保存 |
| 异常声明 | 可能向上交付哪些受检失败 | `throws IOException` |

`return` 结束当前方法，并在需要时把值交给调用者；`System.out.println` 是向输出设备写文字，二者不是一回事。Service 返回 Result 后，UI 再决定显示什么，所以业务代码无需依赖控制台才能完成计算。

`void` 表示方法没有正常返回的数据值。例如 `requireResourceAccess` 成功时正常结束，失败时抛异常。它没有返回值，并不意味着没有作用。

<a id="j06"></a>
## J06. if、循环、短路：看懂校验顺序为什么重要

`if` 根据真假选择执行分支。`for`、`while` 用于重复执行。`break` 离开当前循环或 switch，`return` 离开整个当前方法，二者作用范围不同。

当前 `User.matchesPassword` 是一个很好的入门例子：

```java
return candidate != null && candidate.equals(password);
```

`&&` 表示逻辑“并且”，采用短路求值：左边为 false 时，右边不再执行。因此传入 null 会直接得到 false，不会对 null 调用 `equals`。`||` 表示“或者”，左边为 true 时不再执行右边。`!` 表示逻辑取反。

对字符串，`equals` 比较内容；`==` 比较两个引用是否指向同一对象。两个分别创建的字符串可能内容相同而不是同一对象。当前枚举状态用 `==` 比较则合适，枚举常量表达固定的身份。

`isEmpty()` 只检查长度是否为 0，`"   "` 的长度不为 0。`trim()` 会去掉首尾特定空白字符，它不是对所有输入都必然合理：用户名输入通常可以去首尾空格，但当前密码比较保留空格和大小写，不能擅自对密码 trim。

校验顺序决定程序首先给出哪个错误。当前登录先校验用户名与密码是否为空，再查账号，再比较密码。不能认为把这些 if 随意交换后仍一定表现相同。

<a id="j07"></a>
## J07. 访问控制与封装：能看到不代表应该依赖

访问修饰符限定谁可以直接使用一个成员。

| 声明 | 先掌握的含义 | 本项目例子 |
| --- | --- | --- |
| `public` | 对允许引用该类型的外部代码开放 | Service 接口的业务方法 |
| `private` | 限制为所属类内部等 Java 规定的访问上下文 | 实体字段、Service 私有辅助方法 |
| 不写修饰符 | 同包内可访问 | `ConsoleSession` 和多数 UI 类 |
| `protected` | 同包与符合规则的子类访问 | 当前项目不需要靠它设计 Service |

封装把状态和相关操作组织在一起，并控制外部接触细节的方式。`User` 的密码字段是 private；最新登录流程让对象执行 `matchesPassword`，Service 不再自己取密码来比较，这使密码匹配行为有一个明确的位置。

但封装不是“写了 private 就完成了所有安全工作”。当前仍有 `getPassword()` 供文件保存使用，密码仍按现有文本格式持久化。`toString()` 已不输出密码，只改善了这条显示路径，不等于已实现密码哈希存储或完整认证系统。

getter/setter 分别是读取/设置状态的方法。若 setter 不校验，调用它并不会自动满足业务规则。当前预约状态转换主要由 Service 检查，直接调用实体 setter 可以绕开这些检查；这是阅读现有设计时必须知道的边界。

<a id="j08"></a>
## J08. static、final、单例：先拆开三个常被混淆的概念

实例字段通常属于某个对象；`static` 字段属于已加载的类。实例方法通过对象调用，静态方法可通过类名调用。`static` 方法没有一个隐含的当前实例，因此不能直接使用 `this`。

`final` 根据位置有不同含义：final 变量只能完成一次赋值；final 方法不能被子类重写；final 类不能被继承。引用变量为 final，只限制引用重新赋值，不会递归冻结所指对象。

当前 [UserServiceImpl.java](../../../src/service/impl/UserServiceImpl.java) 的关键成员如下：

```java
private static final UserServiceImpl INSTANCE = new UserServiceImpl();

private final UserDao users;

private UserServiceImpl() {
    this.users = DaoFactory.getUserDao();
}

public static UserServiceImpl getInstance() {
    return INSTANCE;
}
```

第一行建立类级共享实例；私有构造器阻止普通外部代码自行 new；获取方法总返回保存的引用。它们共同表达单例。`users` 没有 static，是这个服务实例持有的 DAO 引用；其 final 限制重新绑定 DAO，不限制 DAO 添加用户。

当前是类初始化时创建的饿汉式单例。类初始化的触发及同步由 JVM 规则决定，不能把它说成“JVM 一启动所有单例就立即创建”；也不能据此推导业务操作自动线程安全。[Java 8 类初始化规范](https://docs.oracle.com/javase/specs/jls/se8/html/jls-12.html#jls-12.4)。选择原因与代价详见基础篇 B 和 K06—K09。

`FileUtil` 虽然同样有私有构造器和静态方法，但没有保存一个供调用者使用的自身实例，所以它是静态工具类，不是这里所说的单例对象。

<a id="j09"></a>
## J09. 接口、实现、继承与多态：把类型和对象分开看

接口描述使用者能够调用的一组能力。实现类提供这些能力的具体代码。当前用户接口摘录：

```java
public interface UserService {
    Result<User> login(String username, String password);
    Result<User> register(String username, String password) throws IOException;
    void requireResourceAccess(User user);
}
```

这里的三个无方法体声明隐含 `public abstract`；不能直接 `new UserService()`。实现类写 `implements UserService` 并提供方法体。不要把“当前接口没有方法体”推广成“Java 8 的接口永远不能有方法实现”：Java 8 也允许 default 和 static 方法，本项目这几个业务接口没有用它们。[Java 8 接口定义说明](https://docs.oracle.com/javase/tutorial/java/IandI/interfaceDef.html)。

当前真实装配方式是：

```java
UserService userService = ServiceFactory.getUserService();
Result<User> result = userService.login(username, password);
```

左侧 `UserService` 是变量的声明类型，决定编译时允许调用哪些成员；工厂返回的实际对象是 `UserServiceImpl`。调用实例方法 login 时，执行实际对象对应的实现，这体现多态。接口并不会在实现对象之外再额外生成一个独立“接口对象”。

`extends` 用于类继承父类，如 `PasswordErrorException extends BusinessException`；`implements` 用于类实现接口。`@Override` 让编译器检查方法是否正确实现或重写已有方法；如果方法名写错，它能帮助尽早发现问题。

“重写”是实现/子类提供对应实例方法的实现；“重载”是同名方法具有不同参数列表，例如 `Result.success` 的几个版本。静态工厂方法的调用不是实例方法的运行时重写分派。

没有显式写 extends 的普通 Java 类也会沿继承链继承 `Object`。`Object` 提供 `toString()` 等方法，所以 User 自己提供 `toString()` 并标注 `@Override` 是重写已有方法。它控制对象的字符串表示，不会自动把对象保存到文件。

<a id="j10"></a>
## J10. 引用、传值、共享对象：为什么改一个地方另一个地方也变了

教学推演：

```java
User first = new User("alice", "demo123", "student", null);
User second = first;
second.setRole("admin");
```

这里只创建一个 User。第二行复制引用，所以两个变量都指向同一对象；第三行通过 second 改对象，之后通过 first 读取也会看到新角色。

```mermaid
flowchart LR
    A[first 引用] --> C[同一个 User 对象]
    B[second 引用] --> C
    C --> D[role 字段被改为 admin]
```

Java 的方法参数始终按值传递。传对象时复制的是引用值，所以方法能通过这份引用修改同一个对象；若方法只把形参改为指向另一个对象，不会把调用者的变量一并重新绑定。[Java 8 官方参数传递教程](https://docs.oracle.com/javase/tutorial/java/javaOO/arguments.html)。

这对项目很重要：DAO 查找通常返回集合中的实体对象。Service 调用 `resource.setName(...)` 会修改 DAO 持有的那个对象，随后 `save()` 保存集合。当前并没有每次自动创建一个完全独立的实体副本。

因此不能把 DAO 方法理解成天然无状态的数据库接口。若未来换成返回分离对象的实现，可能需要明确 update 操作或其他保存规则；“有相同接口”不自动保证内部对象共享语义一致。

<a id="j11"></a>
## J11. List、ArrayList、Set 与浅复制：一条记录和一组记录不同

`User` 表示一名用户，`List<User>` 表示一组按顺序组织的用户引用。`List` 是集合接口，`ArrayList` 是常用实现。可以声明 `List<User> users = new ArrayList<User>()`，让变量依赖列表能力。

`add` 加入元素，`remove` 移除元素，`size` 查看数量。遍历是逐个读取元素，例如 FileUserDao 查找用户名时循环检查，匹配就返回，走完仍未找到则返回 null。

`Set` 用于表达不重复的元素集合。本项目 `FileUtil.parseReserveRecord` 借助 `Set<String>` 检测重复预约 ID；这里保存的键是字符串，所以相等性按 String 的内容规则处理。

资源与预约 DAO 的 `findAll()` 返回 `new ArrayList<>(内部集合)`。这复制了列表容器与其中的引用，称为浅复制：

| 对返回列表所做操作 | 对内部 DAO 的影响 |
| --- | --- |
| `returned.clear()` | 不会清空 DAO 内部那个列表 |
| `returned.add(other)` | 不会把新记录加入 DAO 内部列表 |
| `returned.get(0).setName(...)` | 若该元素是共享的同一个资源对象，会影响它的状态 |

这不是深复制，也不是不可变对象设计。返回列表保护了集合结构的一部分，却仍共享可变实体。理解这个区别，才能说明 Service 为什么能直接改实体后调用 save。

<a id="j12"></a>
## J12. 泛型与 Result：让返回数据的类型写在代码里

泛型让一种类或方法适用于不同数据类型，同时保留编译期类型信息。`Result<T>` 中 T 是类型参数，使用时可以具体化为 User、CampusResource 或列表等引用类型。

| 写法 | 实际意思 |
| --- | --- |
| `Result<User>` | 结果中的 data 按 User 使用 |
| `Result<List<CampusResource>>` | data 是资源列表 |
| `Result<Void>` | 仍返回结果对象，但不携带业务数据 |
| `Result<?>` | data 的具体类型未知，适合通用展示 |

泛型不是“运行时任何值都能随便放”。例如拿 `Result<User>` 的数据时，编译器知道它是 User，减少强制转换和类型弄错的机会。`Result<?>` 也不等于 `Result<Object>`，不能把两种变量的赋值关系想当然地互换。

当前 [Result.java](../../../src/utils/Result.java) 包含 success、msg、data 三个字段，分别表示成败、说明和数据。`Result.fail` 会创建失败结果并将数据设为 null；`setSuccess(false)` 也会清理数据，这是类自己维护的一条约定。

`public static <T> Result<T> success(T data)` 中，方法名之前的 `<T>` 声明该静态方法自己的类型参数；不是某个 Result 实例已经确定的类型参数。初学时只要先看懂调用结果的类型，再学习完整泛型语法。

一个当前真实的重载细节：`Result.success("注册成功。")` 会选消息版本，字符串放进 msg；如果要同时表达消息与字符串数据，应调用两个参数的版本。不能只凭方法名猜 data 一定有值。

<a id="j13"></a>
## J13. 异常、throw、throws、try/catch：正常结果之外还有失败路径

异常是一种把失败从当前位置传给调用方的机制。抛出异常会中断当前正常执行，沿调用链寻找匹配的 catch，而不是返回一个普通值继续下一行。

```java
if (!user.matchesPassword(password)) {
    throw new PasswordErrorException("密码错误，登录失败。");
}
```

这里 `new` 创建异常对象，`throw` 抛出它。方法声明里的 `throws IOException` 则告知调用者有这种受检失败可能需要处理，不表示方法每次都会失败，也不会自动捕获异常。

`IOException` 是受检异常，编译器通常要求捕获或继续声明；本项目 `BusinessException` 继承 RuntimeException，其子类不受同样的强制声明要求，但仍然可以被捕获。UI 捕获 BusinessException，能统一处理密码错误、权限错误等具体子类。

下面省略了 UI 的其他操作，只展示捕获的读法：

```java
try {
    userService.login(username, password);
} catch (BusinessException e) {
    System.out.println(e.getMessage());
}
```

try 中调用若抛出匹配的业务异常，就跳到 catch；变量 e 引用捕获到的异常，`getMessage()` 读取其说明。当前真实 UI 会结合 Result 展示失败，并在菜单循环中继续处理后续输入，不是所有异常都让整个程序立即退出。

`ExceptionInInitializerError` 属于 Error 分支，不能靠 `catch (Exception)` 捕获。当前启动加载边界同时捕获它，是因为文件 DAO 的类初始化可能失败；这不意味着应到处捕获所有 Error 并继续运行。

当前代码存在三种不同结果，不能混淆：成功但列表为空；正常返回 `Result.fail(...)`；抛出业务异常。比如列表查询无匹配时可成功返回空列表，按 ID 查询不存在可返回失败结果，而无权修改资源会抛权限异常。详细契约要以对应方法为准。

<a id="j14"></a>
## J14. Lambda 和方法引用：把“如何判断”作为参数传进去

先看一段本项目查询所使用的条件：

```java
record -> record.getStatus() == ReserveStatus.PENDING
```

箭头左边是输入参数，右边是根据该参数计算的结果。这里输入一条预约，输出是否待审核。Lambda 不是立即遍历集合的命令；它描述一个稍后可以被调用的行为。

Java 的 Lambda 需要匹配一个函数式接口，即具有一个有效抽象方法的接口。`Predicate<ReserveRecord>` 表达输入预约、返回 boolean 的判断；`Function<CampusResource, String>` 可以表达从资源中取得字符串键。它们的主要方法分别是 test 和 apply。[Predicate API](https://docs.oracle.com/javase/8/docs/api/java/util/function/Predicate.html)，[Function API](https://docs.oracle.com/javase/8/docs/api/java/util/function/Function.html)。

教学写法：

```java
Predicate<ReserveRecord> pending =
        record -> record.getStatus() == ReserveStatus.PENDING;
boolean matched = pending.test(record);
```

`record` 在第二行调用处假定是已有预约变量。创建 pending 时不意味着已经检查完所有预约；调用 test 才对传入记录求值。

`CampusResource::getId` 是方法引用。在当前 `Comparator.comparing(CampusResource::getId)` 的上下文里，可以理解为从每个资源取 ID 作为比较键，效果对应 `resource -> resource.getId()`。`::` 不是立即调用某一个资源的 getter。

当前 UserService 有三个抽象方法，不能用一个 Lambda 完整实现它。不能把“接口”一律理解为“函数式接口”，也不能把写了一个箭头理解成整个项目已经变成纯函数式程序。

<a id="j15"></a>
## J15. Stream：从循环一步步过渡到筛选流水线

先看“找出待审核预约”的循环教学版本，外围权限检查和 Result 包装在此省略：

```java
List<ReserveRecord> pending = new ArrayList<ReserveRecord>();
for (ReserveRecord record : records.findAll()) {
    if (record.getStatus() == ReserveStatus.PENDING) {
        pending.add(record);
    }
}
```

增强 for 中冒号的读法是：“依次从右侧列表取出每一条预约，把当前元素的引用交给左侧 record，再执行花括号中的代码。”它不会为每次遍历自动复制一条新的预约对象。

同一筛选意图可以表达为：

```java
List<ReserveRecord> pending = records.findAll().stream()
        .filter(record -> record.getStatus() == ReserveStatus.PENDING)
        .collect(Collectors.toList());
```

从左往右读：取得记录列表；建立流；保留符合条件的元素；收集成结果列表。当前 `queryPendingReserves` 将筛选后的流交给私有 `collectReserveQuery` 完成收集和 Result 包装。

Stream 是一段处理元素的管线，不是另一个用于持久保存数据的容器。`filter` 等中间操作按需执行，终端操作触发求值；流被终端操作消费后不应重复使用，需要时从数据源重新建立流。[Java 8 Stream 包说明](https://docs.oracle.com/javase/8/docs/api/java/util/stream/package-summary.html)。

| 操作 | 读取方式 | 项目或教学例子 |
| --- | --- | --- |
| `filter` | 保留符合条件的元素 | 仅保留 PENDING |
| `map` | 把每个元素变成另一种结果 | 教学例：从资源取得名称；不是说当前查询已使用 map |
| `sorted` | 按规则排列 | 资源按 ID 排序 |
| `collect` | 将处理结果收集起来 | 收集成 List |
| `anyMatch` | 是否至少有一个符合条件 | 是否存在 PASS 冲突 |
| `findFirst` | 取第一条匹配结果 | 预约 DAO 按 ID 查找 |

`anyMatch` 和 `findFirst` 属于可以在答案已确定时提前结束的操作。它们不能消除此前已经完成的工作；这里调用 `findAll()` 时已经复制列表，即使后面的流很快短路，复制成本仍存在。[Stream API](https://docs.oracle.com/javase/8/docs/api/java/util/stream/Stream.html)。

本项目基于 Java 8，收集列表使用 `collect(Collectors.toList())`，不要直接照搬较新 Java 才提供的 `stream.toList()`。

<a id="j16"></a>
## J16. 函数式思想的好处：规则更集中，但不自动更快

函数式思想重视把处理过程写成可组合的函数，并减少共享可变状态和副作用。副作用是返回值之外的可观察影响，例如修改对象、往文件写数据、输出文字。纯函数可以先理解为：结果只由输入决定，并且不改变外部状态。

在这个项目中，用筛选谓词描述“属于当前用户”“状态是 PASS”“时间重叠”，能使每个条件的意图更集中。把筛选和收集组合起来，也减少了循环中的临时累加变量。这有助于阅读和针对单个条件设计例子，不是为了炫耀语法。

但查询会读取可变实体，提交预约还会生成 ID、读取当前时间、修改集合和保存文件。它们不能仅因内部使用 Lambda 就被称为纯函数。把写文件放进一个 Lambda，副作用仍然存在。

函数式风格的可读性与性能是两回事。列表查找仍可能逐条检查，排序仍有额外工作；需要判断是否值得使用时，应同时考虑代码意图、数据规模和测量结果。当前 `.stream()` 是顺序流，不能把它说成自动多线程；随意改成并行流也不会自动保护共享集合或文件。

练习时可以用两句话回答好处与边界：“当前查询把条件和结果组织得更清楚，便于组合与检查。它没有改变底层列表的数据结构，也没有让有状态业务变成纯函数或并发安全操作。”再去做 K13—K15、D29—D34 和 C13。

<a id="j17"></a>
## J17. Optional、枚举和时间：准确表达“可能没有”和“只能选这些”

`Optional<T>` 表达“有一个 T 值，或者没有值”。当前预约逻辑常写：

```java
ReserveRecord record = Optional.ofNullable(records.findById(recordId))
        .orElseThrow(() -> new BusinessException("预约记录不存在，无法取消。"));
```

先调用 DAO 查找；`ofNullable` 将 null 变成空 Optional，将非 null 变成有值 Optional；`orElseThrow` 在空时使用提供的行为创建并抛出异常，在有值时交回该记录。这里 `() -> ...` 是无参数的行为，只有需要时才为该空值创建异常。[Java 8 Optional API](https://docs.oracle.com/javase/8/docs/api/java/util/Optional.html)。

等价意图也可用 `if (record == null) throw ...` 表达。Optional 不会捕获 DAO 本身已抛出的异常，不会校验记录的每个字段，也不等于 Result 中的成功/失败状态。

枚举 `ReserveStatus` 限定四个有名字的值：PENDING、PASS、REJECT、CANCEL。它比随手写多个字符串更容易让编译器发现拼写错误。但“类型只能取这些值”和“状态之间可以怎样变化”是两个问题，后者仍由 `requireTransition` 检查。

项目中的资源状态目前仍是字符串 AVAILABLE、OCCUPIED、DISABLED，不要误以为它也已经定义为枚举。`LocalDateTime` 表示本地日期与时间，不自带时区。`isBefore` 是严格早于，时间相等时为 false；这决定了首尾相接的预约时间区间可以不算重叠。[Java 8 LocalDateTime API](https://docs.oracle.com/javase/8/docs/api/java/time/LocalDateTime.html)。

<a id="j18"></a>
## J18. 文件、编码、关闭资源：内存里的成功不等于保存成功

内存集合用于本次运行中的快速访问，进程结束后不会自动变成下一次运行的数据。持久化是把数据写入文件等可长期保存的介质；启动加载则把文件内容重新还原为对象。

当前 File DAO 在构造阶段加载集合，`add`、实体 setter 等先改变内存，`save` 再调用 FileUtil 写文件。这解释了为什么不能认为“已经加入 List”就代表“重启后还能查到”。它也引出失败恢复：保存可能失败，内存和文件可能出现不同结果。

文件里存的是字节，Java String 表达字符序列。UTF-8 是两者转换采用的编码。`FileInputStream` 读取字节，`InputStreamReader` 按指定编码转换为字符，`BufferedReader` 便于缓冲和按行读取；文件写入有对应的输出组件。

`try-with-resources` 把资源声明放在 try 后面的括号中，作用域退出时自动关闭这些资源，包括异常离开时。它负责资源关闭，不会自动撤销已写出的文件内容。[Java 8 自动关闭资源教程](https://docs.oracle.com/javase/tutorial/essential/exceptions/tryResourceClose.html)。

文本文件使用 `|` 分隔字段，但备注本身可能含 `|`、反斜杠或换行。FileUtil 通过转义区分“内容中的分隔符”和“真正字段边界”。所以直接用普通 split 替代解析器，可能破坏现有数据格式；这属于格式契约，不只是字符串小技巧。

学到这里，再阅读工具类 T01—T14 和综合 C08，就能讨论为什么文件覆盖失败和跨文件保存补偿不能等同数据库事务。

## 学完后按这个顺序做题

| 已学知识 | 先做的相关题组 | 能回答到什么程度 |
| --- | --- | --- |
| 类、对象、引用、构造器 | 01 章 E01—E20 | 区分实体、枚举、对象字段和对象间关联 |
| 方法、接口、封装、多态 | 核心 K02—K05；02 章 S01—S12 | 说清调用者看见什么、实现者承担什么 |
| static、final、工厂与单例 | 核心 K06—K09；01 章 D01—D04、D17—D22；02 章 S52—S55 | 指出实例在哪里创建、为什么能复用 |
| 引用、集合、泛型 | 01 章 D09—D16、D23—D28；04 章 T15—T22 | 区分列表复制、对象共享、结果数据类型 |
| 异常与控制流程 | 03 章 U05—U18、X01—X33 | 追踪失败如何中断并到达 UI |
| Lambda、Stream、Optional | 核心 K13—K15；01 章 D29—D34；综合 C13 | 手写等价循环，讲清收益与边界 |
| 文件与持久化 | 04 章 T01—T14；综合 C08 | 说明保存时机、格式与故障局限 |

题组全文分别在 [DAO与实体](01-DAO与实体逐文件问答.md)、[Service](02-Service逐文件问答.md)、[UI与异常](03-UI与异常逐文件问答.md)、[工具类](04-工具类逐文件问答.md)、[综合追问](05-综合追问与练习.md)。每道题先读题尝试解释，再看题后的详细答案；遇到设计原因，接着读 [课程设计基础](00B-软件构造与系统分析设计基础.md)。
