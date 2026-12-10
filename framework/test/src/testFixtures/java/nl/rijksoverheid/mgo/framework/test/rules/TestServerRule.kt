package nl.rijksoverheid.mgo.framework.test.rules

import nl.rijksoverheid.mgo.framework.test.ForceOkHttpJvmPlatform
import nl.rijksoverheid.mgo.framework.test.TestServer
import org.junit.rules.ExternalResource

/**
 * JUnit rule to spin up a mock test server that intercepts traffic executed through OkHttp.
 */
class TestServerRule : ExternalResource() {
  val testServer: TestServer = TestServer()

  public override fun before() {
    ForceOkHttpJvmPlatform.install()
    testServer.start()
  }

  public override fun after() {
    testServer.stop()
  }
}
