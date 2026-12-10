package nl.rijksoverheid.mgo.data.fhir

import nl.rijksoverheid.mgo.framework.storage.bytearray.MgoStorageCacheKey

sealed class FhirResponse(
  open val request: FhirRequest,
) {
  data class Success(
    override val request: FhirRequest,
    val cacheKey: MgoStorageCacheKey,
    val profiles: Set<String>,
  ) : FhirResponse(request) {
    /**
     * An endpoint can be shared by multiple categories, so a response with entries can still have nothing for a category.
     */
    fun hasAnyProfile(profiles: Collection<String>): Boolean = profiles.any { profile -> profile in this.profiles }
  }

  data class Error(
    override val request: FhirRequest,
    val type: FhirResponseErrorType,
    val error: Throwable,
  ) : FhirResponse(request)
}

enum class FhirResponseErrorType {
  USER,
  SERVER,
}

@Suppress("ktlint:standard:function-naming")
fun TEST_FHIR_RESPONSE_SUCCESS(profiles: Set<String> = setOf()) =
  FhirResponse.Success(
    request = TEST_FHIR_REQUEST,
    cacheKey = "",
    profiles = profiles,
  )

val TEST_FHIR_RESPONSE_USER_ERROR =
  FhirResponse.Error(
    type = FhirResponseErrorType.USER,
    request = TEST_FHIR_REQUEST,
    error = IllegalStateException("Something went wrong"),
  )

val TEST_FHIR_RESPONSE_SERVER_ERROR =
  FhirResponse.Error(
    type = FhirResponseErrorType.SERVER,
    request = TEST_FHIR_REQUEST,
    error = IllegalStateException("Something went wrong"),
  )
