package nl.rijksoverheid.mgo.component.uiSchema

import android.os.Parcelable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.parcelize.Parcelize
import nl.rijksoverheid.mgo.data.fhir.FhirBinary
import java.io.File

typealias UISchemaRowIcon = String

sealed class UISchemaRow(
  open val heading: String?,
  open val displayValue: String,
) {
  data class Static(
    override val heading: String?,
    val value: List<UISchemaRowStaticValue>,
    val isEmpty: Boolean = false,
  ) : UISchemaRow(heading, value.joinToString(", "))

  data class Reference(
    override val heading: String?,
    val value: String,
    val icon: UISchemaRowIcon?,
    val referenceId: String,
  ) : UISchemaRow(heading, value)

  data class DetailsLink(
    val referenceId: String,
    override val heading: String,
  ) : UISchemaRow(heading, "")

  sealed class Binary(
    override val heading: String?,
    open val value: String,
  ) : UISchemaRow(heading, value),
    Parcelable {
    sealed class NotDownloaded(
      override val heading: String?,
      override val value: String,
      open val binary: String,
    ) : Binary(
        heading,
        value,
      ) {
      @Parcelize
      data class Idle(
        override val heading: String?,
        override val value: String,
        override val binary: String,
      ) : NotDownloaded(heading, value, binary)

      @Parcelize
      data class Error(
        override val heading: String?,
        override val value: String,
        override val binary: String,
      ) : NotDownloaded(heading, value, binary)
    }

    @Parcelize
    data class Loading(
      override val heading: String?,
      override val value: String,
    ) : Binary(heading, value)

    @Parcelize
    data class Empty(
      override val heading: String?,
      override val value: String,
    ) : Binary(heading, value)

    @Parcelize
    data class Downloaded(
      override val heading: String?,
      override val value: String,
      val binary: FhirBinary,
    ) : Binary(heading, value)
  }

  sealed class Link(
    override val heading: String?,
    open val value: String,
  ) : UISchemaRow(heading, value),
    Parcelable {
    sealed class NotDownloaded(
      override val heading: String?,
      override val value: String,
      open val url: String,
    ) : Link(
        heading,
        value,
      ) {
      @Parcelize
      data class Idle(
        override val heading: String?,
        override val value: String,
        override val url: String,
      ) : NotDownloaded(heading, value, url)

      @Parcelize
      data class Error(
        override val heading: String?,
        override val value: String,
        override val url: String,
      ) : NotDownloaded(heading, value, url)
    }

    @Parcelize
    data class Loading(
      override val heading: String?,
      override val value: String,
    ) : Link(heading, value)

    @Parcelize
    data class Downloaded(
      override val heading: String?,
      override val value: String,
      val file: File,
    ) : Link(heading, value)
  }
}

data class UISchemaRowStaticValue(
  val value: String,
  val snomedCode: String? = null,
)

fun UISchemaRowIcon.toImageVector(): ImageVector? =
  when (this) {
    "docs" -> Icons.Outlined.Description
    else -> null
  }
