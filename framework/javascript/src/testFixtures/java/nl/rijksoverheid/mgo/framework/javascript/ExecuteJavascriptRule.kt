package nl.rijksoverheid.mgo.framework.javascript

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.test.runTest
import org.junit.rules.ExternalResource

/**
 * JUnit [ExternalResource] rule that sets up a fully initialized [ExecuteJavascript] instance for JVM tests.
 *
 * Handles the lifecycle of the JavaScript engine by creating it and loading the required files before each test.
 *
 * Usage:
 * ```
 * @get:Rule
 * val rule = ExecuteJavascriptRule(listOf("test.js"))
 * ```
 *
 * @param javascriptFiles The JavaScript files to load into the engine, relative to the test resources folder.
 * @param dispatcher The coroutine dispatcher used to run the JavaScript engine on. Defaults to a single-threaded
 *                   context, as QuickJS is not thread-safe.
 */
class ExecuteJavascriptRule(
  val javascriptFiles: List<String>,
  dispatcher: CoroutineDispatcher = newSingleThreadContext("QuickJsThread"),
) : ExternalResource() {
  private val javascriptEngineRepository = JvmJavascriptEngineRepository(dispatcher)
  private val executeJavascript = ExecuteJavascript(javascriptEngineRepository)

  fun get() = executeJavascript

  override fun before() =
    runTest {
      javascriptEngineRepository.create()
      for (javascriptFile in javascriptFiles) {
        javascriptEngineRepository.load(javascriptFile)
      }
    }
}
