# 技术导读

从前端的 `fetch('/api/roadshows?keyword=java')` 出发。服务端按 `Controller → Service → Mapper → H2` 查询数据，再返回 JSON。加一个筛选条件时，可以顺着这条链检查参数、业务规则、SQL 和接口测试。

## 为什么拆成 Maven 模块

`livecenter` 和 `articlecenter` 都按 `web → service → dao` 组织请求链路。它们各有一个 `api` 模块，其他 Java 服务可只依赖其中的 Feign 接口和 DTO。拆成模块后，每部分都有自己的 POM 和 JAR，可以明确声明谁依赖谁，也可以单独复用接口契约。前端可把 `demo-api` 类比为供多个项目引用的请求类型和客户端定义包。

| 模块 | 职责 | 从哪里看 |
| --- | --- | --- |
| `demo-api` | 定义服务的请求、响应和 Feign 客户端契约。 | [CreateRoadshowRequest](demo-api/src/main/java/dev/javademo/api/CreateRoadshowRequest.java)、[RoadshowResponse](demo-api/src/main/java/dev/javademo/api/RoadshowResponse.java)、[OrganizerClient](demo-api/src/main/java/dev/javademo/api/organizer/OrganizerClient.java) |
| `demo-dao` | DAO 是数据访问层。这里包含数据库对象、MyBatis 接口和 XML、H2 建表与初始化数据。 | [Roadshow 数据库对象](demo-dao/src/main/java/dev/javademo/dao/domain/Roadshow.java)、[RoadshowMapper](demo-dao/src/main/java/dev/javademo/dao/RoadshowMapper.java) |
| `demo-service` | 实现业务规则、事务和跨服务编排。Service 调 DAO 查数据，再转换成 API DTO。 | [RoadshowService](demo-service/src/main/java/dev/javademo/service/RoadshowService.java)、[RoadshowOrganizerService](demo-service/src/main/java/dev/javademo/service/RoadshowOrganizerService.java) |
| `demo-web` | Spring Boot 启动和 HTTP 入口。Controller 接收、校验请求，调用 Service，再决定响应状态。可执行 JAR 和应用集成测试都在这里。 | [JavaDemoApplication](demo-web/src/main/java/dev/javademo/JavaDemoApplication.java)、[RoadshowController](demo-web/src/main/java/dev/javademo/web/RoadshowController.java) |
| `demo-common` | 放可跨模块复用的响应与分页结构。 | [ApiResult](demo-common/src/main/java/dev/javademo/common/ApiResult.java)、[PageResult](demo-common/src/main/java/dev/javademo/common/PageResult.java) |

根 [pom.xml](pom.xml) 聚合五个模块并统一管理版本。主依赖方向是 `demo-web → demo-service → demo-dao`，其中 Web 和 Service 都使用 `demo-api` 和 `demo-common`。部署时启动 `demo-web` 的 JAR，其余模块随它一起打包。

## 基础技术

| 技术 | 在这个项目里的作用 | 代码入口 |
| --- | --- | --- |
| Java 27、JDK、JVM | Java 是语言。JDK 提供编译器和运行工具，JVM 执行编译后的字节码。Maven 把应用打包成可用 `java -jar` 启动的 JAR。 | [pom.xml](pom.xml) 的 `java.version` |
| Maven、Maven Wrapper | `pom.xml` 和前端的 `package.json` 都声明依赖。Maven 还管理编译、测试和打包，Wrapper 让项目使用指定的 Maven 版本。 | [pom.xml](pom.xml)、[Wrapper 配置](.mvn/wrapper/maven-wrapper.properties) |
| Spring Boot | 从 `main` 启动应用，按依赖和配置自动装配组件，并启动内置 HTTP 服务器。端口和数据库连接由 YAML 配置。 | [JavaDemoApplication](demo-web/src/main/java/dev/javademo/JavaDemoApplication.java)、[application.yml](demo-web/src/main/resources/application.yml) |
| Spring MVC、Jakarta Validation | Controller 类似服务端的路由处理器。Spring MVC 把 URL 参数和 JSON 请求体绑定到 Java 入参。校验注解检查必填、格式和范围，非法输入返回 HTTP 400。 | [RoadshowController](demo-web/src/main/java/dev/javademo/web/RoadshowController.java)、[CreateRoadshowRequest](demo-api/src/main/java/dev/javademo/api/CreateRoadshowRequest.java)、[ApiExceptionHandler](demo-web/src/main/java/dev/javademo/web/ApiExceptionHandler.java) |
| Service、事务 | Service 处理业务规则，例如把页码换算成 SQL 偏移量。创建路演和写入审计记录在同一事务内，审计写入失败时一起回滚。 | [RoadshowService](demo-service/src/main/java/dev/javademo/service/RoadshowService.java) 的 `list` 和 `@Transactional create` |
| MyBatis、Mapper | Mapper 的 Java 接口声明可调用的方法，XML 定义 SQL、参数绑定和结果映射。想确认列表的筛选、排序和总数算法，直接看 SQL。 | [RoadshowMapper](demo-dao/src/main/java/dev/javademo/dao/RoadshowMapper.java)、[Mapper XML](demo-dao/src/main/resources/mapper/RoadshowMapper.xml) |
| H2 | 内嵌的关系数据库。Demo 使用内存模式，启动时建表并插入样例数据，重启后重置。 | [schema.sql](demo-dao/src/main/resources/schema.sql)、[data.sql](demo-dao/src/main/resources/data.sql) |
| JUnit、MockMvc | JUnit 运行测试方法，MockMvc 在测试中模拟 HTTP 请求。集成测试同时检查状态码、JSON 和实际 H2 数据。 | [RoadshowIntegrationTest](demo-web/src/test/java/dev/javademo/web/RoadshowIntegrationTest.java) |

## 读代码时常见的写法

- **Bean 和依赖注入（DI）**。Bean 是由 Spring 管理的对象。Controller 在构造函数声明它需要 `RoadshowService`，Spring 在创建它时传入对应 Bean。
- **注解（Annotation）**。像 `@GetMapping`、`@Valid` 这样的标记给框架提供信息。看到注解时，先确认它负责的是路由、校验、事务还是组件装配。
- **DTO、record 和泛型**。DTO 描述层与层之间传递的数据。这里用 `record CreateRoadshowRequest` 定义请求字段，类似前端的请求类型。泛型 `ApiResult<PageResult<RoadshowResponse>>` 表示响应的 `data` 是一页路演数据。
- **异常和错误响应**。查不到路演时，Service 抛出业务异常，`@RestControllerAdvice` 集中把它转换成 HTTP 404 和对应的业务错误码。

## 继续了解

- Java 语法和构建流程可看 [Dev.java 语言指南](https://dev.java/learn/language/) 和 [Maven 入门](https://maven.apache.org/guides/getting-started/maven-in-five-minutes.html)。
- 多模块的构建顺序和 `-pl`、`-am` 参数可看 [Maven 多模块指南](https://maven.apache.org/guides/mini/guide-multiple-modules.html)。
- 改接口或查询时可查 [Spring MVC 控制器](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller.html) 和 [MyBatis Mapper XML](https://mybatis.org/mybatis-3/sqlmap-xml.html)。
- 遇到写入一致性和接口回归时可查 [Spring 事务](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/annotations.html) 和 [MockMvc](https://docs.spring.io/spring-framework/reference/testing/mockmvc.html)。

## 中间件与定时任务

查 `GET /api/roadshows/1/organizer` 时，路演服务先从 H2 读取 `organizerCode`，再通过 Feign 请求主办方服务。可以先练固定地址，再打开 Eureka，看看同一次请求如何从配置 URL 变为按服务名查找实例。启动命令和原项目代码对照见 [README](README.md) 的第 4 节。

| 技术 | 在这个项目里的作用 | 代码入口 |
| --- | --- | --- |
| Spring Profile | 类似用 `.env.*` 切换一组配置，还能决定哪些组件启用。通过 `--spring.profiles.active` 选择模式，例如 `feign` 启用固定地址调用，`provider,discovery` 启动并注册主办方服务。 | [Feign 配置类](demo-web/src/main/java/dev/javademo/catalog/CatalogFeignConfig.java)、[discovery 配置](demo-web/src/main/resources/application-discovery.yml) |
| Spring Cloud OpenFeign | 服务端发 HTTP 请求的客户端，职责类似前端的 `fetch`。在接口上声明请求路径和返回类型，Feign 负责发请求和解析响应。 | [OrganizerClient](demo-api/src/main/java/dev/javademo/api/organizer/OrganizerClient.java) |
| Eureka、Spring Cloud LoadBalancer | Eureka 是服务注册表，记录服务名和实例地址。`discovery` 模式按 `organizer-catalog` 查找实例，LoadBalancer 选出调用目标。 | [EurekaRegistryConfig](demo-web/src/main/java/dev/javademo/infrastructure/EurekaRegistryConfig.java)、[discovery 配置](demo-web/src/main/resources/application-discovery.yml) |
| Redis、Spring Cache | Redis 保存路演详情的缓存副本。`@Cacheable` 按路演 ID 查缓存，命中时直接返回，未命中时查 H2 并写入 Redis。TTL 是键的存活时间，这里是 5 分钟。 | [RoadshowService](demo-service/src/main/java/dev/javademo/service/RoadshowService.java) 的 `find`、[RedisCacheConfig](demo-service/src/main/java/dev/javademo/service/cache/RedisCacheConfig.java) |
| RabbitMQ、Spring AMQP | 生产者在数据库提交后发送路演 ID，RabbitMQ 把消息放到队列，消费者用 `@RabbitListener` 读取并记录日志。数据库事务回滚时跳过发送。 | [RoadshowMessaging](demo-service/src/main/java/dev/javademo/service/messaging/RoadshowMessaging.java) |
| Spring 定时任务 | `@Scheduled` 由应用内调度器触发。这里使用 `fixedDelay`，每次统计路演总数结束后默认等 30 秒，再开始下一次。原项目使用 XXL-Job。 | [RoadshowCountJob](demo-service/src/main/java/dev/javademo/service/jobs/RoadshowCountJob.java) |

### 继续了解

- 从应用配置和服务调用入手可看 [Spring Boot Profiles](https://docs.spring.io/spring-boot/reference/features/profiles.html)、[OpenFeign](https://docs.spring.io/spring-cloud-openfeign/reference/spring-cloud-openfeign.html) 和 [Eureka 服务发现](https://docs.spring.io/spring-cloud-netflix/reference/spring-cloud-netflix.html)。
- 按练习主题可查 [Redis TTL](https://redis.io/docs/latest/commands/ttl/)、[RabbitMQ Java 入门](https://www.rabbitmq.com/tutorials/tutorial-one-java) 和 [Spring Scheduling](https://docs.spring.io/spring-framework/reference/integration/scheduling.html)。
