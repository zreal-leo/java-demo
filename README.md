# Java 路演练习

用同一条路演业务练习 Maven 多模块开发。项目使用 JDK 27、Spring Boot、MyBatis 和 H2，按 `livecenter` 和 `articlecenter` 的结构组织 `web`、`service`、`dao`、`api` 和 `common`。

先看[技术导读](TECHNOLOGY.md)，了解模块职责、依赖关系和对应的代码入口。

## 1. 构建、启动并发请求

准备 JDK 27，确认 `java -version` 和 Maven Wrapper 的 `-v` 显示的是同一个版本。macOS 上在项目根目录运行以下命令，Windows PowerShell 上把 `sh ./mvnw` 换成 `.\mvnw.cmd`。

```sh
sh ./mvnw -pl demo-web -am clean package
java -jar demo-web/target/demo-web-1.0.0-SNAPSHOT.jar
```

`-pl demo-web` 选中启动模块，`-am` 一起构建它依赖的本地模块。改完代码后重新打包，再启动新 JAR。

服务地址是 `http://127.0.0.1:8087`。用 [requests.http](requests.http) 发列表和新建请求。H2 在启动时载入两条样例数据，重启后数据重置。列表也可以直接在浏览器打开 `http://127.0.0.1:8087/api/roadshows?keyword=java`。

## 2. 调试一条列表请求

在 IDE 中打开根目录的 `pom.xml` 导入全部模块，用 JDK 27 调试 `demo-web` 中的 [JavaDemoApplication](demo-web/src/main/java/dev/javademo/JavaDemoApplication.java)。如果终端还在运行服务，先停止它。给 Controller 和 Service 的 `list` 方法打断点，再发一次列表请求。

| 位置 | 看什么 |
| --- | --- |
| [Controller](demo-web/src/main/java/dev/javademo/web/RoadshowController.java) | Query 参数怎么进入 Java，页码和每页大小在哪里校验。 |
| [Service](demo-service/src/main/java/dev/javademo/service/RoadshowService.java) | 页码怎么变成 SQL 的 `offset`，创建时两次写入如何一起提交或回滚。 |
| [Mapper XML](demo-dao/src/main/resources/mapper/RoadshowMapper.xml) | Java 接口和 SQL 的对应关系，查询列表和计算 `total` 为什么共用筛选条件。 |
| [集成测试](demo-web/src/test/java/dev/javademo/web/RoadshowIntegrationTest.java) | 怎么断言 HTTP 状态、响应 JSON，以及写入失败后的数据库状态。 |

## 3. 用 AI 协作做一个改动

给列表加一个可选的 `organizerCode` 筛选。让 AI 先指出 Controller、Service 和 Mapper 要动的位置，再补实现和测试。验收时对照以下结果。

- 省略 `organizerCode` 时，原有列表和关键词筛选行为照旧。
- 只传 `organizerCode=frontend` 时，返回 `Frontend Architecture`，`total` 为 1。
- 同时传 `organizerCode=engineering&keyword=frontend` 时，返回空列表，`total` 为 0。

```sh
sh ./mvnw test
sh ./mvnw -pl demo-web -am clean verify
```

日常改完先跑 `test`。交付前用 `clean verify` 从干净状态编译、测试并打包。停止开发进程后启动 JAR，再用请求样例做一次回归。

## 4. 按需练习中间件

本分支用同一条路演业务串起扩展练习。默认启动仍使用 H2，可单独激活各项 Profile。

| 练习 | 原项目参考 | Demo 入口 |
| --- | --- | --- |
| Feign 和 Eureka | `livecenter` 的 `AiAvatarJoinMeetingApi` 和 `livecenter-web/pom.xml` | [OrganizerClient](demo-api/src/main/java/dev/javademo/api/organizer/OrganizerClient.java)、[Eureka 配置](demo-web/src/main/resources/application-discovery.yml) |
| Redis | `articlecenter` 的 `CacheConfig` | [RedisCacheConfig](demo-service/src/main/java/dev/javademo/service/cache/RedisCacheConfig.java) |
| RabbitMQ | `articlecenter` 的 `article-web/pom.xml` 声明了 Rabbit binder，`ArticleApplication` 排除了 Rabbit 自动配置 | [RoadshowMessaging](demo-service/src/main/java/dev/javademo/service/messaging/RoadshowMessaging.java) 使用 `RabbitTemplate` 演示发布和消费 |
| 定时任务 | `livecenter` 的 `AiAvatarJob` 使用 XXL-Job | [RoadshowCountJob](demo-service/src/main/java/dev/javademo/service/jobs/RoadshowCountJob.java) 使用 `@Scheduled` 在应用内触发统计 |

### Feign 和 Eureka

使用第 1 节打包生成的 JAR。先停止占用 `8087` 的 Demo 进程，再在各自的终端执行以下命令。

用固定地址练习 Feign 时，依次启动主办方服务和路演服务。

```sh
java -jar demo-web/target/demo-web-1.0.0-SNAPSHOT.jar --spring.profiles.active=provider
java -jar demo-web/target/demo-web-1.0.0-SNAPSHOT.jar --spring.profiles.active=feign
```

在 [requests.http](requests.http) 执行主办方查询，观察路演服务怎样把数据库里的 `organizerCode` 传给 Feign。停止主办方服务后再请求一次，可以看到路演服务返回 HTTP 502。

练习服务发现时，停止上面的进程，再依次启动以下三种角色。

```sh
java -jar demo-web/target/demo-web-1.0.0-SNAPSHOT.jar --spring.profiles.active=registry
java -jar demo-web/target/demo-web-1.0.0-SNAPSHOT.jar --spring.profiles.active=provider,discovery
java -jar demo-web/target/demo-web-1.0.0-SNAPSHOT.jar --spring.profiles.active=discovery
```

在 `http://127.0.0.1:8761` 等待 `ORGANIZER-CATALOG` 显示 `UP`，再启动第三条命令并查询主办方。这个 Profile 下 Feign 按 `organizer-catalog` 服务名找实例。

### Redis、RabbitMQ 和定时任务

Redis 或 RabbitMQ 使用你已有的本地服务。可通过 Spring Boot 环境变量覆盖地址和账号，例如 `SPRING_DATA_REDIS_HOST`、`SPRING_RABBITMQ_HOST` 或 `SPRING_RABBITMQ_USERNAME`。

- `--spring.profiles.active=redis` 使用 `127.0.0.1:6379`。请求 `GET /api/roadshows/1` 后，用 `redis-cli --scan --pattern "java-demo:*:roadshows::1"` 找到缓存键，再用 `redis-cli TTL` 加上该键查看剩余时间。查询方法上的 `@Cacheable` 按路演 ID 缓存 5 分钟。每次启动使用独立前缀，以匹配本次运行的 H2 数据。
- `--spring.profiles.active=rabbit` 使用 `127.0.0.1:5672`。发起新建路演请求，数据库提交后消息进入 `java-demo.roadshow.created`，消费时输出对应 ID。发送失败会记录日志。
- `--spring.profiles.active=jobs` 每隔 30 秒在日志输出路演总数。可加 `--demo.jobs.interval=PT5S` 缩短观察时间。
