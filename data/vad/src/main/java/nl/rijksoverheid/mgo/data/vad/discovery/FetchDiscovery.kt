package nl.rijksoverheid.mgo.data.vad.discovery

import com.nimbusds.oauth2.sdk.id.Issuer
import com.nimbusds.openid.connect.sdk.op.OIDCProviderConfigurationRequest
import com.nimbusds.openid.connect.sdk.op.OIDCProviderMetadata
import nl.rijksoverheid.mgo.data.vad.VAD_LOGIN_AUTHORIZATION_DETAILS_TYPE
import nl.rijksoverheid.mgo.data.vad.sendWithTimeouts
import java.io.IOException
import javax.inject.Inject
import javax.inject.Named

class FetchDiscovery
  @Inject
  constructor(
    @Named("vadUrl") private val vadUrl: String,
  ) {
    operator fun invoke(): Result<OIDCProviderMetadata> {
      try {
        val issuer = Issuer(vadUrl)
        val discoveryResponse =
          OIDCProviderConfigurationRequest(issuer)
            .toHTTPRequest()
            .sendWithTimeouts()

        if (!discoveryResponse.indicatesSuccess()) {
          return Result.failure(
            IOException("Discovery failed: http=${discoveryResponse.statusCode} ${discoveryResponse.statusMessage}"),
          )
        }
        val metadata = OIDCProviderMetadata.parse(discoveryResponse.bodyAsJSONObject)

        if (metadata.issuer.value != vadUrl) {
          return Result.failure(IllegalStateException("Issuer does not match"))
        }

        val requiredProperties =
          buildList {
            if (metadata.authorizationEndpointURI == null) {
              add("authorization_endpoint")
            }
            if (metadata.pushedAuthorizationRequestEndpointURI == null) {
              add("pushed_authorization_request_endpoint")
            }
            if (metadata.tokenEndpointURI == null) {
              add("token_endpoint")
            }
            if (metadata.jwkSetURI == null) {
              add("jwks_uri")
            }
          }
        if (requiredProperties.isNotEmpty()) {
          return Result.failure(
            IllegalStateException("Missing required discovery properties: ${requiredProperties.joinToString()}"),
          )
        }

        val supportsLogin =
          metadata.authorizationDetailsTypes.orEmpty().any { type ->
            type.value == VAD_LOGIN_AUTHORIZATION_DETAILS_TYPE
          }

        if (!supportsLogin) {
          return Result.failure(
            IllegalStateException(
              "Missing required authorization details type: $VAD_LOGIN_AUTHORIZATION_DETAILS_TYPE",
            ),
          )
        }

        return Result.success(metadata)
      } catch (e: Exception) {
        return Result.failure(e)
      }
    }
  }
