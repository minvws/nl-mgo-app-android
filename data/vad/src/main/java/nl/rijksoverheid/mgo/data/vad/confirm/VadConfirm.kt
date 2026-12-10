package nl.rijksoverheid.mgo.data.vad.confirm

import com.nimbusds.oauth2.sdk.rar.AuthorizationDetail

data class VadConfirm(
  val state: String,
  val nonce: String,
  val codeVerifier: String,
  val codeChallenge: String,
  val recipientPrivateJwk: String,
  val authorizationDetails: List<AuthorizationDetail>,
)
