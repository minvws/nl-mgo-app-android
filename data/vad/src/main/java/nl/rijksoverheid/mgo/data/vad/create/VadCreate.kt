package nl.rijksoverheid.mgo.data.vad.create

import com.nimbusds.oauth2.sdk.rar.AuthorizationDetail

data class VadCreate(
  val state: String,
  val nonce: String,
  val codeVerifier: String,
  val codeChallenge: String,
  val recipientPrivateJwk: String,
  val authorizationDetails: List<AuthorizationDetail>,
)
