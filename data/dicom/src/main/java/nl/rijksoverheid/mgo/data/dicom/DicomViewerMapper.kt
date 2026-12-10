package nl.rijksoverheid.mgo.data.dicom

import kotlinx.serialization.json.Json
import nl.rijksoverheid.mgo.component.fhir.mediaResource.MediaResourceResult
import nl.rijksoverheid.mgo.data.dicom.models.DicomViewerStudy
import nl.rijksoverheid.mgo.framework.javascript.ExecuteJavascript
import javax.inject.Inject

class DicomViewerMapper
  @Inject
  constructor(
    private val executeJavascript: ExecuteJavascript,
  ) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend operator fun invoke(
      sourceUrl: String,
      mediaResourceResult: MediaResourceResult,
    ): DicomViewerStudy {
      val options =
        json.encodeToString(
          mapOf(
            "sourceUrl" to sourceUrl,
          ),
        )

      val output =
        executeJavascript(
          objectName = "DicomApi",
          functionName = "buildDicomViewerStudyJson",
          parameters = listOf(mediaResourceResult.value.string(), options),
        )

      return json.decodeFromString<DicomViewerStudy>(output)
    }
  }
