# 前端的 Java 学习路线

用这套 Demo 可以练完一个小型 Java 后端需求的开发闭环。目标是自己定位接口、定好验收条件、读懂 AI 改动，再用请求、SQL 和测试解释结果。用同一条路演业务练习，可以把时间花在 Java、数据库和失败场景上。

| 顺序 | 分支 | 练到什么程度可以继续 |
| --- | --- | --- |
| 1 | `main` | 能启动、调试、修改一条接口，验证分页、错误响应和事务，再从 JAR 启动复测。 |
| 2 | `feat/maven-module-layers` | 能在多模块结构里找到同一条接口，知道改动在哪个模块，以及最后从哪里打包和启动。 |
| 3 | `feat/middleware-practice` | 按任务挑一项，能定位远程调用、缓存、消息或定时任务的入口，并验证一次成功和一次失败或边界场景。这些练习也可在多模块分支运行。 |

## 1. 跑起来并建立基线

在 `main` 按 [README](README.md) 启动。看 `java -version` 和 Wrapper 的 `-v`，确认终端和 Maven 都用 JDK 27。打开 [pom.xml](pom.xml) 找 Java 版本与依赖，在 [application.yml](src/main/resources/application.yml) 找端口和 H2 数据源。IDEA 中配置项目 SDK、区分运行按钮与 Maven 命令见 [IDE.md](IDE.md)。

用 [requests.http](requests.http) 发列表、详情和创建，再试参数错误与查无数据。对照 HTTP 状态码和 JSON 里的业务 `code`。开新一轮练习时重启服务，内存 H2 会重新载入 [data.sql](src/main/resources/data.sql) 的两条数据。

## 2. 调试一次列表查询，边读边补 Java

从前端熟悉的请求开始。在 IDE 给 `list` 打断点，发送 `GET /api/roadshows?keyword=java&page=1&size=1`。跟着下面四步走。启动与请求的完整调用顺序、MyBatis 执行 SQL 的过程见[技术导读](TECHNOLOGY.md)。

1. **Controller** 用 `@RequestParam` 绑定 Query 和默认值，再做参数校验。找构造函数，看 Spring 如何把 `@Service` 管理的 Bean 注入进去。接着对照创建接口的 `@RequestBody` 和 `@Valid`。[RoadshowController](src/main/java/dev/javademo/web/RoadshowController.java)
2. **Service** 把 `page` 和 `size` 算成 `offset`，处理空关键词并转义 `LIKE` 的通配符。单步看输入如何变成 Mapper 的参数。[RoadshowService](src/main/java/dev/javademo/service/RoadshowService.java)
3. **Mapper** 从 Java 接口找 XML 里同名的 SQL，核对 `@Param` 和 `#{...}` 如何对应、`resultMap` 如何映射表字段。比较查列表与查总数的 `WHERE`，再看 `ORDER BY`、`LIMIT` 和 `OFFSET`。结合建表 SQL 找主键与外键，读到真实项目的多表查询时再练 `JOIN`。[RoadshowMapper](src/main/java/dev/javademo/dao/RoadshowMapper.java) · [Mapper XML](src/main/resources/mapper/RoadshowMapper.xml) · [schema.sql](src/main/resources/schema.sql)
4. **响应** 读懂 `ApiResult<PageResult<Roadshow>>`，解释 `data.items`、`data.total` 和状态码。去掉关键词并保留 `size=1`，检查为什么只返回一条记录，`total` 却是 2。[PageResult](src/main/java/dev/javademo/common/PageResult.java) · [ApiExceptionHandler](src/main/java/dev/javademo/web/ApiExceptionHandler.java)

读代码时先把这些 Java 概念学到能解释当前例子。

| 概念 | 怎么练 |
| --- | --- |
| 类、接口和方法 | 用 `RoadshowService` 读构造器、字段、方法签名、访问修饰符、`static` 和 `final`。用 `RoadshowMapper` 看接口声明及框架提供的实现。遇到继承、重载、重写和枚举时再结合实际代码区分。 |
| 类型、空值和时间 | 对照路演插入前可以为 `null` 的 `Long id` 与详情接口必有值的 `long id`。看懂装箱、拆箱及空值边界。跟踪 `String` 和 `LocalDateTime` 如何从 JSON 变成 Java 字段，确认请求里是否包含时区。 |
| DTO、集合和泛型 | 用 `record CreateRoadshowRequest` 看请求 DTO，再把分页响应的泛型逐层拆开。现在先掌握 `List<T>` 和空列表。遇到按 ID 查找或去重再学 `Map`、`Set`、`equals` 和 `hashCode`。 |
| 注解和异常 | 区分编译时检查重写的 `@Override` 和运行时由框架读取的 `@GetMapping`、`@Valid`、`@Service`。请求不存在的 ID，跟到抛出异常的 `throw` 和处理异常的 `@RestControllerAdvice`。遇到失败，先定位异常类型、`Caused by` 和对应业务行。遇到 `throws` 或 `try/catch` 时再对照受检异常和运行时异常的处理方式。 |
| Lambda、方法引用和 Stream | 先用熟悉的 JS `filter`、`map` 对照 Java 写法。多模块分支的 `RoadshowService::toResponse` 可以练方法引用；回到 `articlecenter` 的 `HomeColumnConfigService` 再读 `stream().map(...).collect(Collectors.toList())`。 |

## 3. 配合 AI 完成一个兼容旧调用方的小需求

在自己的练习分支给列表增加可选的 `organizerCode` 筛选。先写验收，再让 AI 实现。以下结果以 H2 初始两条数据为准。

| 请求 | 预期 |
| --- | --- |
| `GET /api/roadshows?size=1` | 200，返回 1 条，`total=2`，省略新参数时保留原行为。 |
| `GET /api/roadshows?organizerCode=frontend` | 200，只返回 `Frontend Architecture`，`total=1`。 |
| `GET /api/roadshows?organizerCode=engineering&keyword=frontend` | 200，`items=[]`，`total=0`，两个条件同时生效。 |
| `GET /api/roadshows?page=0` | 400，保留已有校验。 |

可以把表中的用例和这段要求一起交给 AI。

> 为列表增加可选的 `organizerCode` 筛选。先列出入口、业务方法、Mapper 和测试位置，再做改动。让列表和总数使用相同条件，用 MyBatis 参数绑定。保留原关键词、分页和响应行为，以表中用例验收。若要处理空字符串，先说明它会被当作省略还是校验错误。

审查时从 Controller 参数一路追到两个 SQL，确认新增筛选对列表和 `total` 都生效。看 [集成测试](src/test/java/dev/javademo/web/RoadshowIntegrationTest.java) 是怎样断言状态码、JSON 和数据库状态的，再自己跑测试、发请求并记录看到的结果。

## 4. 练一次写入、回滚和打包

用请求样例创建路演，检查 HTTP 201 和 `Location`，跟着链接查询新数据。去 [Service](src/main/java/dev/javademo/service/RoadshowService.java) 看 `@Transactional` 如何把路演和审计记录两次写入放在一起。再读 `rollsBackRoadshowWhenAuditInsertFails` 测试，弄清它如何让第二条 SQL 失败，并断言第一条写入回滚。改真实写入业务时，再问重复请求会怎样、是否有唯一约束、事务在哪提交或回滚。

按 [README](README.md) 跑 `test`、`clean verify` 并启动打包后的 JAR。验收时分别记录测试是否通过、是否成功打包、JAR 启动后能否复现用例。终端报错时，先分清是编译失败、测试断言失败，还是服务启动或接口响应失败。

先会区分 Maven 常用阶段。`test` 跑测试，`package` 生成 JAR，`verify` 包含打包和项目配置的验证步骤，`install` 进一步把产物装进本机 Maven 仓库，供独立构建的项目引用。

## 5. 按任务扩展，再回到本地项目

完成基础练习后，先把改动留在自己的练习分支。到 `feat/maven-module-layers` 重走同一个列表接口。对照各个 `pom.xml`，确认 `web → service → dao`，以及 `api` 的 DTO 和 Feign 契约、`common` 的共享结构由谁依赖。用父 POM 的 `dependencyManagement` 找统一版本，用子模块的 `dependencies` 找实际依赖，再追一次传递依赖。按该分支 README 用 `-pl demo-web -am` 构建，再启动 Web JAR。

| 遇到的任务 | 先关注什么 | 用什么练 |
| --- | --- | --- |
| 改远程调用 | Feign 请求参数、Eureka 服务名、超时和失败时返回给前端的状态。 | 先查到主办方，再停掉 provider 观察 502。回原项目追 `AiAvatarJoinMeetingApi`、Web 实现和 Hystrix 降级。 |
| 改缓存 | Key、命中与未命中、TTL，以及数据库变化后何时更新缓存。 | Redis Profile 请求详情后查键与 TTL。涉及跨实例互斥时再学分布式锁。 |
| 改消息或定时任务 | 提交前后何时发送、回滚会怎样、重复消费如何处理、任务能否重跑。 | RabbitMQ 看发布和消费日志，定时任务看周期统计。真实环境补重试、幂等和 XXL-Job 恢复。 |
| 改权限、慢查询或异步 | 谁能访问、数据归属、SQL 查了多少、并发任务失败或超时后的结果。 | 结合真实仓库验证。遇到慢查询看索引和 `EXPLAIN`，遇到异步列表看 `RoadshowListHelper` 的线程池和 `CompletableFuture`。 |

JVM、GC、字节码、集合与 Spring 源码、高级泛型、从零搭微服务和 Maven 插件开发可以后置。平时先认得相关概念，遇到具体问题再查。涉及金额用 `BigDecimal` 补精度规则，涉及空值用实际调用链判断 `Optional` 是否合适。遇到搜索、分析或文档数据的需求，再按实际依赖补 Elasticsearch、ClickHouse 或 MongoDB。

**带回 `E:\java` 的第一个练习**。在 `articlecenter` 追 `POST /json/home-column-config/list`，按 `HomeColumnConfigController → HomeColumnConfigService → HomeColumnConfigMapper.xml` 找请求头 `b` 到版本号的转换。核对版本区间、软删除和排序，再看 `HomeColumnConfigResp` 的 Lombok `@Data` 提供了哪些访问方法。读到 `@Builder` 和 `@Slf4j` 时，分别找生成的构建方法和日志字段。如果练习加 `columnType`，验收缺省、命中、无匹配和版本边界。接着到 `livecenter` 的 `EventSummaryContentSourceService` 看真实事务，再练服务间调用。

两个参考仓库的 POM 当前使用 Java 8 和 Spring Boot 1.5.10。把练习迁过去时，按原仓库的 Java 8 语法、`javax.*`、Maven 模块和测试框架来写。例如 DTO 沿用普通类和 Lombok，Stream 收集用 `Collectors.toList()`。`articlecenter` 的 `SubscriptionGroupQuotaServiceTest` 可以用来读 JUnit 4 和 Mockito 写法。遇到依赖下载失败先查仓库配置和访问权限。涉及权限、真实 MySQL 表结构和部署环境的验收按原项目配置验证。
