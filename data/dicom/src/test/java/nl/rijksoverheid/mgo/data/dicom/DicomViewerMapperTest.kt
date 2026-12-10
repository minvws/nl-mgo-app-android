package nl.rijksoverheid.mgo.data.dicom

import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.component.fhir.mediaResource.MediaResourceResult
import nl.rijksoverheid.mgo.framework.javascript.ExecuteJavascriptRule
import nl.rijksoverheid.mgo.framework.test.readResourceFile
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DicomViewerMapperTest {
  @get:Rule
  val executeJavascriptRule = ExecuteJavascriptRule(listOf("mgo-dicom-api.iife.js"))

  private val usecase = DicomViewerMapper(executeJavascriptRule.get())

  @Test
  fun testInvoke() =
    runTest {
      // Given: Local dicom meta data
      val responseBody = readResourceFile("dicomMetaData.json").toResponseBody("application/dicom+json".toMediaType())
      val mediaResourceResult = MediaResourceResult(responseBody)

      // When: Calling invoke
      val dicomStudy = usecase.invoke(sourceUrl = "https://example.com", mediaResourceResult = mediaResourceResult)

      // Then: Data is parsed
      assertEquals(4, dicomStudy.series.size)
    }
}
