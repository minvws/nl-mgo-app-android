package nl.rijksoverheid.mgo.data.fhir

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import nl.rijksoverheid.mgo.data.interoplab.InteroplabAccessToken
import nl.rijksoverheid.mgo.framework.storage.bytearray.MgoByteArrayStorage
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.UUID
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class DefaultFhirRepository
  @Inject
  constructor(
    private val okHttpClient: OkHttpClient,
    @Named("encryptedMgoByteArrayStorage") private val mgoByteArrayStorage: MgoByteArrayStorage,
    @Named("dvaApiBaseUrl") private val dvaApiBaseUrl: String,
    @Named("systemUTC") private val clock: Clock,
    private val interoplabAccessToken: InteroplabAccessToken,
  ) : FhirRepository {
    private val json = Json.Default
    private val cachedFhirResponses = MutableStateFlow<List<FhirResponse>>(listOf())

    override fun observe(request: FhirRequest): Flow<FhirResponse> =
      cachedFhirResponses
        .mapNotNull { responses ->
          responses.firstOrNull { response ->
            response.request == request
          }
        }.distinctUntilChanged()

    override fun observe(): Flow<List<FhirResponse>> = cachedFhirResponses

    override suspend fun fetch(
      request: FhirRequest,
      forceRefresh: Boolean,
    ) {
      val cacheKey = "${request.organizationId}/${request.dataServiceId}/${request.endpointId}.json"
      val cachedResponseBytes = mgoByteArrayStorage.get(name = cacheKey)
      if (cachedResponseBytes != null && !forceRefresh) {
        // Update the cached response with success state
        val fhirResponse =
          FhirResponse.Success(
            request = request,
            cacheKey = cacheKey,
            profiles = getBundleProfiles(cachedResponseBytes.toString(Charsets.UTF_8)),
          )
        updateCachedFhirResponse(fhirResponse = fhirResponse)
        return
      }

      val today = LocalDate.now(clock)
      val modifiedEndpointPath =
        request.endpointPath
          .replace("{{today}}", today.format(DateTimeFormatter.ISO_LOCAL_DATE))
          .replace("|", "%7C")
      val url = "$dvaApiBaseUrl/fhir$modifiedEndpointPath".toHttpUrl()
      val httpRequest =
        Request
          .Builder()
          .url(url)
          .get()
          .addHeader("X-MGO-HEALTHCARE-MEDMIJ-ID", request.organizationMedmijId ?: "none")
          .addHeader("X-MGO-DATASERVICE-ID", request.dataServiceId)
          .addHeader("X-MGO-DVA-TARGET", request.resourceEndpoint)
          .addHeader("X-Correlation-ID", UUID.randomUUID().toString())
          .addHeader("Accept", "application/fhir+json; fhirVersion=${request.fhirVersion.stringValue}")
          .also { requestBuilder ->
            if (request.organizationMedmijId == "medmij.ontwikkel.verplicht.interoplab") {
              requestBuilder.addHeader("X-MGO-ACCESS-TOKEN", interoplabAccessToken.get())
            }
          }.build()

      try {
        val response = okHttpClient.newCall(httpRequest).execute()

        if (response.isSuccessful) {
          // Get the response
          val responseBytes = response.body.bytes()

          // Store the response
          mgoByteArrayStorage.delete(cacheKey)
          mgoByteArrayStorage.save(name = cacheKey, content = responseBytes)

          // Update the cached response with success state
          val fhirResponse =
            FhirResponse.Success(
              request = request,
              cacheKey = cacheKey,
              profiles = getBundleProfiles(responseBytes.toString(Charsets.UTF_8)),
            )
          updateCachedFhirResponse(fhirResponse = fhirResponse)
        } else {
          // Update the cached response with error state
          val fhirResponse =
            FhirResponse.Error(
              request = request,
              type = FhirResponseErrorType.SERVER,
              error = IllegalStateException("Something went wrong with fetching the fhir resource"),
            )
          updateCachedFhirResponse(fhirResponse = fhirResponse)
        }
      } catch (e: IOException) {
        Timber.e(e, "Failed to parse fhir")
        // Update the cached response with error state
        val fhirResponse =
          FhirResponse.Error(
            request = request,
            type = FhirResponseErrorType.USER,
            error = e,
          )
        updateCachedFhirResponse(fhirResponse = fhirResponse)
      }
    }

    override suspend fun retry(requests: List<FhirRequest>) {
      // Delete requests from flow
      val newFhirResponses = cachedFhirResponses.value.toMutableList().also { list -> list.removeAll { requests.contains(it.request) } }
      cachedFhirResponses.value = newFhirResponses

      // Retry requests
      for (request in requests) {
        fetch(request = request, forceRefresh = true)
      }
    }

    override suspend fun delete(organizationId: String) {
      mgoByteArrayStorage.delete(organizationId)
    }

    private fun getBundleProfiles(bundleJson: String): Set<String> {
      val entries = Json.parseToJsonElement(bundleJson).jsonObject["entry"]?.jsonArray.orEmpty()
      return entries
        .flatMap { entry ->
          val resource = entry.jsonObject["resource"]?.jsonObject
          val meta = resource?.get("meta")?.jsonObject
          meta?.get("profile")?.jsonArray.orEmpty().map { profile -> profile.jsonPrimitive.content }
        }.toSet()
    }

    override suspend fun fetchBinary(
      resourceEndpoint: String,
      url: String,
      fileDir: File,
      medmijId: String,
    ): Result<FhirBinary> {
      val request =
        Request
          .Builder()
          .url(url)
          .get()
          .addHeader("x-mgo-dva-target", resourceEndpoint)
          .addHeader("Accept", "application/fhir+json; fhirVersion=3.0s")
          .also { requestBuilder ->
            if (medmijId == "medmij.ontwikkel.verplicht.interoplab") {
              requestBuilder.addHeader("X-MGO-ACCESS-TOKEN", interoplabAccessToken.get())
            }
          }.build()

      try {
        val response = okHttpClient.newCall(request).execute()

        if (response.isSuccessful) {
          val jsonResponse = response.body.string()
          val id =
            json
              .parseToJsonElement(jsonResponse)
              .jsonObject["id"]
              ?.jsonPrimitive
              ?.content ?: ""

          val contentType =
            json
              .parseToJsonElement(jsonResponse)
              .jsonObject["contentType"]
              ?.jsonPrimitive
              ?.content ?: ""

          val base64Content =
            json
              .parseToJsonElement(jsonResponse)
              .jsonObject["content"]
              ?.jsonPrimitive
              ?.content ?: ""
          val contentBytes = Base64.getDecoder().decode(base64Content)
          val file = File(fileDir, "$id.pdf")
          file.writeBytes(contentBytes)

          val fhirBinary =
            FhirBinary(
              file = file,
              contentType = contentType,
            )

          return Result.success(fhirBinary)
        } else {
          return Result.failure(IllegalStateException("Something went wrong with fetching the fhir binary"))
        }
      } catch (e: IOException) {
        return Result.failure(e)
      }
    }

    private fun updateCachedFhirResponse(fhirResponse: FhirResponse) =
      cachedFhirResponses.getAndUpdate { cachedFhirResponses ->
        val updatedCachedFhirResponses = cachedFhirResponses.toMutableList()
        val existing =
          cachedFhirResponses.firstOrNull { response ->
            response.request.endpointId == fhirResponse.request.endpointId &&
              response.request.organizationId == fhirResponse.request.organizationId &&
              response.request.dataServiceId == fhirResponse.request.dataServiceId
          }
        if (existing == null) {
          updatedCachedFhirResponses.add(fhirResponse)
        } else {
          val index = updatedCachedFhirResponses.indexOf(existing)
          updatedCachedFhirResponses[index] = fhirResponse
        }
        updatedCachedFhirResponses
      }
  }
