import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.ProjectLayout
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.TaskProvider
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.property
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import javax.inject.Inject

/**
 * Paparazzi still requires `src/test/snapshots` to exist when verify runs, even with
 * `.optional()` on the task input (2.0.0-alpha05). See:
 * https://github.com/cashapp/paparazzi/issues/1692
 * https://github.com/cashapp/paparazzi/issues/1980
 */
@CacheableTask
abstract class CreateSnapshotsDirTask
  @Inject
  constructor(
    private val layout: ProjectLayout,
    objects: ObjectFactory,
  ) : DefaultTask() {
    @Input
    val snapshotPath: Property<String> = objects.property<String>().convention("src/test/snapshots")

    @OutputDirectory
    val snapshotDir: RegularFileProperty =
      objects.fileProperty().convention {
        layout.projectDirectory.file(snapshotPath.get()).asFile
      }

    @TaskAction
    fun run() {
      snapshotDir.get().asFile.mkdirs()
    }

    companion object {
      const val NAME = "createSnapshotsDirTask"

      fun register(project: Project) {
        val createSnapshotsDirTask: TaskProvider<CreateSnapshotsDirTask> =
          project.tasks.register<CreateSnapshotsDirTask>(NAME)

        project.tasks.withType<Test>().configureEach {
          inputs.files(createSnapshotsDirTask)
        }
      }
    }
  }
