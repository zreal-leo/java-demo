# Java 路演练习

用同一条路演业务跑一遍 Java 项目的开发流程。项目使用 JDK 27、Spring Boot、MyBatis、H2 和 Maven。单模块用包组织分层，`articlecenter` 和 `livecenter` 里的 `web`、`service`、`dao` 模块可以按同样的职责去找。

按[学习路线](LEARNING.md)从启动、读接口练到改需求和验证交付。想了解技术概念，查[技术导读](TECHNOLOGY.md)。想知道某个文件做什么，查[项目文件说明](PROJECT_FILES.md)。

## 1. 启动并发请求

准备 JDK 27，确认 `java -version` 和 Maven Wrapper 的 `-v` 显示的是同一个版本。macOS 上在项目根目录运行以下命令，Windows PowerShell 上把 `sh ./mvnw` 换成 `.\mvnw.cmd`。

```sh
sh ./mvnw spring-boot:run
```

服务地址是 `http://127.0.0.1:8087`。用 [requests.http](requests.http) 发列表和新建请求。H2 在启动时载入两条样例数据，重启后数据重置。列表也可以直接在浏览器打开 `http://127.0.0.1:8087/api/roadshows?keyword=java`。

## 2. 调试一条列表请求

在 IDE 中打开根目录的 `pom.xml`，用 JDK 27 调试 [JavaDemoApplication](src/main/java/dev/javademo/JavaDemoApplication.java)。首次配置和 IDEA 运行方式见 [IDE.md](IDE.md)。如果终端还在运行服务，先停止它。给 Controller 和 Service 的 `list` 方法打断点，再发一次列表请求。

| 位置 | 看什么 |
| --- | --- |
| [Controller](src/main/java/dev/javademo/web/RoadshowController.java) | Query 参数怎么进入 Java，页码和每页大小在哪里校验。 |
| [Service](src/main/java/dev/javademo/service/RoadshowService.java) | 页码怎么变成 SQL 的 `offset`，创建时两次写入如何一起提交或回滚。 |
| [Mapper XML](src/main/resources/mapper/RoadshowMapper.xml) | Java 接口和 SQL 的对应关系，查询列表和计算 `total` 为什么共用筛选条件。 |
| [集成测试](src/test/java/dev/javademo/web/RoadshowIntegrationTest.java) | 怎么断言 HTTP 状态、响应 JSON，以及写入失败后的数据库状态。 |

## 3. 用 AI 协作做一个改动

给列表加一个可选的 `organizerCode` 筛选。让 AI 先指出 Controller、Service 和 Mapper 要动的位置，再补实现和测试。验收时对照以下结果。

- 省略 `organizerCode` 时，原有列表和关键词筛选行为照旧。
- 只传 `organizerCode=frontend` 时，返回 `Frontend Architecture`，`total` 为 1。
- 同时传 `organizerCode=engineering&keyword=frontend` 时，返回空列表，`total` 为 0。

```sh
sh ./mvnw test
sh ./mvnw clean verify
java -jar target/java-demo-1.0.0-SNAPSHOT.jar
```

日常改完先跑 `test`。交付前用 `clean verify` 从干净状态编译、测试并打包。停止开发进程后启动 JAR，再用请求样例做一次回归。
