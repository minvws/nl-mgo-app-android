package nl.rijksoverheid.mgo.data.fhir

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.io.File

@Parcelize
data class FhirBinary(
  val file: File,
  val contentType: String,
) : Parcelable
