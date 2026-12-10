package nl.rijksoverheid.mgo.data.hcimParser.uiSchema

import android.annotation.SuppressLint
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.HcimCardDetails
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.HealthUiSchema
import nl.rijksoverheid.mgo.framework.javascript.ExecuteJavascript
import javax.inject.Inject

class UiSchemaParser
  @Inject
  constructor(
    private val executeJavascript: ExecuteJavascript,
  ) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun getCardDetail(
      mgoResourceJson: String,
      organizationName: String,
    ): HcimCardDetails {
      // Map organizationName to expected json
      val optionsJson = json.encodeToString(OptionsJson(organization = OptionsJson.Organization(organizationName), listOf()))

      // Get output of javascript call
      val uiSchemaJsonOutput =
        executeJavascript(
          objectName = "HcimApi",
          functionName = "getCardJson",
          parameters = listOf(mgoResourceJson, optionsJson),
        )

      // Return object from json
      return json.decodeFromString<HcimCardDetails>(uiSchemaJsonOutput)
    }

    suspend fun getSummary(
      mgoResourceJson: String,
      relatedMgoResourceJson: List<String>,
      organizationName: String,
    ): HealthUiSchema =
      getUiSchema(
        functionName = "getSummaryJson",
        mgoResourceJson = mgoResourceJson,
        relatedMgoResourceJson = relatedMgoResourceJson,
        organizationName = organizationName,
      )

    suspend fun getDetails(
      mgoResourceJson: String,
      relatedMgoResourceJson: List<String>,
      organizationName: String,
    ): HealthUiSchema =
      getUiSchema(
        functionName = "getDetailsJson",
        mgoResourceJson = mgoResourceJson,
        relatedMgoResourceJson = relatedMgoResourceJson,
        organizationName = organizationName,
      )

    private suspend fun getUiSchema(
      functionName: String,
      mgoResourceJson: String,
      relatedMgoResourceJson: List<String>,
      organizationName: String,
    ): HealthUiSchema {
      // Map organizationName to expected json
      val optionsJson =
        json.encodeToString(
          OptionsJson(
            organization = OptionsJson.Organization(organizationName),
            resources = relatedMgoResourceJson.map { resourceJson -> json.parseToJsonElement(resourceJson) },
          ),
        )

      // Get output of javascript call
      val uiSchemaJsonOutput =
        executeJavascript(
          objectName = "HcimApi",
          functionName = functionName,
          parameters = listOf(mgoResourceJson, optionsJson),
        )

      // Return ui schema from json
      return json.decodeFromString<HealthUiSchema>(uiSchemaJsonOutput)
    }
  }

/**
 * Wrapper class to send our organization name to the javascript function in the correct json format.
 */
@SuppressLint("UnsafeOptInUsageError")
@Serializable
internal data class OptionsJson(
  val organization: Organization,
  val resources: List<JsonElement>,
) {
  @Serializable
  data class Organization(
    val name: String,
  )
}
