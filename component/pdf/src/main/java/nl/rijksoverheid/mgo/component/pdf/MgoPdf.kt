package nl.rijksoverheid.mgo.component.pdf

import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import nl.rijksoverheid.mgo.component.pdf.MgoPdf.Groups
import nl.rijksoverheid.mgo.component.pdf.MgoPdf.Row
import nl.rijksoverheid.mgo.component.theme.Black
import nl.rijksoverheid.mgo.component.theme.Gray600
import nl.rijksoverheid.mgo.component.theme.LogoBlue500
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.DetailsLink
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.DownloadBinary
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.DownloadLink
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.EmptyValue
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.HealthUiGroupChildren
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.HealthUiSubGroup
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.MultipleValues
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.ReferenceLink
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.ReferenceValue
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.SingleValue
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.UiElement
import java.io.ByteArrayOutputStream

data class MgoPdf(
  val fileName: MgoPdfFileName,
  val heading: String,
  val subheading: String,
  val tables: List<Tables>,
) {
  data class Tables(
    val heading: String?,
    val tables: List<Table>,
  )

  data class Table(
    val sections: List<Section>,
  )

  data class Section(
    val heading: String?,
    val groups: List<Groups>,
  )

  data class Groups(
    val heading: String?,
    val rows: List<Row>,
  )

  data class Row(
    val label: String?,
    val content: List<String>,
    val labelColor: Color = Gray600,
    val contentColor: Color = Black,
    @field:DrawableRes val labelIcon: ByteArray? = null,
  ) {
    override fun equals(other: Any?): Boolean {
      if (this === other) return true
      if (javaClass != other?.javaClass) return false

      other as Row

      if (label != other.label) return false
      if (content != other.content) return false
      if (labelColor != other.labelColor) return false
      if (!labelIcon.contentEquals(other.labelIcon)) return false

      return true
    }

    override fun hashCode(): Int {
      var result = label?.hashCode() ?: 0
      result = 31 * result + content.hashCode()
      result = 31 * result + labelColor.hashCode()
      result = 31 * result + (labelIcon?.contentHashCode() ?: 0)
      return result
    }
  }
}

fun HealthUiGroupChildren.toGroups(context: Context): Groups? =
  when (this) {
    is DownloadBinary -> {
      Groups(
        heading = null,
        rows = listOf(Row(label = label, content = listOf(), labelColor = LogoBlue500, labelIcon = getAttachmentIconBytes(context))),
      )
    }

    is DownloadLink -> {
      Groups(
        heading = null,
        rows = listOf(Row(label = label, content = listOf(), labelColor = LogoBlue500, labelIcon = getAttachmentIconBytes(context))),
      )
    }

    is MultipleValues -> {
      val content = value?.mapNotNull { display -> display.display } ?: return null
      Groups(heading = null, rows = listOf(Row(label = label, content = content)))
    }

    is ReferenceLink -> {
      val content = description?.let { listOf(it) } ?: emptyList()
      Groups(heading = null, rows = listOf(Row(label = label, content = content)))
    }

    is ReferenceValue -> {
      val nonNullDisplay = display ?: return null
      val content = listOf(nonNullDisplay)
      Groups(heading = null, rows = listOf(Row(label = label, content = content)))
    }

    is SingleValue -> {
      val content = listOf(value?.display ?: return null)
      Groups(heading = null, rows = listOf(Row(label = label, content = content)))
    }

    is EmptyValue -> {
      Groups(heading = null, rows = listOf(Row(label = label, content = listOf(display), contentColor = Gray600)))
    }

    is HealthUiSubGroup -> {
      Groups(heading = label, rows = children.mapNotNull { uiElement -> uiElement.toGroups(context) })
    }

    is DetailsLink -> {
      // A link to the details of the resource can not be used in a pdf
      null
    }
  }

fun UiElement.toGroups(context: Context): MgoPdf.Row? =
  when (this) {
    is DownloadBinary -> {
      Row(label = label, content = listOf(), labelColor = LogoBlue500, labelIcon = getAttachmentIconBytes(context))
    }

    is DownloadLink -> {
      Row(label = label, content = listOf(), labelColor = LogoBlue500, labelIcon = getAttachmentIconBytes(context))
    }

    is MultipleValues -> {
      val content = value?.mapNotNull { display -> display.display } ?: return null
      Row(label = label, content = content)
    }

    is ReferenceLink -> {
      Row(label = label, content = listOf())
    }

    is ReferenceValue -> {
      val nonNullDisplay = display ?: return null
      val content = listOf(nonNullDisplay)
      Row(label = label, content = content)
    }

    is SingleValue -> {
      val content = listOf(value?.display ?: return null)
      Row(label = label, content = content)
    }

    is EmptyValue -> {
      Row(label = label, content = listOf(display), contentColor = Gray600)
    }

    is DetailsLink -> {
      // A link to the details of the resource can not be used in a pdf
      null
    }
  }

private fun getAttachmentIconBytes(context: Context): ByteArray? {
  val drawable = ContextCompat.getDrawable(context, R.drawable.ic_attachment)
  return drawable?.toBitmap()?.let { bitmap ->
    ByteArrayOutputStream().use { stream ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
      stream.toByteArray()
    }
  }
}
