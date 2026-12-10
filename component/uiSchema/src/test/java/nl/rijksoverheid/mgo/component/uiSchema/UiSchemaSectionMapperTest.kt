package nl.rijksoverheid.mgo.component.uiSchema

import nl.rijksoverheid.mgo.data.hcimParser.mgoResource.MgoResource
import nl.rijksoverheid.mgo.data.hcimParser.mgoResource.MgoResourceStore
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.DetailsLink
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.DicomViewer
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.DisplayValue
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.DownloadBinary
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.DownloadLink
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.EmptyValue
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.HealthUiGroup
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.HealthUiSchema
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.HealthUiSubGroup
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.MultipleValues
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.ReferenceLink
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.ReferenceValue
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.SingleValue
import org.hamcrest.CoreMatchers.instanceOf
import org.hamcrest.MatcherAssert.assertThat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiSchemaSectionMapperTest {
  private val mgoResourceStore = MgoResourceStore()
  private val mapper = UISchemaSectionMapper(mgoResourceStore)

  private val UISchemaSection.rows: List<UISchemaRow>
    get() = (this as UISchemaSection.UISchemaSectionCard).rows.flatMap { it.rows }

  @Test
  fun testDownloadBinary() {
    // Given: Ui schema
    val uiSchema =
      HealthUiSchema(
        label = "Label",
        children =
          listOf(
            HealthUiGroup(
              children =
                listOf(
                  DownloadBinary(
                    id = "",
                    label = "Label",
                    reference = null,
                  ),
                  DownloadBinary(
                    id = "",
                    label = "Label",
                    reference = "Reference",
                  ),
                ),
            ),
          ),
      )

    // When: Calling map
    val sections = mapper.map(uiSchema)

    // Then: Sections are returned
    assertThat(sections[0].rows[0], instanceOf(UISchemaRow.Binary.Empty::class.java))
    assertThat(sections[0].rows[1], instanceOf(UISchemaRow.Binary.NotDownloaded.Idle::class.java))
  }

  @Test
  fun testDownloadLink() {
    // Given: Ui schema
    val uiSchema =
      HealthUiSchema(
        label = "Label",
        children =
          listOf(
            HealthUiGroup(
              children =
                listOf(
                  DownloadLink(
                    id = "",
                    label = "Label",
                  ),
                  DownloadLink(
                    id = "",
                    label = "Label",
                    url = "Url",
                  ),
                ),
            ),
          ),
      )

    // When: Calling map
    val sections = mapper.map(uiSchema)

    // Then: Sections are returned
    assertThat(sections[0].rows[0], instanceOf(UISchemaRow.Link.NotDownloaded.Idle::class.java))
  }

  @Test
  fun testMultipleValues() {
    // Given: Ui schema
    val uiSchema =
      HealthUiSchema(
        label = "Label",
        children =
          listOf(
            HealthUiGroup(
              children =
                listOf(
                  MultipleValues(
                    id = "",
                    label = "Label",
                    value = null,
                  ),
                  MultipleValues(
                    id = "",
                    label = "Label",
                    value = null,
                  ),
                ),
            ),
            HealthUiGroup(
              children =
                listOf(
                  MultipleValues(
                    id = "",
                    label = "Label",
                    value = listOf(DisplayValue(system = "http://snomed.info/sct", code = "123", display = "Display")),
                  ),
                  MultipleValues(
                    id = "",
                    label = "Label",
                    value = listOf(DisplayValue(display = null)),
                  ),
                ),
            ),
          ),
      )

    // When: Calling map
    val sections = mapper.map(uiSchema)

    // Then: Sections are returned
    assertTrue(sections[0].rows.isEmpty())
    assertThat(sections[1].rows[0], instanceOf(UISchemaRow.Static::class.java))
  }

  @Test
  fun testDetailsLink() {
    // Given: Ui schema with a details link
    val uiSchema =
      HealthUiSchema(
        label = "Label",
        children =
          listOf(
            HealthUiGroup(
              children =
                listOf(
                  DetailsLink(
                    id = "1",
                    label = "Bekijk alle gegevens",
                  ),
                ),
            ),
          ),
      )

    // When: Calling map
    val sections = mapper.map(uiSchema)

    // Then: The details link is mapped to a row
    val row = sections[0].rows[0] as UISchemaRow.DetailsLink
    assertEquals("1", row.referenceId)
    assertEquals("Bekijk alle gegevens", row.heading)
  }

  @Test
  fun testReferenceLinkClickable() {
    // Given: Ui schema
    val uiSchema =
      HealthUiSchema(
        label = "Label",
        children =
          listOf(
            HealthUiGroup(
              children =
                listOf(
                  ReferenceLink(
                    id = "",
                    label = "Label",
                    reference = "1",
                  ),
                ),
            ),
          ),
      )

    // Given: The mgo resource exists in the store
    val mgoResource =
      MgoResource(
        referenceId = "1",
        relatedMgoResources = listOf(),
        organizationId = "1",
        organizationName = "",
        dataServiceId = "",
        profile = "",
        json = "",
        decodedObject = null,
      )
    mgoResourceStore.store(mgoResource)

    // When: Calling map
    val sections = mapper.map(uiSchema)

    // Then: Sections are returned
    assertEquals(1, sections.size)
    val firstRow = sections[0].rows[0] as UISchemaRow.Reference
    assertNull(firstRow.heading)
    assertEquals("Label", firstRow.value)
  }

  @Test
  fun testReferenceLinkClickableWithIcon() {
    // Given: Ui schema
    val uiSchema =
      HealthUiSchema(
        label = "Label",
        children =
          listOf(
            HealthUiGroup(
              children =
                listOf(
                  ReferenceLink(
                    id = "",
                    label = "Label",
                    reference = "1",
                    icon = "docs",
                    description = "Description",
                  ),
                ),
            ),
          ),
      )

    // Given: The mgo resource exists in the store
    val mgoResource =
      MgoResource(
        referenceId = "1",
        relatedMgoResources = listOf(),
        organizationId = "1",
        organizationName = "",
        dataServiceId = "",
        profile = "",
        json = "",
        decodedObject = null,
      )
    mgoResourceStore.store(mgoResource)

    // When: Calling map
    val sections = mapper.map(uiSchema)

    // Then: Sections are returned
    assertEquals(1, sections.size)
    val firstRow = sections[0].rows[0] as UISchemaRow.Reference
    assertEquals("Label", firstRow.heading)
    assertEquals("Description", firstRow.value)
    assertEquals("docs", firstRow.icon)
  }

  @Test
  fun testReferenceLinkNotClickable() {
    // Given: Ui schema
    val uiSchema =
      HealthUiSchema(
        label = "Label",
        children =
          listOf(
            HealthUiGroup(
              children =
                listOf(
                  ReferenceLink(
                    id = "",
                    label = "Label",
                    reference = "1",
                  ),
                ),
            ),
          ),
      )

    // Given: The mgo resource does not exist in the store

    // When: Calling map
    val sections = mapper.map(uiSchema)

    // Then: Sections are returned
    assertEquals(1, sections.size)
    val firstRow = sections[0].rows[0] as UISchemaRow.Static
    assertEquals("Label", firstRow.heading)
    assertEquals("1", firstRow.value.first().value)
  }

  @Test
  fun testReferenceValueClickable() {
    // Given: Ui schema
    val uiSchema =
      HealthUiSchema(
        label = "Label",
        children =
          listOf(
            HealthUiGroup(
              children =
                listOf(
                  ReferenceValue(
                    id = "",
                    label = "Label",
                    display = "Display",
                    reference = "1",
                  ),
                ),
            ),
          ),
      )

    // Given: The mgo resource exists in the store
    val mgoResource =
      MgoResource(
        referenceId = "1",
        relatedMgoResources = listOf(),
        organizationId = "1",
        organizationName = "",
        dataServiceId = "",
        profile = "",
        json = "",
        decodedObject = null,
      )
    mgoResourceStore.store(mgoResource)

    // When: Calling map
    val sections = mapper.map(uiSchema)

    // Then: Sections are returned
    assertEquals(1, sections.size)
    val firstRow = sections[0].rows[0] as UISchemaRow.Reference
    assertEquals("Label", firstRow.heading)
    assertEquals("Display", firstRow.value)
  }

  @Test
  fun testReferenceValueNotClickable() {
    // Given: Ui schema
    val uiSchema =
      HealthUiSchema(
        label = "Label",
        children =
          listOf(
            HealthUiGroup(
              children =
                listOf(
                  ReferenceValue(
                    id = "",
                    label = "Label",
                    display = "Display",
                    reference = "1",
                  ),
                ),
            ),
          ),
      )

    // Given: The mgo resource does not exist in the store

    // When: Calling map
    val sections = mapper.map(uiSchema)

    // Then: Sections are returned
    assertEquals(1, sections.size)
    val firstRow = sections[0].rows[0] as UISchemaRow.Static
    assertEquals("Label", firstRow.heading)
    assertEquals("Display", firstRow.value.first().value)
  }

  @Test
  fun testReferenceValueEmptyReference() {
    // Given: Ui schema
    val uiSchema =
      HealthUiSchema(
        label = "Label",
        children =
          listOf(
            HealthUiGroup(
              children =
                listOf(
                  ReferenceValue(
                    id = "",
                    label = "Label",
                  ),
                ),
            ),
          ),
      )

    // When: Calling map
    val sections = mapper.map(uiSchema)

    // Then: Sections are returned
    assertEquals(1, sections.size)
    assertEquals(0, sections[0].rows.size)
  }

  @Test
  fun testReferenceValueEmptyDisplay() {
    // Given: Ui schema
    val uiSchema =
      HealthUiSchema(
        label = "Label",
        children =
          listOf(
            HealthUiGroup(
              children =
                listOf(
                  ReferenceValue(
                    id = "",
                    label = "Label",
                    reference = "Reference",
                  ),
                ),
            ),
          ),
      )

    // When: Calling map
    val sections = mapper.map(uiSchema)

    // Then: Sections are returned
    assertEquals(1, sections.size)
    assertEquals(0, sections[0].rows.size)
  }

  @Test
  fun testSingleValue() {
    // Given: Ui schema
    val uiSchema =
      HealthUiSchema(
        label = "Label",
        children =
          listOf(
            HealthUiGroup(
              children =
                listOf(
                  SingleValue(
                    id = "",
                    label = "Label",
                    value = null,
                  ),
                  SingleValue(
                    id = "",
                    label = "Label",
                    value = null,
                  ),
                ),
            ),
            HealthUiGroup(
              children =
                listOf(
                  SingleValue(
                    id = "",
                    label = "Label",
                    value = DisplayValue(display = "Display"),
                  ),
                  SingleValue(
                    label = "Label",
                    id = "",
                    value = DisplayValue(display = null),
                  ),
                ),
            ),
          ),
      )

    // When: Calling map
    val sections = mapper.map(uiSchema)

    // Then: Sections are returned
    assertTrue(sections[0].rows.isEmpty())
    assertThat(sections[1].rows[0], instanceOf(UISchemaRow.Static::class.java))
  }

  @Test
  fun testDicomViewerEmptyUrl() {
    // Given: Ui schema
    val uiSchema =
      HealthUiSchema(
        label = "Label",
        children =
          listOf(
            DicomViewer(
              id = "",
              label = "Label",
              url = null,
            ),
          ),
      )

    // When: Calling map
    val sections = mapper.map(uiSchema)

    // Then: No sections are returned
    assertTrue(sections.isEmpty())
  }

  @Test
  fun testDicomViewer() {
    // Given: Ui schema
    val uiSchema =
      HealthUiSchema(
        label = "Label",
        children =
          listOf(
            DicomViewer(
              id = "",
              label = "Label",
              url = "https://www.example.com",
            ),
          ),
      )

    // When: Calling map
    val sections = mapper.map(uiSchema)

    // Then: Dicom viewer section is returned
    assertThat(sections[0], instanceOf(UISchemaSection.UISchemaDicomViewer::class.java))
    assertEquals("https://www.example.com", (sections[0] as UISchemaSection.UISchemaDicomViewer).url)
  }

  @Test
  fun testEmptyValue() {
    // Given: Ui schema
    val uiSchema =
      HealthUiSchema(
        label = "Label",
        children =
          listOf(
            HealthUiGroup(
              children =
                listOf(
                  EmptyValue(
                    id = "",
                    label = "Label",
                    display = "Display",
                  ),
                ),
            ),
          ),
      )

    // When: Calling map
    val sections = mapper.map(uiSchema)

    // Then: Static row is returned
    assertThat(sections[0].rows[0], instanceOf(UISchemaRow.Static::class.java))
  }

  @Test
  fun testSubGroup() {
    // Given: A loose value followed by a subgroup
    val uiSchema =
      HealthUiSchema(
        label = "Label",
        children =
          listOf(
            HealthUiGroup(
              children =
                listOf(
                  SingleValue(
                    id = "",
                    label = "Label",
                    value = DisplayValue(display = "Display"),
                  ),
                  HealthUiSubGroup(
                    id = "subgroup",
                    label = "Subgroup",
                    children =
                      listOf(
                        SingleValue(
                          id = "",
                          label = "Nested",
                          value = DisplayValue(display = "Nested display"),
                        ),
                      ),
                  ),
                ),
            ),
          ),
      )

    // When: Calling map
    val groups = (mapper.map(uiSchema)[0] as UISchemaSection.UISchemaSectionCard).rows

    // Then: Loose rows stay together and the subgroup keeps its heading
    assertEquals(2, groups.size)
    assertNull(groups[0].heading)
    assertEquals("Display", (groups[0].rows[0] as UISchemaRow.Static).value.first().value)
    assertEquals("Subgroup", groups[1].heading)
    assertEquals("Nested display", (groups[1].rows[0] as UISchemaRow.Static).value.first().value)
  }
}
