# IDE 使用说明

在 IntelliJ IDEA 中打开项目根目录的 `pom.xml`，用 JDK 27 运行和调试。终端运行方式见 [README](README.md)。

## 1. 配置项目 SDK

IDEA 提示「未定义项目 SDK」（Project SDK is not defined）通常有两个原因：

- `.idea/misc.xml` 里没有记录项目 SDK；
- 项目要求的 JDK 27 由 Homebrew 以 keg-only 方式安装在 `/opt/homebrew/opt/openjdk@27/libexec/openjdk.jdk/Contents/Home`，不在 macOS 标准目录 `/Library/Java/JavaVirtualMachines`，IDEA 不会自动发现。

配置步骤：

1. 按 `⌘;` 打开 Project Structure（或 File → Project Structure）。
2. 左侧 **Project**，在 **SDK** 下拉框选择 **Add SDK → JDK…**。
3. 选择 JDK home 目录：

   ```text
   /opt/homebrew/opt/openjdk@27/libexec/openjdk.jdk/Contents/Home
   ```

4. **Language level** 选 **SDK default**（应显示 27），点击 **Apply**。
5. 左侧 **Modules → java-demo → Dependencies**，确认 **Module SDK** 为 **Project SDK**。
6. 按 `⌘,` 打开 Settings → Build, Execution, Deployment → Build Tools → Maven：
   - **Importing → JDK for importer** 选 JDK 27；
   - **Runner → JRE** 选 JDK 27 或 Project SDK。
7. 在 Maven 工具窗口执行 **Reload All Maven Projects**。

验证：编辑器中不再出现 SDK 提示，语言级别为 27，运行配置的 JRE 是 27。`pom.xml` 的 `maven-enforcer-plugin` 要求 JDK 27 及以上，用错版本会在 Maven 启动时失败。

可选：让系统标准和 IDEA 都能自动发现 JDK 27：

```sh
sudo ln -sfn /opt/homebrew/opt/openjdk@27/libexec/openjdk.jdk \
  /Library/Java/JavaVirtualMachines/openjdk-27.jdk
```

之后 SDK 下拉框会直接列出 `openjdk-27`，`/usr/libexec/java_home -V` 也能看到。这一步会修改系统级目录，不做不影响上面的手动配置。

> IDEA 从 Dock/Finder 启动时不会读取 `~/.zshrc`，所以终端里 `export JAVA_HOME` 对 IDEA 不生效；IDEA 使用 Project SDK。终端运行 Maven 时仍使用 `~/.zshrc` 里的 `JAVA_HOME`。

## 2. 运行按钮与 `mvnw spring-boot:run` 的区别

`JavaDemoApplication.java` 的 `main` 方法旁或编辑器顶部的绿色 ▶ 会创建/使用一个 Application（Ultimate 带 Spring 插件时为 Spring Boot）运行配置：

1. IDEA 增量编译源码到 `target/classes` 并复制 `resources`；
2. 用 Project SDK 启动 JVM；
3. 直接执行 `dev.javademo.JavaDemoApplication` 的 `main`。

旁边的 🐞 图标用同一配置以调试模式启动，可以直接打断点。它不经过 Maven。

| 维度 | IDEA ▶ 按钮 | `sh ./mvnw spring-boot:run` |
| --- | --- | --- |
| 入口 | 直接运行 `main()` | 执行 Maven 生命周期，再由 `spring-boot-maven-plugin` fork JVM |
| JDK | Project SDK（IDEA 中配置的 27） | 环境变量 `JAVA_HOME`（`~/.zshrc` 中为 27） |
| 编译 | IDEA 增量编译 | `maven-compiler-plugin` |
| enforcer 检查 | 不执行 | 执行 `pom.xml` 的 `requireJavaVersion` |
| Maven 插件/打包/测试 | 不执行 | 执行到 `test-compile` 及绑定的插件 |
| 调试 | 一键 Debug、断点 | 需手动加 JDWP 参数或配远程调试 |
| 参数 | 运行配置的 Program arguments / VM options | `-Dspring-boot.run.arguments=...` / `-Dspring-boot.run.jvmArguments=...` |
| 修改 `pom.xml` 后 | 需在 Maven 工具窗口 Reload | 下次执行自动生效 |
| 环境变量 | 继承 IDEA 进程，不读 `~/.zshrc` | 继承终端环境 |

注意：

- 两者都监听 `127.0.0.1:8087`，不能同时运行；调试前先停掉终端里的服务。
- ▶ 按钮跳过 enforcer、Maven 插件和打包，不能替代交付验证；交付前仍要跑 README 中的 `test`、`clean verify` 和 `java -jar`。
- 项目没有引入 `spring-boot-devtools`，改代码后两种方式都不会自动重启。
- 想让 ▶ 也交给 Maven 执行，可在 Run/Debug Configurations 新建 Maven 配置运行 `spring-boot:run`，或开启 Settings → Build Tools → Maven → Runner → **Delegate IDE build/run actions to Maven**。
