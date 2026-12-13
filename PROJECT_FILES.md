# 项目文件说明

这份清单覆盖 `main` 分支的项目文件。从前端请求进入后端时，可以按 `requests.http → RoadshowController → RoadshowService → RoadshowMapper 接口 → Mapper XML → H2` 跟一遍，再回来看响应和测试。

## 仓库根目录与构建

| 文件 | 作用 |
| --- | --- |
| [README.md](README.md) | 项目入口，说明怎么启动、发送请求、打断点和运行测试。 |
| [LEARNING.md](LEARNING.md) | 面向前端的分阶段学习路线，包含 AI 协作练习、验收用例和后续分支。 |
| [TECHNOLOGY.md](TECHNOLOGY.md) | 解释 JDK、Maven、Spring Boot、MyBatis、事务和测试等技术在 Demo 里的用途。 |
| [PROJECT_FILES.md](PROJECT_FILES.md) | 本文，按文件列出职责和源码位置。 |
| [pom.xml](pom.xml) | Maven 的项目配置，类似前端的 `package.json` 加上构建配置。这里声明项目坐标、Java 版本、应用与测试依赖，以及打包和 JDK 检查插件。 |
| [mvnw](mvnw) | macOS 和 Linux 使用的 Maven Wrapper 脚本。用 `sh ./mvnw test` 可以调用项目指定的 Maven 版本。 |
| [mvnw.cmd](mvnw.cmd) | Windows 的 Maven Wrapper 脚本。PowerShell 中用 `.\mvnw.cmd test`。 |
| [.mvn/wrapper/maven-wrapper.properties](.mvn/wrapper/maven-wrapper.properties) | 指定 Maven 和 Wrapper 的下载地址、版本及校验值。 |
| [.mvn/wrapper/maven-wrapper.jar](.mvn/wrapper/maven-wrapper.jar) | 两个 Wrapper 脚本调用的引导程序，负责准备并启动指定的 Maven。 |
| [.gitignore](.gitignore) | 让 Git 忽略构建目录 `target/`、本地 IDE 配置、日志和 `.env` 等文件。 |
| [.gitattributes](.gitattributes) | 固定 Wrapper 脚本的换行格式，`mvnw` 用 LF，`mvnw.cmd` 用 CRLF。 |
| [requests.http](requests.http) | 可手动执行的 HTTP 请求样例，包含列表、详情、创建、参数错误和查无记录。改完接口可以用它复测。 |

## 应用代码 `src/main/java/dev/javademo/`

| 文件 | 作用 |
| --- | --- |
| [JavaDemoApplication.java](src/main/java/dev/javademo/JavaDemoApplication.java) | Spring Boot 的 `main()` 入口，负责启动应用。从 IDE 调试时运行这个类。 |
| [web/RoadshowController.java](src/main/java/dev/javademo/web/RoadshowController.java) | 定义路演列表、详情和创建接口。它读取 Query、路径参数和 JSON 请求体，校验输入，再调用 Service 返回 HTTP 响应。 |
| [web/ApiExceptionHandler.java](src/main/java/dev/javademo/web/ApiExceptionHandler.java) | 把参数格式或校验错误转换成 HTTP 400，把路演不存在转换成 HTTP 404，并统一返回错误码和消息。 |
| [api/CreateRoadshowRequest.java](src/main/java/dev/javademo/api/CreateRoadshowRequest.java) | 定义创建路演的请求体 DTO（数据传输对象），并声明标题、主办方编码和开始时间的校验规则。 |
| [service/RoadshowService.java](src/main/java/dev/javademo/service/RoadshowService.java) | 处理关键词、分页和路演创建。它调用 Mapper 查询数据，并把创建路演与写审计记录放在同一个事务里。 |
| [service/RoadshowNotFoundException.java](src/main/java/dev/javademo/service/RoadshowNotFoundException.java) | Service 查不到指定路演时抛出的业务异常，消息中包含路演 ID。 |
| [dao/RoadshowMapper.java](src/main/java/dev/javademo/dao/RoadshowMapper.java) | MyBatis 的数据访问接口。Service 调用这里声明的查详情、查列表、计数和写入方法，具体 SQL 在同名 XML 中。 |
| [model/Roadshow.java](src/main/java/dev/javademo/model/Roadshow.java) | 表示一条路演的 Java 对象，承接数据库查询结果，也用于接口响应中的路演数据。插入后由 MyBatis 回填主键。 |
| [common/ApiResult.java](src/main/java/dev/javademo/common/ApiResult.java) | 定义统一的响应结构 `code`、`message`、`data`，供 Controller 和异常处理器使用。 |
| [common/PageResult.java](src/main/java/dev/javademo/common/PageResult.java) | 定义分页数据结构 `items`、`total`、`page`、`size`。其中 `total` 是符合条件的记录总数。 |

## 运行配置和 SQL `src/main/resources/`

| 文件 | 作用 |
| --- | --- |
| [application.yml](src/main/resources/application.yml) | 配置 HTTP 监听地址和端口、H2 内存数据库连接，以及 MyBatis 去哪里加载 Mapper XML。 |
| [schema.sql](src/main/resources/schema.sql) | 启动时创建路演表 `roadshow` 和审计表 `roadshow_audit`，声明主键、外键和字段约束。 |
| [data.sql](src/main/resources/data.sql) | 建表后插入两条样例路演。服务重启时，H2 内存数据库用这份数据重新初始化。 |
| [mapper/RoadshowMapper.xml](src/main/resources/mapper/RoadshowMapper.xml) | 定义 Mapper 方法对应的 SQL 和列到 Java 字段的映射。改列表筛选时，在这里核对查询与计数是否共用同一套条件。 |

## 测试 `src/test/java/`

| 文件 | 作用 |
| --- | --- |
| [RoadshowIntegrationTest.java](src/test/java/dev/javademo/web/RoadshowIntegrationTest.java) | 用 Spring Boot、MockMvc 和 H2 验证查询、创建与审计记录、400 和 404 响应，以及审计写入失败时的回滚。 |

运行 Maven 后，`target/` 会保存编译结果、JAR 和测试报告。切换过多模块分支后，各个 `demo-*` 目录里也可能留有上次构建的 `target/`，这些产物由 Git 忽略。
