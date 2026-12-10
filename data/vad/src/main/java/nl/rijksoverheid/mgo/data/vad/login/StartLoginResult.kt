package nl.rijksoverheid.mgo.data.vad.login

import java.net.URI

data class StartLoginResult(
  val authUri: URI,
  val pendingLogin: VadPendingLogin,
)
