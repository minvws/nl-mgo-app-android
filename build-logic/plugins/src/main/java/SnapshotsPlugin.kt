import app.cash.paparazzi.gradle.PaparazziPlugin
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType

class SnapshotsPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.configurePlugins()
        target.configureDependencies()
        target.configurePaparazziWorkarounds()
        target.configureExclusiveUnitTests()
    }

    private fun Project.configurePlugins() {
        // Paparazzi marks snapshot input `.optional()`, but that only skips the input when
        // verify is NOT in the task graph (`presentWhen(isVerifyRun)`). During verify the
        // path is set, and Gradle still requires that directory to exist on disk.
        // https://github.com/cashapp/paparazzi/issues/1692
        CreateSnapshotsDirTask.register(project)
        apply<PaparazziPlugin>()
    }

    private fun Project.configureDependencies() {
        dependencies {
            add("testImplementation", testFixtures(project(":framework:snapshots")))
        }
    }

    private fun Project.configurePaparazziWorkarounds() {
        tasks.withType<Test>().configureEach {
            // Paparazzi HTML reports crash on Gradle 9 (fixed upstream after alpha04).
            // https://github.com/cashapp/paparazzi/issues/2111
            reports.html.required.set(false)
        }
    }

    private fun Project.configureExclusiveUnitTests() {
        val exclusiveTests =
            rootProject.gradle.sharedServices.registerIfAbsent(
                "exclusivePaparazziUnitTests",
                ExclusiveUnitTestService::class.java,
            ) {
                maxParallelUsages.set(1)
            }
        tasks.withType<Test>().configureEach {
            usesService(exclusiveTests)
        }
    }
}
