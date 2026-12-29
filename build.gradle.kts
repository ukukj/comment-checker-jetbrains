import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    id("org.jetbrains.kotlin.jvm") version "2.3.21"
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "io.github.ukukj"
version = "1.0.3"

val sinceIdeVersion = "2025.1"
val buildIdeVersion = "2025.1.7.2"
val buildPythonVersion = "251.29188.72"
val onRecentIde = providers.gradleProperty("recentIde").isPresent

// -PrecentIde 는 설치된 IDE 를 그대로 빌드 대상으로. 버전 불일치 없고 IDE 를 따로 내려받지 않음
val localIde = providers.gradleProperty("localIde").orElse("/Applications/IntelliJ IDEA.app")

// Python 플러그인은 IntelliJ 기본 탑재가 아니라 마켓에서 설치한 것을 그대로 씀. 컴파일·테스트에만 필요
val pythonPlugin = providers.gradleProperty("pythonPlugin")
    .orElse("${System.getProperty("user.home")}/Library/Application Support/JetBrains/IntelliJIdea2026.1/plugins/python-ce")

// 설치본이 없는 곳(CI)은 같은 버전을 내려받음. 설치한 IDE 를 올리면 두 버전도 같이 올릴 것
val recentIdeVersion = "2026.1"
val recentPythonVersion = "261.22158.277"
// -P 로 경로를 주면 없어도 내려받지 않고 실패하도록
val useLocalIde = providers.gradleProperty("localIde").isPresent || file(localIde.get()).isDirectory
val useLocalPython = providers.gradleProperty("pythonPlugin").isPresent || file(pythonPlugin.get()).isDirectory

val userPlugins = "${System.getProperty("user.home")}/Library/Application Support/JetBrains/IntelliJIdea2026.1/plugins"
val goPlugin = providers.gradleProperty("goPlugin").orElse("$userPlugins/go-plugin")
val goTemplatePlugin = providers.gradleProperty("goTemplatePlugin").orElse("$userPlugins/go-template")
// Go 플러그인은 유료판에서 직접 설치한 2026.1 용이라 -PrecentIde 에서만 넣음. 없으면 Go 테스트를 통째로 뺌(통과로 세지 않도록)
val hasGo = onRecentIde && file(goPlugin.get()).isDirectory && file(goTemplatePlugin.get()).isDirectory

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        if (onRecentIde) {
            if (useLocalIde) local(localIde) else intellijIdea(recentIdeVersion)
            if (useLocalPython) localPlugin(pythonPlugin) else plugin("PythonCore", recentPythonVersion)
        } else {
            intellijIdeaUltimate(buildIdeVersion)
            plugin("PythonCore", buildPythonVersion)
        }
        bundledPlugin("com.intellij.java")
        bundledPlugin("org.jetbrains.kotlin")
        // 테스트 전용. 본 코드에서 이 플러그인들의 클래스를 참조하지 못하도록 컴파일 대상에서 뺌
        testBundledPlugin("JavaScript")
        testBundledPlugin("org.jetbrains.plugins.yaml")
        testBundledPlugin("org.intellij.groovy")
        testBundledPlugin("org.jetbrains.plugins.textmate")
        if (hasGo) {
            testLocalPlugin(goTemplatePlugin)
            testLocalPlugin(goPlugin)
        }
        testFramework(TestFrameworkType.Platform)
    }
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.opentest4j:opentest4j:1.3.0")
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        // IDE 에 들어 있는 stdlib 보다 새 API 를 쓰지 않도록
        apiVersion.set(KotlinVersion.KOTLIN_2_1)
        languageVersion.set(KotlinVersion.KOTLIN_2_1)
    }
}

intellijPlatform {
    buildSearchableOptions = false
    instrumentCode = false
    // 마켓플레이스 심사와 같은 검사
    pluginVerification {
        ides {
            create(IntelliJPlatformType.IntellijIdeaUltimate, sinceIdeVersion)
            if (useLocalIde) local(localIde) else create(IntelliJPlatformType.IntellijIdea, recentIdeVersion)
            // -PverifyPyCharm 을 줄 때만. Java·Kotlin 없는 IDE 에서 로드되는지 확인용 (PyCharm 을 내려받음)
            if (providers.gradleProperty("verifyPyCharm").isPresent) {
                create(IntelliJPlatformType.PyCharm, sinceIdeVersion)
                create(IntelliJPlatformType.PyCharm, recentIdeVersion)
            }
        }
    }
    pluginConfiguration {
        ideaVersion {
            sinceBuild = sinceIdeVersion.split(".").let { (year, release) -> year.takeLast(2) + release }
            // 상한을 두지 않음. IDE 업데이트 때 꺼지지 않는 대신 API 가 바뀌면 오류로 드러나니 새 메이저마다 검증기를 돌릴 것
            untilBuild = provider { null }
        }
        changeNotes = """
            <b>1.0.3</b>
            <ul>
              <li>Works with JetBrains IDEs 2025.1 and later. Previous versions required 2026.1.</li>
            </ul>
            <b>1.0.2</b>
            <ul>
              <li>The description now says that comments are checked in every language with an installed language plugin.
                  This was already the case; the old description read as if only the listed languages were supported.</li>
            </ul>
            <b>1.0.1</b>
            <ul>
              <li>Plugin description in English only. The Korean description is in README.ko.md on GitHub.</li>
              <li>The description now says that build scripts, CI workflows and config files are checked too.</li>
            </ul>
            <b>1.0.0</b>
            <ul>
              <li>First public release.</li>
              <li>Comments tab in the Commit tool window: comments on changed lines, grouped by file, class and method,
                  with added, modified and deleted marks.</li>
              <li>Dedicated rules for Java, Kotlin and Python. Other languages use the editor breadcrumbs
                  (verified on JavaScript, TypeScript and Go).</li>
              <li>Files whose language plugin is not installed are listed as not checked.</li>
              <li>English and Korean UI.</li>
            </ul>
        """.trimIndent()
    }
    // 마켓에 올릴 때만 씀. 값은 환경 변수로만 넘기고 저장소에 두지 않음
    signing {
        certificateChain = providers.environmentVariable("CERTIFICATE_CHAIN")
        privateKey = providers.environmentVariable("PRIVATE_KEY")
        password = providers.environmentVariable("PRIVATE_KEY_PASSWORD")
    }
    publishing {
        token = providers.environmentVariable("PUBLISH_TOKEN")
    }
}

tasks.test {
    systemProperty("idea.kotlin.plugin.use.k2", "true")
    // PanelSnapshotTest 는 검증이 아니라 화면 그리기라 -PsnapshotRepo 를 줄 때만 돌림
    for (name in listOf("repo", "base", "out", "size", "scale")) {
        val value = providers.gradleProperty("snapshot${name.replaceFirstChar(Char::uppercase)}").getOrElse("")
        systemProperty("commentchecker.snapshot.$name", value)
    }
    if (!providers.gradleProperty("snapshotRepo").isPresent) {
        exclude("**/PanelSnapshotTest*")
    }
    if (!hasGo) {
        exclude("**/GoLanguageTest*")
    }
}

if (onRecentIde) {
    gradle.taskGraph.whenReady {
        if (hasTask(":buildPlugin")) {
            throw GradleException("-PrecentIde compiles against a newer IDE than since-build. Build the plugin zip without it.")
        }
    }
}
