package nl.rijksoverheid.mgo.component.fhir.mediaResource

import nl.rijksoverheid.mgo.component.organization.MgoOrganizationDataServiceId
import nl.rijksoverheid.mgo.data.interoplab.InteroplabAccessToken
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Named

class DownloadMediaResource
  @Inject
  constructor(
    @Named("dvaApiBaseUrl") private val dvaApiBaseUrl: String,
    private val okHttpClient: OkHttpClient,
    private val interoplabAccessToken: InteroplabAccessToken,
  ) {
    operator fun invoke(
      dataServiceId: MgoOrganizationDataServiceId,
      medmijId: String,
      mediaResourceUrl: String,
    ): Result<MediaResourceResult> {
      val url = "$dvaApiBaseUrl/gateway"

      val request =
        Request
          .Builder()
          .url(url)
          .get()
          .addHeader("Content-Type", "application/dicom+json")
          .addHeader("X-MGO-HEALTHCARE-MEDMIJ-ID", medmijId)
          .addHeader("X-MGO-DATASERVICE-ID", dataServiceId)
          .addHeader("X-Correlation-ID", UUID.randomUUID().toString())
          .addHeader("X-MGO-MEDIA-RESOURCE-URL", mediaResourceUrl)
          .also { requestBuilder ->
            if (medmijId == "medmij.ontwikkel.verplicht.interoplab") {
              requestBuilder.addHeader("X-MGO-ACCESS-TOKEN", interoplabAccessToken.get())
            }
          }.build()

      val response = okHttpClient.newCall(request).execute()
      if (response.isSuccessful) {
        return Result.success(MediaResourceResult(response.body))
      } else {
        return Result.failure(IOException("HTTP ${response.code}: ${response.message}"))
      }
    }
  }
