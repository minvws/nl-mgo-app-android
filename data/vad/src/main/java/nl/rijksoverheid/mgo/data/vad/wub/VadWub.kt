package nl.rijksoverheid.mgo.data.vad.wub

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The WUBs for the care providers with consent in a WUL.
 *
 * @param wulIdentifier The identifier of the WUL the WUBs were made for.
 * @param wubs A WUB per care provider with consent.
 */
@Serializable
data class VadWubs(
  @SerialName("list_of_consent_identifier") val wulIdentifier: String,
  @SerialName("proofs") val wubs: List<VadWub>,
)

/**
 * A WUB for one care provider. It is valid for a short time and can only be used once, so it should
 * not be stored. It must be passed on unchanged.
 */
@Serializable
data class VadWub(
  val identifier: VadCareProviderIdentifier,
  @SerialName("proof_of_consent") val wub: String,
)

@Serializable
data class VadCareProviderIdentifier(
  val system: String,
  val value: String,
)
