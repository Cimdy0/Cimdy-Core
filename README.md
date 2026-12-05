# Cimdy's Core — Minecraft 26.2

独立、标准的单版本 NeoForge **lib mod**：MC `26.2` / NeoForge `26.2.0.49-beta` / Java `25`。

- modId `cimdy_core`，版本 `0.1.3-26.2`，displayName `Cimdy's Core`
- 纯元数据 mod：无 `@Mod` 类、无生命周期、无内容物；FML 通过 `META-INF/neoforge.mods.toml` 识别
- 自包含：`ui-common` 的中立层类与 `ui-core-26_2` 适配器类同处一个 `src/main/java/com/cimdy/ui`，一个 jar 内全部 `com/cimdy/ui/**`

本工程与 `Cimdy-Core-1.21.1` 是两个彼此独立的顶层 Gradle 项目；旧的 `Cimdy‘s Core` 多模块工程仅作历史保留，**以这两个为准**。

## 用 IDEA 打开与构建

1. File → Open，选择本目录（`Cimdy-Core-26.2`）作为**项目根目录**，不要选父目录。
2. IDEA 识别为 Gradle 项目后，Gradle JVM 设为 JDK 25（`ms-25.0.4.1`）；编译 toolchain 同为 JDK 25，
   由 `gradle.properties` 的 `org.gradle.java.installations.paths` 指向本机 JDK，不要手改 Gradle toolchain 设置。
3. Reload All Gradle Projects → 执行 `build`（或 `compileJava` / `runData`）。
4. 全局 `E:/McModding/.gradle/gradle.properties` 不承载任何项目配置，JDK 路径只在本文件里声明。

命令行等价（无 `-P` 覆盖）：

```bash
JAVA_HOME=C:/Users/19063/.jdks/ms-25.0.4.1 \
GRADLE_USER_HOME=E:/McModding/.gradle \
gradle compileJava build runData publishToMavenLocal --no-daemon
```

## 被其他模组依赖

### 现在：mavenLocal（远程仓尚未建立）

```gradle
repositories { mavenLocal() }

dependencies {
    compileOnly('com.cimdy:cimdy-core-26.2:0.1.3-26.2') { transitive = false }
    runtimeOnly('com.cimdy:cimdy-core-26.2:0.1.3-26.2') { transitive = false }
}
```

MC 26.2 没有 legacy classpath；`compileOnly` 把 UI 类型放到 javac 路径而不进入消费端自身输出（避免 `com.cimdy.ui.**`
双导出），`runtimeOnly` 保证玩家运行时由 FML 按 mod 加载本 jar。`transitive = false` 保持离线可构建。

### 将来：JitPack（建仓 + tag `0.1.3-26.2` 后）

坐标随仓库名而定（`owner = Cimdy0`，`repo = Cimdy-Core-26.2`）：

```gradle
repositories { maven { url 'https://jitpack.io' } }

dependencies {
    implementation('com.github.Cimdy0:Cimdy-Core-26.2:0.1.3-26.2') { transitive = false }
}
```

### 将来：GitHub Packages

```gradle
repositories {
    maven {
        url 'https://maven.pkg.github.com/Cimdy0/Cimdy-Core-26.2'
        credentials {
            username = System.getenv('GITHUB_ACTOR')
            password = System.getenv('GITHUB_TOKEN')
        }
    }
}
dependencies {
    implementation('com.cimdy:cimdy-core-26.2:0.1.3-26.2') { transitive = false }
}
```

JitPack 的 JDK/命令由 `jitpack.yml` 指定（JDK 25 沙箱可用性以 JitPack 官方最新文档为准）；GitHub Packages 的
服务条款、认证方式与可见性要求以 GitHub 官方文档为准。
