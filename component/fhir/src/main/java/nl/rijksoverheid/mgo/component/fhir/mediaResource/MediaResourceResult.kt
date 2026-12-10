package nl.rijksoverheid.mgo.component.fhir.mediaResource

import okhttp3.ResponseBody

@JvmInline
value class MediaResourceResult(
  val value: ResponseBody,
)
