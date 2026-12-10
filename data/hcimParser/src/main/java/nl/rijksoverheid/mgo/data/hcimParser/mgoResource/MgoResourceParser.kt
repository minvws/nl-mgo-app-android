package nl.rijksoverheid.mgo.data.hcimParser.mgoResource

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.IheMhdMinimalDocumentReference
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.Profiles
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.R4BbsDocumentReference
import nl.rijksoverheid.mgo.framework.fhir.FhirVersion
import nl.rijksoverheid.mgo.framework.javascript.ExecuteJavascript
import javax.inject.Inject

class MgoResourceParser
  @Inject
  constructor(
    private val executeJavascript: ExecuteJavascript,
  ) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend operator fun invoke(
      fhirResponse: String,
      fhirVersion: FhirVersion,
      organizationId: String,
      organizationName: String,
      dataServiceId: String,
    ): List<MgoResource> {
      // Get output of javascript call from getBundleResourcesJson
      val getBundleResourcesJsonOutput =
        executeJavascript(
          objectName = "HcimApi",
          functionName = "getBundleResourcesJson",
          parameters = listOf(fhirResponse),
        )

      // Create json array from output
      val bundleJsonArray = json.parseToJsonElement(getBundleResourcesJsonOutput).jsonArray
      val bundleIds =
        bundleJsonArray.mapNotNull {
          val resourceType = it.jsonObject["resourceType"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
          val id = it.jsonObject["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
          "$resourceType/$id"
        }

      val mgoResources = mutableListOf<MgoResource>()

      for (bundleJsonElement in bundleJsonArray) {
        val bundleJsonString = json.encodeToString(bundleJsonElement)

        // Get output of javascript call from getMgoResourceJson
        val getMgoResourceJsonOutput =
          executeJavascript(
            objectName = "HcimApi",
            functionName = "getMgoResourceJson",
            parameters =
              listOf(
                bundleJsonString,
                fhirVersion.toJsonString(),
              ),
          )

        // Create mgo resource from output
        val referenceId =
          json
            .parseToJsonElement(getMgoResourceJsonOutput)
            .jsonObject["referenceId"]
            ?.jsonPrimitive
            ?.content ?: ""

        val profile =
          json
            .parseToJsonElement(getMgoResourceJsonOutput)
            .jsonObject["profile"]
            ?.jsonPrimitive
            ?.content ?: ""

        val mgoResource =
          MgoResource(
            referenceId = referenceId,
            relatedMgoResources = bundleIds,
            profile = profile,
            json = getMgoResourceJsonOutput,
            organizationId = organizationId,
            organizationName = organizationName,
            dataServiceId = dataServiceId,
            decodedObject = getDecodedObject(profile = profile, resourceJson = getMgoResourceJsonOutput),
          )

        mgoResources.add(mgoResource)
      }

      // Return the list of created mgo resource objects
      return mgoResources
    }

    private fun FhirVersion.toJsonString(): String =
      json.encodeToString(
        mapOf(
          "fhirVersion" to this.toString(),
        ),
      )

    private fun getDecodedObject(
      profile: String,
      resourceJson: String,
    ): Any? =
      when (profile) {
        Profiles.iHEMHDMinimalDocumentReference -> json.decodeFromString<IheMhdMinimalDocumentReference>(resourceJson)
        Profiles.bbsDocumentReference -> json.decodeFromString<R4BbsDocumentReference>(resourceJson)
        else -> null
      }
  }
