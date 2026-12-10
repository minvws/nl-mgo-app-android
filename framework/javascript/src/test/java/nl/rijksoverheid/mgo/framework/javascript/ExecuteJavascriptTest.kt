package nl.rijksoverheid.mgo.framework.javascript

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ExecuteJavascriptTest {
  @get:Rule
  val executeJavascriptRule = ExecuteJavascriptRule(listOf("test.js"))

  @Test
  fun testExecuteJavascript() =
    runTest {
      val output = executeJavascriptRule.get().invoke("TestApi", "merge", listOf("Hello", "World"))
      assertEquals("Hello World", output)
    }
}
