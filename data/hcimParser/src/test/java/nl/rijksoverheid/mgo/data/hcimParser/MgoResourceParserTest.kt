package nl.rijksoverheid.mgo.data.hcimParser

import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.data.hcimParser.mgoResource.MgoResourceParser
import nl.rijksoverheid.mgo.framework.fhir.FhirVersion
import nl.rijksoverheid.mgo.framework.javascript.ExecuteJavascriptRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MgoResourceParserTest {
  @get:Rule
  val executeJavascriptRule = ExecuteJavascriptRule(listOf("mgo-hcim-api.iife.js"))
  private val mgoResourceParser = MgoResourceParser(executeJavascriptRule.get())

  @Test
  fun testMgoResourceParser() =
    runTest {
      // Given: A fhir response
      val fhirResponse =
        this::class.java.classLoader
          ?.getResource("fhir-Consent.json")!!
          .readText(Charsets.UTF_8)

      // When: Calling the parser
      val mgoResources =
        mgoResourceParser.invoke(
          fhirResponse = fhirResponse,
          fhirVersion = FhirVersion.R3,
          organizationId = "1",
          organizationName = "",
          dataServiceId = "48",
        )

      // Then: Mgo resources are returned
      assertEquals(1, mgoResources.size)
      assertEquals("Consent/db0e91bf-a767-489c-9bca-36dcfbc10241", mgoResources[0].referenceId)
      assertEquals("48", mgoResources[0].dataServiceId)
    }
}
