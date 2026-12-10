package nl.rijksoverheid.mgo.component.fhir

import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.data.healthCategories.GetEndpointsForHealthCategory
import nl.rijksoverheid.mgo.data.healthCategories.JvmGetDataSetsFromDisk
import nl.rijksoverheid.mgo.data.healthCategories.models.TEST_HEALTH_CATEGORY_ALLERGIES
import nl.rijksoverheid.mgo.data.healthCategories.models.TEST_HEALTH_CATEGORY_PROBLEMS
import org.junit.Assert.assertEquals
import org.junit.Test

class GetRequestsTest {
  private val getDataSetFromDisk = JvmGetDataSetsFromDisk()
  private val getEndpointsForHealthCategory = GetEndpointsForHealthCategory(getDataSetFromDisk)
  private val getRequests = GetRequests(getEndpointsForHealthCategory)

  @Test
  fun testInvoke() =
    runTest {
      // Given: Two organizations
      val organizations =
        listOf(
          TEST_MGO_ORGANIZATION.copy(id = "1"),
          TEST_MGO_ORGANIZATION.copy(id = "2"),
        )

      // Given: Two categories
      val categories =
        listOf(
          TEST_HEALTH_CATEGORY_PROBLEMS,
          TEST_HEALTH_CATEGORY_ALLERGIES,
        )

      // When: Calling invoke
      val requests = getRequests(organizations = organizations, categories = categories)

      // Then: Each unique path is requested once per organization
      assertEquals(4, requests.size)
      assertEquals(setOf("1", "2"), requests.map { it.organizationId }.toSet())
    }
}
