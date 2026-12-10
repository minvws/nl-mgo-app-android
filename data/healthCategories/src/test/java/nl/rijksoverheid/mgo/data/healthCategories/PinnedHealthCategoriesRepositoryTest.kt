package nl.rijksoverheid.mgo.data.healthCategories

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class PinnedHealthCategoriesRepositoryTest {
  private val keyValueStorage = MemoryMgoKeyValueStorage()
  private val repository = PinnedHealthCategoriesRepository(keyValueStorage)

  @Before
  fun setup() {
    keyValueStorage.deleteAll()
  }

  @Test
  fun testGetPinned() =
    runTest {
      // Given: Pinned categories are stored
      repository.store(listOf("1", "2", "3"))

      // When: Observing pinned categories
      repository.observe().test {
        // Then: Pinned categories are emitted
        assertEquals(listOf("1", "2", "3"), awaitItem())
      }
    }

  @Test
  fun testGetPinnedEmpty() =
    runTest {
      // Given: No pinned categories are stored
      repository.store(listOf())

      // When: Observing pinned categories
      repository.observe().test {
        // Then: An empty list is emitted
        assertEquals(0, awaitItem().size)
      }
    }
}
