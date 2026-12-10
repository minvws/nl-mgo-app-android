package nl.rijksoverheid.mgo.feature.dashboard.healthCategory

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.data.fhir.TEST_FHIR_RESPONSE_SERVER_ERROR
import nl.rijksoverheid.mgo.data.fhir.TEST_FHIR_RESPONSE_SUCCESS
import nl.rijksoverheid.mgo.data.fhir.TEST_FHIR_RESPONSE_USER_ERROR
import nl.rijksoverheid.mgo.data.healthCategories.models.TEST_HEALTH_CATEGORY_MEDICATION
import nl.rijksoverheid.mgo.feature.dashboard.healthCategory.listItemGroup.ListItemsGroup
import nl.rijksoverheid.mgo.feature.dashboard.healthCategory.listItemGroup.ListItemsGroupedByDateMapper
import nl.rijksoverheid.mgo.feature.dashboard.healthCategory.listItemGroup.ListItemsGroupedBySubcategoryMapper
import nl.rijksoverheid.mgo.feature.dashboard.healthCategory.type.HealthCategoryScreenType
import org.junit.Assert.assertEquals
import org.junit.Test

internal class ListItemsStateMapperTest {
  private val groupedBySubcategoryMapper = mockk<ListItemsGroupedBySubcategoryMapper>(relaxed = true)
  private val groupedByDateMapper = mockk<ListItemsGroupedByDateMapper>(relaxed = true)
  private val mapper = ListItemsStateMapper(groupedBySubcategoryMapper = groupedBySubcategoryMapper, groupedByDateMapper = groupedByDateMapper)

  @Test
  fun testHasUserError() =
    runTest {
      // Given: user error
      val responses = listOf(TEST_FHIR_RESPONSE_USER_ERROR)

      // When: Calling invoke
      val listItemsState =
        mapper.invoke(
          responses = responses,
          mgoResources = listOf(),
          category = TEST_HEALTH_CATEGORY_MEDICATION,
          type = HealthCategoryScreenType.SUBCATEGORY,
        )

      // Then: List items state is returned
      assertEquals(HealthCategoryScreenViewState.ListItemsState.Error.UserError, listItemsState)
    }

  @Test
  fun testHasServerError() =
    runTest {
      // Given: user error
      val responses =
        listOf(TEST_FHIR_RESPONSE_SERVER_ERROR)

      // When: Calling invoke
      val listItemsState =
        mapper.invoke(
          responses = responses,
          mgoResources = listOf(),
          category = TEST_HEALTH_CATEGORY_MEDICATION,
          type = HealthCategoryScreenType.SUBCATEGORY,
        )

      // Then: List items state is returned
      assertEquals(HealthCategoryScreenViewState.ListItemsState.Error.ServerError, listItemsState)
    }

  @Test
  fun testHasMultipleErrors() =
    runTest {
      // Given: user error
      val responses =
        listOf(TEST_FHIR_RESPONSE_SERVER_ERROR, TEST_FHIR_RESPONSE_USER_ERROR)

      // When: Calling invoke
      val listItemsState =
        mapper.invoke(
          responses = responses,
          mgoResources = listOf(),
          category = TEST_HEALTH_CATEGORY_MEDICATION,
          type = HealthCategoryScreenType.SUBCATEGORY,
        )

      // Then: List items state is returned
      assertEquals(HealthCategoryScreenViewState.ListItemsState.Error.UserError, listItemsState)
    }

  @Test
  fun testEmpty() =
    runTest {
      // Given: user error
      val responses =
        listOf(TEST_FHIR_RESPONSE_SUCCESS(profiles = setOf()))

      // When: Calling invoke
      val listItemsState =
        mapper.invoke(
          responses = responses,
          mgoResources = listOf(),
          category = TEST_HEALTH_CATEGORY_MEDICATION,
          type = HealthCategoryScreenType.SUBCATEGORY,
        )

      // Then: List items state is returned
      assertEquals(HealthCategoryScreenViewState.ListItemsState.NoData, listItemsState)
    }

  @Test
  fun testNoDataWhenResponseOnlyHasProfilesOfOtherCategory() =
    runTest {
      // Given: A shared endpoint that only returned data for another category
      val responses =
        listOf(TEST_FHIR_RESPONSE_SUCCESS(profiles = setOf("http://nictiz.nl/fhir/StructureDefinition/other-profile")))

      // When: Calling invoke
      val listItemsState =
        mapper.invoke(
          responses = responses,
          mgoResources = listOf(),
          category = TEST_HEALTH_CATEGORY_MEDICATION,
          type = HealthCategoryScreenType.SUBCATEGORY,
        )

      // Then: No data state is returned
      assertEquals(HealthCategoryScreenViewState.ListItemsState.NoData, listItemsState)
    }

  @Test
  fun testLoadedTypeDate() =
    runTest {
      // Given: A response that results in a list item
      val responses =
        listOf(TEST_FHIR_RESPONSE_SUCCESS(profiles = TEST_HEALTH_CATEGORY_MEDICATION.profiles.toSet()))
      val listItemGroups = listOf(ListItemsGroup(heading = "heading", items = listOf(TEST_LIST_ITEM_1)))
      coEvery { groupedByDateMapper.invoke(any()) } returns listItemGroups

      // When: Calling invoke
      val listItemsState =
        mapper.invoke(
          responses = responses,
          mgoResources = listOf(),
          category = TEST_HEALTH_CATEGORY_MEDICATION,
          type = HealthCategoryScreenType.DATE,
        )

      // Then: Date mapper is called
      coVerify(exactly = 1) { groupedByDateMapper.invoke(any()) }

      // Then: List items state is returned
      assertEquals(HealthCategoryScreenViewState.ListItemsState.Loaded(listItemGroups), listItemsState)
    }

  @Test
  fun testLoadedTypeSubcategory() =
    runTest {
      // Given: A response that results in a list item
      val responses =
        listOf(TEST_FHIR_RESPONSE_SUCCESS(profiles = TEST_HEALTH_CATEGORY_MEDICATION.profiles.toSet()))
      val listItemGroups = listOf(ListItemsGroup(heading = "heading", items = listOf(TEST_LIST_ITEM_1)))
      coEvery { groupedBySubcategoryMapper.invoke(any(), any()) } returns listItemGroups

      // When: Calling invoke
      val listItemsState =
        mapper.invoke(
          responses = responses,
          mgoResources = listOf(),
          category = TEST_HEALTH_CATEGORY_MEDICATION,
          type = HealthCategoryScreenType.SUBCATEGORY,
        )

      // Then: Date mapper is called
      coVerify(exactly = 1) { groupedBySubcategoryMapper.invoke(any(), any()) }

      // Then: List items state is returned
      assertEquals(HealthCategoryScreenViewState.ListItemsState.Loaded(listItemGroups), listItemsState)
    }

  @Test
  fun testNoDataWhenResponseHasNoListItemsTypeDate() =
    runTest {
      // Given: A response with entries, but none of them result in a list item
      val responses =
        listOf(TEST_FHIR_RESPONSE_SUCCESS(profiles = TEST_HEALTH_CATEGORY_MEDICATION.profiles.toSet()))
      coEvery { groupedByDateMapper.invoke(any()) } returns listOf()

      // When: Calling invoke
      val listItemsState =
        mapper.invoke(
          responses = responses,
          mgoResources = listOf(),
          category = TEST_HEALTH_CATEGORY_MEDICATION,
          type = HealthCategoryScreenType.DATE,
        )

      // Then: No data state is returned
      assertEquals(HealthCategoryScreenViewState.ListItemsState.NoData, listItemsState)
    }

  @Test
  fun testNoDataWhenResponseHasNoListItemsTypeSubcategory() =
    runTest {
      // Given: A response with entries, but every subcategory is empty
      val responses =
        listOf(TEST_FHIR_RESPONSE_SUCCESS(profiles = TEST_HEALTH_CATEGORY_MEDICATION.profiles.toSet()))
      coEvery { groupedBySubcategoryMapper.invoke(any(), any()) } returns
        listOf(ListItemsGroup(heading = "heading", items = listOf()))

      // When: Calling invoke
      val listItemsState =
        mapper.invoke(
          responses = responses,
          mgoResources = listOf(),
          category = TEST_HEALTH_CATEGORY_MEDICATION,
          type = HealthCategoryScreenType.SUBCATEGORY,
        )

      // Then: No data state is returned
      assertEquals(HealthCategoryScreenViewState.ListItemsState.NoData, listItemsState)
    }
}
