# 技术导读

从前端的 `fetch('/api/roadshows?keyword=java')` 出发。服务端按 `Controller → Service → Mapper → H2` 查询数据，再返回 JSON。加一个筛选条件时，可以顺着这条链检查参数、业务规则、SQL 和接口测试。

## 基础技术

| 技术 | 在这个项目里的作用 | 代码入口 |
| --- | --- | --- |
| Java 27、JDK、JVM | Java 是语言。JDK 提供编译器和运行工具，JVM 执行编译后的字节码。Maven 把应用打包成可用 `java -jar` 启动的 JAR。 | [pom.xml](pom.xml) 的 `java.version` |
| Maven、Maven Wrapper | `pom.xml` 和前端的 `package.json` 都声明依赖。Maven 还管理编译、测试和打包，Wrapper 让项目使用指定的 Maven 版本。 | [pom.xml](pom.xml)、[Wrapper 配置](.mvn/wrapper/maven-wrapper.properties) |
| Spring Boot | 从 `main` 启动应用，按依赖和配置自动装配组件，并启动内置 HTTP 服务器。端口和数据库连接由 YAML 配置。 | [JavaDemoApplication](src/main/java/dev/javademo/JavaDemoApplication.java)、[application.yml](src/main/resources/application.yml) |
| Spring MVC、Jakarta Validation | Controller 类似服务端的路由处理器。Spring MVC 把 URL 参数和 JSON 请求体绑定到 Java 入参。校验注解检查必填、格式和范围，非法输入返回 HTTP 400。 | [RoadshowController](src/main/java/dev/javademo/web/RoadshowController.java)、[CreateRoadshowRequest](src/main/java/dev/javademo/api/CreateRoadshowRequest.java)、[ApiExceptionHandler](src/main/java/dev/javademo/web/ApiExceptionHandler.java) |
| Service、事务 | Service 处理业务规则，例如把页码换算成 SQL 偏移量。创建路演和写入审计记录在同一事务内，审计写入失败时一起回滚。 | [RoadshowService](src/main/java/dev/javademo/service/RoadshowService.java) 的 `list` 和 `@Transactional create` |
| MyBatis、Mapper | Mapper 的 Java 接口声明可调用的方法，XML 定义 SQL、参数绑定和结果映射。想确认列表的筛选、排序和总数算法，直接看 SQL。 | [RoadshowMapper](src/main/java/dev/javademo/dao/RoadshowMapper.java)、[Mapper XML](src/main/resources/mapper/RoadshowMapper.xml) |
| H2 | 内嵌的关系数据库。Demo 使用内存模式，启动时建表并插入样例数据，重启后重置。 | [schema.sql](src/main/resources/schema.sql)、[data.sql](src/main/resources/data.sql) |
| JUnit、MockMvc | JUnit 运行测试方法，MockMvc 在测试中模拟 HTTP 请求。集成测试同时检查状态码、JSON 和实际 H2 数据。 | [RoadshowIntegrationTest](src/test/java/dev/javademo/web/RoadshowIntegrationTest.java) |

## 服务如何启动、请求如何走

启动只发生一次：

```text
JavaDemoApplication.main
└─ SpringApplication.run
   ├─ 扫描 dev.javademo.*，创建 Controller、Service、Mapper 代理、ApiExceptionHandler
   ├─ 读取 application.yml（端口、H2、mapper 路径）
   ├─ 解析 resources/mapper/RoadshowMapper.xml，注册 MappedStatement
   ├─ schema.sql / data.sql 初始化 H2
   └─ 启动 Tomcat，监听 127.0.0.1:8087
```

`JavaDemoApplication` 不直接执行 XML；XML 在启动时被 MyBatis 解析成内存中的 SQL 描述，之后请求只通过接口代理调用这些已注册的语句。

每个请求的通用调用链：

```text
HTTP → Tomcat → DispatcherServlet → HandlerMapping
  → 参数绑定/校验 → RoadshowController → RoadshowService（@Transactional 代理）
  → RoadshowMapper 接口代理 → Mapper XML 对应的语句 → JDBC/HikariCP → H2
  → resultMap 映射对象 → PageResult/ApiResult 包装 → Jackson 输出 JSON
```

三个接口的具体顺序：

| 接口 | 顺序 |
| --- | --- |
| `GET /api/roadshows` | `RoadshowController.list` → `RoadshowService.list`（转义关键词、算 `offset`）→ `Mapper.findPage` → `Mapper.count` → `PageResult` → `ApiResult` |
| `GET /api/roadshows/{id}` | `Controller.find` → `Service.find` → `Mapper.findById`；查不到抛 `RoadshowNotFoundException` → `ApiExceptionHandler.notFound` 返回 404 |
| `POST /api/roadshows` | Jackson 反序列化 `CreateRoadshowRequest` → `@Valid` 校验 → `Controller.create` → `Service.create`（开启事务）→ `insert` 回填 id → `insertCreatedAudit` → `findById` → 提交事务 → 201 + `Location` |

`RoadshowService.list` 里 `new PageResult<>(mapper.findPage(...), mapper.count(...), ...)` 的参数从左到右求值，所以先查列表再查总数。异常统一由 `ApiExceptionHandler` 按类型转成 400/404 的 `ApiResult`。

## MyBatis 如何执行 SQL

1. **启动时**：`mybatis-spring-boot-starter` 自动配置扫描 `@Mapper` 接口，生成 JDK 动态代理 Bean；读取 `mybatis.mapper-locations: classpath:mapper/*.xml`，解析 XML 并注册 `MappedStatement`。
2. **绑定的键**：`namespace` 必须等于 Mapper 接口全限定名，语句 `id` 必须等于方法名（如 `dev.javademo.dao.RoadshowMapper.findPage`）；不一致会报 `Invalid bound statement (not found)`。
3. **请求时**：调用接口方法 → 代理按「接口名.方法名」找到 `MappedStatement` → `SqlSessionTemplate` → `Executor` → `StatementHandler` → JDBC `PreparedStatement` → H2。
4. **SQL 生成**：`<if>` 等动态标签按参数拼接；`#{}` 转成 `?` 占位符，用 `PreparedStatement` 设置值，`@Param` 提供参数名；`${}` 会直接拼字符串，不要用于用户输入。`<include>` 复用 SQL 片段。
5. **结果映射**：`<resultMap>` 按列映射到 `Roadshow` 构造器；`useGeneratedKeys` 在插入后调用 `setId` 回填自增主键。
6. **事务**：`@Transactional` 的 Service 方法由代理开启事务，Mapper 调用复用同一连接，正常返回提交，抛出运行时异常回滚。

打开 SQL 日志，在 `application.yml` 增加：

```yaml
logging:
  level:
    dev.javademo.dao: debug
```

控制台会打印实际 SQL、参数和返回行数。

## 目录与命名

只有少数名字和位置是框架的硬约束：

- `JavaDemoApplication` 的包 `dev.javademo` 必须覆盖所有组件，因为 `@SpringBootApplication` 从它所在包向下扫描；
- Java 的 `package` 声明必须和目录一致；
- Mapper XML 的 `namespace` 等于接口全限定名，路径匹配 `application.yml` 的 `mybatis.mapper-locations`，语句 `id` 等于方法名；
- `application.yml`、`schema.sql`、`data.sql` 是 Spring Boot 按固定名字加载的文件。

其余是社区/团队约定：`web`（或 `controller`）放 HTTP 入口，`service` 放业务规则和事务边界，`dao`（MyBatis 项目也常叫 `mapper`）放数据访问接口，`api` 放请求/响应 DTO，`model`（或 `entity`）放内部模型，`common` 放共享结构。文件名 `*Controller`、`*Service`、`*Mapper`、`*Request` 也用于表达角色，框架真正识别的是注解。

这样分层是为了保持 `web → service → dao` 的单向依赖、把 SQL 与业务规则分开，并让 DTO 和内部模型独立变化。单模块时这些只是约定；`feat/maven-module-layers` 分支把同样的分层拆成 Maven 模块，用依赖关系约束方向。小项目按层分包直观，大项目也常按业务域分包（如 `articlecenter`、`livecenter` 下再分 `web/service/dao`）。

不要为改名而改名：移动包时需同步更新 `package`、XML 的 `namespace`、`mapper-locations` 和测试目录，并运行 `sh ./mvnw test`。

## 读代码时常见的写法

- **Bean 和依赖注入（DI）**。Bean 是由 Spring 管理的对象。Controller 在构造函数声明它需要 `RoadshowService`，Spring 在创建它时传入对应 Bean。
- **注解（Annotation）**。像 `@GetMapping`、`@Valid` 这样的标记给框架提供信息。看到注解时，先确认它负责的是路由、校验、事务还是组件装配。
- **DTO、record 和泛型**。DTO（Data Transfer Object）是只在层或接口之间传数据的简单对象，类似前端的请求/响应 TypeScript 类型。`CreateRoadshowRequest` 是请求 DTO，带校验注解；`ApiResult`、`PageResult` 是响应包装；`Roadshow` 是内部模型。分开可以避免请求直接传数据库生成的 `id`，也让接口契约和内部模型独立变化。`record` 适合不可变数据载体；泛型 `ApiResult<PageResult<Roadshow>>` 表示响应的 `data` 是一页路演数据。
- **异常和错误响应**。查不到路演时，Service 抛出业务异常，`@RestControllerAdvice` 集中把它转换成 HTTP 404 和对应的业务错误码。

## 继续了解

- IDE 配置、运行按钮与 Maven 命令的区别见 [IDE.md](IDE.md)。
- Java 语法和构建流程可看 [Dev.java 语言指南](https://dev.java/learn/language/) 和 [Maven 入门](https://maven.apache.org/guides/getting-started/maven-in-five-minutes.html)。
- 改接口或查询时可查 [Spring MVC 控制器](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller.html) 和 [MyBatis Mapper XML](https://mybatis.org/mybatis-3/sqlmap-xml.html)。
- 遇到写入一致性和接口回归时可查 [Spring 事务](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/annotations.html) 和 [MockMvc](https://docs.spring.io/spring-framework/reference/testing/mockmvc.html)。
