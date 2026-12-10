import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters

/**
 * Limits concurrent Paparazzi/unit-test JVMs. Layoutlib + QuickJS are heavy; running many
 * modules' testDebugUnitTest tasks in parallel under Gradle parallel mode can starve or
 * deadlock JS-backed tests (seen as UncompletedCoroutinesError after 60s).
 */
abstract class ExclusiveUnitTestService : BuildService<BuildServiceParameters.None>
