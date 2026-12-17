// Top-level build file where you can add configuration options common to all sub-projects/modules.
buildscript {
    repositories {
        google()
    }
    dependencies {
        /*
         * Overrides the D8/R8 that AGP 8.10.1 bundles (8.10.9). Gradle's conflict
         * resolution picks the higher version, so this is the whole mechanism.
         *
         * 8.10.x miscompiles `NowPlayingScreen`, which is large enough — 36
         * parameters, ~5,500 dex instructions, registers past v287 — to hit a
         * register-allocation bug in debug-mode dexing. Resolving phis at one of
         * the join points emits `const/16 v29, #int 48` over the register already
         * holding the `MeshPalette` from `rememberArtworkColors`, and the
         * `MeshGradientBackground` call downstream then reads it back as a
         * reference:
         *
         *   [0x116d] copy-reference v16<-v29 type=PositiveByteConstant
         *
         * ART's verifier rejects the whole class for that, so the dev build died
         * with a VerifyError the moment the player composed. The JVM bytecode
         * kotlinc produces is valid — the fault is entirely in the dex lowering,
         * and it is fixed as of 8.11.32. 8.13.x is the newest 8.x line, and also
         * the first to read Kotlin 2.3 @Metadata: 8.10.9 caps out at 2.2.0 and
         * warns "malformed kotlin.Metadata" on every class this project compiles.
         *
         * Only debug dexing is affected — release-mode allocation keeps the
         * palette in place, which is why prod builds were fine and only dev
         * crashed. Removable once AGP itself bundles something past 8.11.32.
         */
        classpath("com.android.tools:r8:8.13.23")
    }
}
plugins {
    id("com.android.application") version "8.10.1" apply false
    id("com.android.library") version "8.10.1" apply false
    id("org.jetbrains.kotlin.android") version "2.3.20" apply false
    id("org.jetbrains.kotlin.multiplatform") version "2.3.20" apply false
    id("org.jetbrains.kotlin.jvm") version "2.3.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.20" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.3.20" apply false
    id("org.jetbrains.compose") version "1.10.3" apply false
}

/*
 * Compose compiler reports, for finding unstable parameters and composables
 * that cannot skip. Off by default — they slow the compile and are only read by
 * hand — and switched on for one build with
 *
 *   ./gradlew :app:compileDevReleaseKotlin -Pauris.composeReports=true
 *
 * which writes `<module>/build/compose_compiler/` (the `*-composables.txt`,
 * `*-classes.txt` and `*-module.json` metrics).
 */
subprojects {
    plugins.withId("org.jetbrains.kotlin.plugin.compose") {
        extensions.configure<org.jetbrains.kotlin.compose.compiler.gradle.ComposeCompilerGradlePluginExtension> {
            // See the file for which types it declares stable and why.
            stabilityConfigurationFiles.add(rootProject.layout.projectDirectory.file("compose_stability.conf"))
            if (providers.gradleProperty("auris.composeReports").orNull == "true") {
                reportsDestination.set(layout.buildDirectory.dir("compose_compiler"))
                metricsDestination.set(layout.buildDirectory.dir("compose_compiler"))
            }
        }
    }
}

/*
 * Read metadata newer than this compiler, on every Kotlin compile in the project.
 *
 * The flag was set in each module's own `kotlin { compilerOptions }` block and the build
 * still failed with "Module was compiled with an incompatible version of Kotlin ... 2.3.0,
 * expected 2.1.0" — an expectation of 2.1 that nothing in this project declares, since
 * every Kotlin plugin here is 2.3.20. So some task is compiling without the module blocks
 * reaching it, and this applies the flag to all of them regardless of how they are
 * configured.
 *
 * The libraries are newer than the compiler on purpose — ktor 3.5.2 and innertubex 0.7.0
 * carry 2.3 and 2.4 metadata — and their code is read, not generated, so the version
 * check is the only thing standing in the way.
 */
subprojects {
    tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
        compilerOptions {
            freeCompilerArgs.add("-Xskip-metadata-version-check")
        }
    }

    /*
     * And every other Kotlin compile, matched by name, after the project has been evaluated.
     *
     * KotlinCompile above is the plain JVM task. A Kotlin Multiplatform target's Android
     * compilation — sharedUi's compileReleaseKotlinAndroid, the one that fails — is a different
     * task type, and hooks on the target block, the extension block and the base task type have
     * all been tried and none reached it. Configuring before evaluation was the problem: the
     * task does not exist yet when those blocks run.
     *
     * Matching by name is blunt. It is also the only thing left that cannot miss.
     */
    afterEvaluate {
        tasks.configureEach {
            if (name.startsWith("compile") && name.contains("Kotlin")) {
                (this as? org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>)?.let { task ->
                    task.compilerOptions.freeCompilerArgs.add("-Xskip-metadata-version-check")
                }
            }
        }
    }
}
