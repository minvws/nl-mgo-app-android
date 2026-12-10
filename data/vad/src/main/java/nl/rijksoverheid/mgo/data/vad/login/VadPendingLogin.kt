package nl.rijksoverheid.mgo.data.vad.login

import kotlinx.serialization.Serializable

@Serializable
data class VadPendingLogin(
  val state: String,
  val nonce: String,
  val codeVerifier: String,
  val tokenEndpointUrl: String,
  val issuer: String,
  val jwkSetUrl: String,
  val idTokenSigningAlgorithms: List<String> = emptyList(),
)
