package nl.rijksoverheid.mgo.data.hcimParser

import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.UiSchemaParser
import nl.rijksoverheid.mgo.framework.javascript.ExecuteJavascriptRule
import nl.rijksoverheid.mgo.framework.test.readResourceFile
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class UiSchemaParserTest {
  @get:Rule
  val executeJavascriptRule = ExecuteJavascriptRule(listOf("mgo-hcim-api.iife.js"))
  private val uiSchemaParser = UiSchemaParser(executeJavascriptRule.get())

  @Test
  fun testGetCardDetails() =
    runTest {
      // Given: A mgo resource
      val mgoResource = readResourceFile("mgoResource-Consent.json")

      // When: Calling the parser
      val cardDetails = uiSchemaParser.getCardDetail(mgoResourceJson = mgoResource, organizationName = "Test Organization")

      // Then: Ui schema is returned
      assertEquals("Niet reanimeren verklaring", cardDetails.title)
    }

  @Test
  fun testGetSummary() =
    runTest {
      // Given: A mgo resource
      val mgoResource = readResourceFile("mgoResource-Consent.json")

      // When: Calling the parser
      val healthUiSchema = uiSchemaParser.getSummary(mgoResourceJson = mgoResource, relatedMgoResourceJson = listOf(), organizationName = "Test Organization")

      // Then: Ui schema is returned
      assertEquals("Niet reanimeren verklaring", healthUiSchema.label)
    }

  @Test
  fun testGetDetail() =
    runTest {
      // Given: A mgo resource
      val mgoResource = readResourceFile("mgoResource-Consent.json")

      // When: Calling the parser
      val healthUiSchema = uiSchemaParser.getDetails(mgoResourceJson = mgoResource, relatedMgoResourceJson = listOf(), organizationName = "Test Organization")

      // Then: Ui schema is returned
      assertEquals("Wilsverklaring", healthUiSchema.label)
    }
}
