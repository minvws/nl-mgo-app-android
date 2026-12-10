package nl.rijksoverheid.mgo.component.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import androidx.compose.ui.graphics.toArgb
import com.itextpdf.io.font.constants.StandardFonts
import com.itextpdf.io.image.ImageDataFactory
import com.itextpdf.kernel.colors.DeviceRgb
import com.itextpdf.kernel.font.PdfFontFactory
import com.itextpdf.kernel.geom.PageSize
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfPage
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.kernel.pdf.canvas.PdfCanvas
import com.itextpdf.layout.Canvas
import com.itextpdf.layout.Document
import com.itextpdf.layout.borders.Border
import com.itextpdf.layout.borders.SolidBorder
import com.itextpdf.layout.element.Cell
import com.itextpdf.layout.element.Image
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.element.Table
import com.itextpdf.layout.properties.InlineVerticalAlignment
import com.itextpdf.layout.properties.InlineVerticalAlignmentType
import com.itextpdf.layout.properties.Property
import com.itextpdf.layout.properties.RenderingMode
import com.itextpdf.layout.properties.TextAlignment
import com.itextpdf.layout.properties.UnitValue
import com.itextpdf.layout.properties.VerticalAlignment
import dagger.hilt.android.qualifiers.ApplicationContext
import nl.rijksoverheid.mgo.component.theme.Gray100
import nl.rijksoverheid.mgo.component.theme.Gray500
import nl.rijksoverheid.mgo.component.theme.Gray600
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import kotlin.math.roundToInt
import android.graphics.Canvas as AndroidCanvas
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

private object CreatePdfSettings {
  const val PAGE_SPACING: Float = 28f
  const val TABLE_SPACING_PADDING_HORIZONTAL: Float = 12f

  const val DOCUMENT_HEADING_TEXT_SIZE: Float = 24f

  const val TABLE_HEADING_TEXT_SIZE: Float = 16f
  const val SUBHEADING_TEXT_SIZE: Float = 10f

  const val SECTION_HEADING_SIZE = 14f

  const val SECTION_TEXT_SIZE = 10f
  const val LABEL_ICON_SIZE: Float = 11f
  const val LABEL_ICON_SPACING: Float = 4f

  const val FOOTER_TEXT_SIZE = 10f
  val TABLE_CELL_COLOR = Gray100.toArgb().toDeviceRgb()
  val FOOTER_TEXT_COLOR = Gray600.toArgb().toDeviceRgb()
}

class CreatePdf
  @Inject
  constructor(
    @ApplicationContext private val context: Context,
    private val store: MgoPdfStore,
  ) {
    operator fun invoke(pdf: MgoPdf): File {
      // Create pdf document
      val file = store.get(pdf.fileName)
      val pdfWriter = PdfWriter(file)
      val pdfDoc = PdfDocument(pdfWriter)
      val document = Document(pdfDoc, PageSize.A4, false)

      // Set document margins (top, right, bottom, left). Add more padding to the bottom to account for the footer.
      document.setMargins(
        CreatePdfSettings.PAGE_SPACING,
        CreatePdfSettings.PAGE_SPACING,
        CreatePdfSettings.PAGE_SPACING + 32f,
        CreatePdfSettings.PAGE_SPACING,
      )

      // Add heading at top of the pdf
      val headingCell = getHeadingCell(pdf.heading)
      document.add(headingCell)

      // Add sub heading at the top right of the pdf
      addSubheading(text = pdf.subheading, page = pdfDoc.firstPage)

      // Add tables
      pdf.tables.forEach { tables ->
        document.addTables(tables)
      }

      // Add footer text and page numbers
      for (i in 1..pdfDoc.numberOfPages) {
        val page = pdfDoc.getPage(i)
        val pageCanvas = PdfCanvas(page)
        val pageSize = page.pageSize
        val pageLayoutCanvas = Canvas(pageCanvas, pageSize)
        pageLayoutCanvas.addFooter()
        pageLayoutCanvas.addPageNumber(page = page, currentPage = i, numberOfPages = pdfDoc.numberOfPages)
      }

      // Return file
      document.close()
      return file
    }

    private fun getHeadingCell(text: String): Cell {
      val headingCell =
        textCell(
          paragraph = text(value = text, fontSize = CreatePdfSettings.DOCUMENT_HEADING_TEXT_SIZE, bold = true),
          paddingTop = 16f,
          paddingBottom = 16f,
        )
      return headingCell
    }

    private fun addSubheading(
      text: String,
      page: PdfPage,
    ) {
      val subHeadingParagraph =
        Paragraph(text)
          .setFontSize(CreatePdfSettings.SUBHEADING_TEXT_SIZE)
          .setFontColor(Gray500.toArgb().toDeviceRgb())
      val firstPageCanvas = PdfCanvas(page)
      val firstPageSize = page.pageSize
      val firstPageLayoutCanvas = Canvas(firstPageCanvas, firstPageSize)
      firstPageLayoutCanvas.showTextAligned(
        subHeadingParagraph,
        page.pageSize.width - CreatePdfSettings.PAGE_SPACING,
        page.pageSize.height - CreatePdfSettings.PAGE_SPACING,
        TextAlignment.RIGHT,
      )
    }

    private fun Document.addTables(tables: MgoPdf.Tables) {
      val headingCell = tables.toHeadingCell()
      if (headingCell != null) {
        add(headingCell)
      }

      for (table in tables.tables) {
        addTable(table)
      }
    }

    private fun Document.addTable(mgoTable: MgoPdf.Table) {
      val pageWidth = PageSize.A4.width
      val numColumns = 2
      val columnWidths = FloatArray(numColumns) { pageWidth / numColumns }

      val rows =
        Table(columnWidths)
          .setWidth(UnitValue.createPercentValue(100f))
          .setBorder(Border.NO_BORDER)
          .setMargin(0f)
          .setPadding(0f)

      mgoTable.sections.forEachIndexed { index, section ->
        rows.addTableSection(section = section, isLastSection = index == mgoTable.sections.lastIndex)
      }

      val inset =
        Cell()
          .setBorder(Border.NO_BORDER)
          .setPadding(CreatePdfSettings.TABLE_SPACING_PADDING_HORIZONTAL)
          .add(rows)

      val table =
        Table(1)
          .setBorder(SolidBorder(CreatePdfSettings.TABLE_CELL_COLOR, 1f))
          .setMargins(0f, 0f, 16f, 0f)
          .setPadding(0f)
          .setKeepTogether(true)
          .addCell(inset)

      add(table)
    }

    private fun Table.addTableSection(
      section: MgoPdf.Section,
      isLastSection: Boolean,
    ) {
      val headingCell = section.toSectionHeadingCell()
      if (headingCell != null) {
        addCell(headingCell)
      }

      // Add rows
      section.groups.forEachIndexed { groupIndex, group ->
        val paddingTop = if (groupIndex == 0) 0f else 8f
        val headingCell = group.toGroupHeadingCell(paddingTop)
        if (headingCell != null) {
          addCell(headingCell)
        }

        group.rows.forEachIndexed { rowIndex, row ->
          val isLastRow = isLastSection && groupIndex == section.groups.lastIndex && rowIndex == group.rows.lastIndex
          val paddingBottom = if (isLastRow) 0f else 8f
          val leftCell = row.toLabelCell(paddingBottom)
          if (leftCell != null) {
            addCell(leftCell)
          }
          val rightCell = row.toContentCell(paddingBottom)
          if (rightCell != null) {
            addCell(rightCell)
          }
        }
      }
    }

    private fun MgoPdf.Tables.toHeadingCell(): Cell? {
      val heading = heading ?: return null
      return textCell(
        paragraph = text(heading, CreatePdfSettings.TABLE_HEADING_TEXT_SIZE, bold = true),
        colspan = 2,
        paddingTop = 8f,
        paddingBottom = 8f,
        keepWithNext = true,
      )
    }

    private fun MgoPdf.Section.toSectionHeadingCell(): Cell? {
      val heading = heading ?: return null
      return textCell(
        paragraph = text(heading, CreatePdfSettings.SECTION_HEADING_SIZE, bold = true),
        colspan = 2,
        paddingTop = 8f,
        paddingBottom = 8f,
      )
    }

    private fun MgoPdf.Groups.toGroupHeadingCell(paddingTop: Float): Cell? {
      val heading = heading ?: return null
      return textCell(
        paragraph = text(heading, CreatePdfSettings.SECTION_TEXT_SIZE, bold = true),
        colspan = 2,
        paddingTop = paddingTop,
        paddingBottom = 8f,
      )
    }

    private fun MgoPdf.Row.toLabelCell(paddingBottom: Float): Cell? {
      val label = label ?: return null
      return textCell(
        paragraph = text(label, CreatePdfSettings.SECTION_TEXT_SIZE, color = labelColor.toArgb().toDeviceRgb(), icon = labelIcon),
        colspan = if (content.isEmpty()) 2 else 1,
        paddingBottom = paddingBottom,
      )
    }

    private fun MgoPdf.Row.toContentCell(paddingBottom: Float): Cell? {
      if (content.isEmpty()) {
        return null
      }
      return textCell(
        paragraph = text(content.joinToString("\n"), CreatePdfSettings.SECTION_TEXT_SIZE, color = contentColor.toArgb().toDeviceRgb()),
        paddingBottom = paddingBottom,
      )
    }

    private fun text(
      value: String?,
      fontSize: Float,
      color: DeviceRgb? = null,
      bold: Boolean = false,
      icon: ByteArray? = null,
    ): Paragraph {
      val paragraph =
        Paragraph()
          .setMargin(0f)
          .setMultipliedLeading(1f)
          .setFontSize(fontSize)
      if (bold) {
        paragraph.setFont(PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD))
      }
      if (color != null) {
        paragraph.setFontColor(color)
      }
      if (icon != null) {
        val capHeightCenter = PdfFontFactory.createFont(StandardFonts.HELVETICA).getAscent("H", fontSize) / 2f
        val imageBytes = if (color != null) icon.tinted(color) else icon
        val image =
          Image(ImageDataFactory.create(imageBytes))
            .setWidth(CreatePdfSettings.LABEL_ICON_SIZE)
            .setHeight(CreatePdfSettings.LABEL_ICON_SIZE)
            .setMarginRight(CreatePdfSettings.LABEL_ICON_SPACING)
        image.setProperty(
          Property.INLINE_VERTICAL_ALIGNMENT,
          InlineVerticalAlignment(InlineVerticalAlignmentType.FIXED, capHeightCenter - CreatePdfSettings.LABEL_ICON_SIZE / 2f),
        )
        paragraph.setProperty(Property.RENDERING_MODE, RenderingMode.HTML_MODE)
        paragraph.add(image)
      }
      if (value != null) {
        paragraph.add(value)
      }
      return paragraph
    }

    private fun ByteArray.tinted(color: DeviceRgb): ByteArray {
      val source = BitmapFactory.decodeByteArray(this, 0, size) ?: return this
      val tinted = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
      val rgb = color.colorValue
      val tint =
        android.graphics.Color.rgb(
          (rgb[0] * 255).roundToInt(),
          (rgb[1] * 255).roundToInt(),
          (rgb[2] * 255).roundToInt(),
        )
      val paint = Paint().apply { colorFilter = PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_IN) }
      AndroidCanvas(tinted).drawBitmap(source, 0f, 0f, paint)
      return ByteArrayOutputStream().use { stream ->
        tinted.compress(Bitmap.CompressFormat.PNG, 100, stream)
        stream.toByteArray()
      }
    }

    private fun textCell(
      paragraph: Paragraph,
      colspan: Int = 1,
      paddingTop: Float = 0f,
      paddingBottom: Float = 0f,
      keepWithNext: Boolean = false,
    ): Cell =
      Cell(1, colspan)
        .setBorder(Border.NO_BORDER)
        .setPadding(0f)
        .setPaddingTop(paddingTop)
        .setPaddingBottom(paddingBottom)
        .setVerticalAlignment(VerticalAlignment.TOP)
        .setKeepWithNext(keepWithNext)
        .add(paragraph)

    private fun Canvas.addFooter() {
      val text = context.resources.getString(CopyR.string.export_pdf_footer)
      val footerParagraph =
        Paragraph(text)
          .setFontSize(CreatePdfSettings.FOOTER_TEXT_SIZE)
          .setFontColor(CreatePdfSettings.FOOTER_TEXT_COLOR)
      showTextAligned(
        footerParagraph,
        CreatePdfSettings.PAGE_SPACING,
        CreatePdfSettings.PAGE_SPACING,
        TextAlignment.LEFT,
      )
    }

    private fun Canvas.addPageNumber(
      page: PdfPage,
      currentPage: Int,
      numberOfPages: Int,
    ) {
      val text = context.resources.getString(CopyR.string.export_pdf_page, currentPage, numberOfPages)
      val pageFooterParagraph =
        Paragraph(text)
          .setFontSize(CreatePdfSettings.FOOTER_TEXT_SIZE)
          .setFontColor(CreatePdfSettings.FOOTER_TEXT_COLOR)
      showTextAligned(
        pageFooterParagraph,
        page.pageSize.width - CreatePdfSettings.PAGE_SPACING,
        CreatePdfSettings.PAGE_SPACING,
        TextAlignment.RIGHT,
      )
    }
  }

private fun Int.toDeviceRgb(): DeviceRgb {
  val r = (this shr 16) and 0xFF
  val g = (this shr 8) and 0xFF
  val b = this and 0xFF
  return DeviceRgb(r, g, b)
}
