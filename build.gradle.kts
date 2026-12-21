import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsPlugin
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsPlugin.Companion.kotlinNodeJsEnvSpec
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnPlugin
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnRootExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id(libs.plugins.kotlin.multiplatform.get().pluginId) apply false
    id(libs.plugins.kotlin.jvm.get().pluginId) apply false
    alias(libs.plugins.google.ksp) apply false
}

allprojects {
    repositories {
        mavenCentral()
        maven("https://central.sonatype.com/repository/maven-snapshots/")
        mavenLocal()
    }

    // We use a fixed NodeJS LTS version, the same major version as in the GitHub workflows.
    // Have a look at https://nodejs.org/en/about/previous-releases for the available node
    // versions.
    // NodeJS v24 is supported until April 2028.
    plugins.withType<NodeJsPlugin> {
        kotlinNodeJsEnvSpec.apply {
            version = "24.24.0"
            download = true
        }
    }
}

// The Kotlin Gradle plugin generates `kotlin-js-store/yarn.lock` and pins some of the JS
// tooling (webpack, webpack-dev-server, karma, mocha) itself. These resolutions lift
// transitive dependencies of this tooling to versions without known vulnerabilities
// (GitHub Dependabot alerts), as long as the Kotlin version in use does not bring them.
// After changing them, regenerate the lock file: delete `kotlin-js-store/yarn.lock` and
// run `./gradlew kotlinUpgradeYarnLock`.
// Check each entry on every Kotlin upgrade and drop it once KGP brings a fixed version.
plugins.withType<YarnPlugin> {
    the<YarnRootExtension>().apply {
        // pinned by KGP
        resolution("webpack", "^5.104.1")
        resolution("webpack-dev-server", "^5.2.6")
        // mocha
        resolution("diff", "^8.0.3")
        resolution("serialize-javascript", "^7.0.5")
        // mocha and karma-webpack use the API of glob 9+ (`sync`, `hasMagic`) and the named
        // export of minimatch 9+. karma (Kotlin fork) and rimraf 3 still need glob 7 and
        // minimatch 3, so the resolutions are restricted to the packages below. glob 7 has no
        // fixed release for GHSA-c6wh-w8c3-cv3g; karma-webpack shares the `glob@^7.1.3` entry
        // with rimraf, which a nested resolution cannot split.
        resolution("**/mocha/glob", "^14.0.6")
        resolution("**/mocha/minimatch", "^11.0.8")
        resolution("**/karma-webpack/minimatch", "^11.0.8")
        // webpack-dev-server -> sockjs; uuid 11 is the last major with a CommonJS build
        resolution("uuid", "^11.1.1")
        resolution("websocket-driver", "^0.8.2")
    }
}

subprojects {
    group = "de.haukesomm.sokoban"
    version = "DEVELOPMENT-SNAPSHOT"

    tasks.withType<KotlinCompile> {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_21
        }
    }
}
