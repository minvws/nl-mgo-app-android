package nl.rijksoverheid.mgo.data.interoplab

import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import org.junit.Assert
import org.junit.Test
import kotlin.text.get

class InteroplabAccessTokenTest {
  private val keyValueStorage = MemoryMgoKeyValueStorage()
  private val usecase = InteroplabAccessToken(keyValueStorage = keyValueStorage)

  @Test
  fun testGet() {
    // Given: Access token is saved
    usecase.save(accessToken = "123")

    // When: Getting access token
    val accessToken = usecase.get()

    // Then: Access token is returned
    Assert.assertEquals("123", accessToken)
  }

  @Test(expected = IllegalArgumentException::class)
  fun testGetNull() {
    // Given: No access token is saved

    // When: Getting access token
    usecase.get()
  }

  // Then: Exception is thrown
}
