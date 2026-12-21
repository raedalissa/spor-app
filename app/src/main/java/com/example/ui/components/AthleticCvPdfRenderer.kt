package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint

private sealed interface CvFlowItem {
  val height: Float
}

private data class CvSectionHeaderItem(
  val title: String,
  val layout: StaticLayout,
) : CvFlowItem {
  override val height: Float = layout.height + 16f
}

private data class CvInfoPairRowItem(
  val leftField: CvInfoField?,
  val rightField: CvInfoField?,
  val leftLayout: StaticLayout?,
  val rightLayout: StaticLayout?,
  val rowHeight: Float,
) : CvFlowItem {
  override val height: Float = rowHeight
}

private data class CvTableHeaderItem(
  val columns: List<CvTableColumn>,
  val colLayouts: List<StaticLayout>,
  val rowHeight: Float,
) : CvFlowItem {
  override val height: Float = rowHeight
}

private data class CvTableDataRowItem(
  val columns: List<CvTableColumn>,
  val headerRepeat: CvTableHeaderItem,
  val cellLayouts: List<StaticLayout>,
  val rowHeight: Float,
  val striped: Boolean,
) : CvFlowItem {
  override val height: Float = rowHeight
}

private data class CvFinancialCardItem(
  val metrics: List<CvKpiItem>,
) : CvFlowItem {
  override val height: Float = 52f
}

private data class CvBodyLineItem(
  val layout: StaticLayout,
  val striped: Boolean,
) : CvFlowItem {
  override val height: Float = layout.height + 7f
}

private data class CvSpacerItem(
  override val height: Float = 10f,
) : CvFlowItem

/**
 * High-contrast Athletic CV PDF renderer matching the YAVUZ27 dark+gold reference template:
 * - Curved dark header banner (#111827) with gold curve accent (#D4AF37)
 * - Circular gold-ringed portrait photo (center-cropped, never distorted) or initials fallback
 * - Quick identity box (name, subtitle, status pill, isolated metadata chips)
 * - 4 balanced KPI metric cards
 * - Two-column info grid (empty fields omitted, rows never split)
 * - Structured tables (Courses/Groups, Activity, Financial Summary) with repeating headers
 * - Non-overlapping footer with YAVUZ27 identity, generation date, and page numbers
 * - Never shrinks font to force a single page; high contrast for both color and B&W printing
 */
object AthleticCvPdfRenderer {
  private val COLOR_OBSIDIAN = Color.parseColor("#111827")
  private val COLOR_OBSIDIAN_SOFT = Color.parseColor("#1F2937")
  private val COLOR_GOLD = Color.parseColor("#D4AF37")
  private val COLOR_GOLD_DARK = Color.parseColor("#8C620E")
  private val COLOR_GOLD_TINT = Color.parseColor("#FEF3C7")
  private val COLOR_SURFACE = Color.parseColor("#F8FAFC")
  private val COLOR_STRIPE = Color.parseColor("#F1F5F9")
  private val COLOR_BORDER = Color.parseColor("#CBD5E1")
  private val COLOR_TEXT_PRIMARY = Color.parseColor("#0F172A")
  private val COLOR_TEXT_SECONDARY = Color.parseColor("#475569")
  private val COLOR_TEXT_MUTED = Color.parseColor("#64748B")
  private val COLOR_BANNER_META = Color.parseColor("#E2E8F0")

  private const val MARGIN_H = 30f
  private const val MARGIN_TOP = 20f
  private const val MARGIN_BOTTOM = 40f
  private const val FOOTER_SAFE_GAP = 14f

  private data class CvLayoutPlan(
    val contentWidth: Int,
    val firstPageHeaderHeight: Float,
    val nextPageHeaderHeight: Float,
    val pages: List<List<CvFlowItem>>,
  )

  private fun buildLayout(
    text: String,
    paint: TextPaint,
    width: Int,
    isRtl: Boolean,
    alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
  ): StaticLayout {
    val clean = text.ifBlank { " " }
    return StaticLayout.Builder
      .obtain(clean, 0, clean.length, paint, width.coerceAtLeast(48))
      .setAlignment(alignment)
      .setTextDirection(if (isRtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
      .setLineSpacing(2.2f, 1.05f)
      .setIncludePad(false)
      .build()
  }

  private fun makePaints(): CvPaints = CvPaints()

  private class CvPaints {
    val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_PRIMARY
      textSize = 15.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_SECONDARY
      textSize = 9.5f
    }
    val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_OBSIDIAN
      textSize = 10.8f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_PRIMARY
      textSize = 9.0f
    }
    val infoLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_MUTED
      textSize = 7.8f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val infoValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_PRIMARY
      textSize = 9.2f
    }
    val tableHeaderTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 8.4f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val tableCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_PRIMARY
      textSize = 8.4f
    }
    val bannerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 14.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bannerBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_GOLD
      textSize = 9.4f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bannerDatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_BANNER_META
      textSize = 8.5f
    }
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_SECONDARY
      textSize = 8.2f
      textAlign = Paint.Align.CENTER
    }
    val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_GOLD_TINT
      style = Paint.Style.FILL
    }
    val pillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_GOLD_DARK
      style = Paint.Style.STROKE
      strokeWidth = 0.7f
    }
    val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_GOLD_DARK
      textSize = 8.1f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val kpiValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_OBSIDIAN
      textSize = 12f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    val kpiLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_SECONDARY
      textSize = 7.7f
      textAlign = Paint.Align.CENTER
    }
    val obsidianFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_OBSIDIAN
      style = Paint.Style.FILL
    }
    val goldFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_GOLD
      style = Paint.Style.FILL
    }
    val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_GOLD
      style = Paint.Style.STROKE
      strokeWidth = 2.6f
    }
    val goldAccentStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_GOLD
      style = Paint.Style.STROKE
      strokeWidth = 3.0f
    }
    val surfaceFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_SURFACE
      style = Paint.Style.FILL
    }
    val stripeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_STRIPE
      style = Paint.Style.FILL
    }
    val borderStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_BORDER
      style = Paint.Style.STROKE
      strokeWidth = 0.8f
    }
    val initialsBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_OBSIDIAN_SOFT
      style = Paint.Style.FILL
    }
    val initialsText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_GOLD
      textSize = 21f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    val avatarWhiteRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      style = Paint.Style.STROKE
      strokeWidth = 2.2f
    }
  }

  private fun computeColumnWidths(columns: List<CvTableColumn>, totalWidth: Int, isRtl: Boolean): List<Int> {
    val safeSum = columns.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(0.01f)
    val widths = columns.map { ((it.weight / safeSum) * totalWidth).toInt().coerceAtLeast(38) }
    val ordered = if (isRtl) widths.reversed() else widths
    return ordered
  }

  private fun buildTableHeaderItem(
    columns: List<CvTableColumn>,
    contentWidth: Int,
    isRtl: Boolean,
    paints: CvPaints,
  ): CvTableHeaderItem {
    val orderedCols = if (isRtl) columns.reversed() else columns
    val colWidths = computeColumnWidths(columns, contentWidth, isRtl)
    val layouts =
      orderedCols.mapIndexed { idx, col ->
        buildLayout(col.title, paints.tableHeaderTextPaint, colWidths[idx] - 10, isRtl)
      }
    val maxH = (layouts.maxOfOrNull { it.height } ?: 12) + 12f
    return CvTableHeaderItem(columns = orderedCols, colLayouts = layouts, rowHeight = maxH.coerceAtLeast(22f))
  }

  private fun estimateHeaderHeight(
    cvHeader: CvHeaderMetadata,
    contentWidth: Int,
    isRtl: Boolean,
    paints: CvPaints,
  ): Float {
    val bannerH = 66f
    val avatarSpace = 82
    val textW = (contentWidth - avatarSpace - 30).coerceAtLeast(120)
    val nameH = buildLayout(cvHeader.fullName, paints.namePaint, textW, isRtl).height
    val subH = buildLayout(cvHeader.subtitle, paints.subPaint, textW, isRtl).height
    val metaH = if (cvHeader.metaChips.isNotEmpty() || cvHeader.statusLabel.isNotBlank()) 22f else 0f
    val quickInfoH = maxOf(76f, nameH + subH + metaH + 24f)
    val kpiH = if (cvHeader.kpis.isNotEmpty()) 54f else 0f
    return bannerH + 10f + quickInfoH + (if (kpiH > 0f) kpiH + 10f else 0f) + 8f
  }

  private fun planLayout(
    pageWidth: Int,
    pageHeight: Int,
    report: StructuredPdfReport,
    paints: CvPaints,
  ): CvLayoutPlan {
    val cvHeader = requireNotNull(report.cvHeader)
    val isRtl = report.isRtl
    val contentWidth = (pageWidth - MARGIN_H * 2).toInt().coerceAtLeast(220)
    val firstPageHeaderHeight = estimateHeaderHeight(cvHeader, contentWidth, isRtl, paints)
    val nextPageHeaderHeight = 40f

    val items = mutableListOf<CvFlowItem>()

    // 1. Two-column info grid (empty fields omitted cleanly)
    val nonEmptyFields = report.infoFields.filter { it.label.isNotBlank() && it.value.isNotBlank() }
    if (nonEmptyFields.isNotEmpty()) {
      val sectionTitle = report.infoSectionTitle.ifBlank { cvHeader.badgeLabel }
      items += CvSectionHeaderItem(sectionTitle, buildLayout(sectionTitle, paints.sectionPaint, contentWidth - 24, isRtl))
      val colGap = 10
      val colW = (contentWidth - colGap) / 2
      nonEmptyFields.chunked(2).forEach { pair ->
        val first = pair[0]
        val second = pair.getOrNull(1)
        val firstText = "${first.label}\n${first.value}"
        val secondText = second?.let { "${it.label}\n${it.value}" }
        val firstLayout = buildLayout(firstText, paints.infoValuePaint, colW - 18, isRtl)
        val secondLayout = secondText?.let { buildLayout(it, paints.infoValuePaint, colW - 18, isRtl) }
        val rowH = maxOf(firstLayout.height, secondLayout?.height ?: 0) + 18f
        items += CvInfoPairRowItem(
          leftField = if (isRtl) second else first,
          rightField = if (isRtl) first else second,
          leftLayout = if (isRtl) secondLayout else firstLayout,
          rightLayout = if (isRtl) firstLayout else secondLayout,
          rowHeight = rowH.coerceAtLeast(34f),
        )
      }
      items += CvSpacerItem(10f)
    }

    // 2. Structured Tables (Courses & Groups, Documents, Activity, etc.)
    report.tables.forEach { table ->
      items += CvSectionHeaderItem(table.sectionTitle, buildLayout(table.sectionTitle, paints.sectionPaint, contentWidth - 24, isRtl))
      if (table.rows.isEmpty()) {
        items += CvBodyLineItem(buildLayout(table.emptyMessage, paints.bodyPaint, contentWidth - 18, isRtl), striped = false)
      } else {
        val headerItem = buildTableHeaderItem(table.columns, contentWidth, isRtl, paints)
        val colWidths = computeColumnWidths(table.columns, contentWidth, isRtl)
        items += headerItem
        table.rows.forEachIndexed { rowIdx, row ->
          val orderedCells = if (isRtl) row.cells.reversed() else row.cells
          val cellLayouts =
            headerItem.columns.indices.map { cIdx ->
              val txt = orderedCells.getOrElse(cIdx) { "-" }.ifBlank { "-" }
              buildLayout(txt, paints.tableCellPaint, colWidths[cIdx] - 10, isRtl)
            }
          val rowH = (cellLayouts.maxOfOrNull { it.height } ?: 12) + 10f
          items += CvTableDataRowItem(
            columns = headerItem.columns,
            headerRepeat = headerItem,
            cellLayouts = cellLayouts,
            rowHeight = rowH.coerceAtLeast(20f),
            striped = rowIdx % 2 == 1,
          )
        }
      }
      items += CvSpacerItem(10f)
    }

    // 3. Brief Financial Summary Block (ONLY present when enabled and authorized)
    report.financialSummary?.let { fin ->
      items += CvSectionHeaderItem(fin.sectionTitle, buildLayout(fin.sectionTitle, paints.sectionPaint, contentWidth - 24, isRtl))
      if (fin.metrics.isNotEmpty()) {
        items += CvFinancialCardItem(fin.metrics.take(4))
      }
      if (fin.rows.isNotEmpty() && fin.columns.isNotEmpty()) {
        val headerItem = buildTableHeaderItem(fin.columns, contentWidth, isRtl, paints)
        val colWidths = computeColumnWidths(fin.columns, contentWidth, isRtl)
        items += headerItem
        fin.rows.forEachIndexed { rowIdx, row ->
          val orderedCells = if (isRtl) row.cells.reversed() else row.cells
          val cellLayouts =
            headerItem.columns.indices.map { cIdx ->
              val txt = orderedCells.getOrElse(cIdx) { "-" }.ifBlank { "-" }
              buildLayout(txt, paints.tableCellPaint, colWidths[cIdx] - 10, isRtl)
            }
          val rowH = (cellLayouts.maxOfOrNull { it.height } ?: 12) + 10f
          items += CvTableDataRowItem(
            columns = headerItem.columns,
            headerRepeat = headerItem,
            cellLayouts = cellLayouts,
            rowHeight = rowH.coerceAtLeast(20f),
            striped = rowIdx % 2 == 1,
          )
        }
      }
      items += CvSpacerItem(10f)
    }

    // 4. Remaining structured sections (only if report supplied sections not already in tables/info)
    if (report.infoFields.isEmpty() && report.tables.isEmpty() && report.financialSummary == null) {
      report.sections.forEach { sec ->
        items += CvSectionHeaderItem(sec.title, buildLayout(sec.title, paints.sectionPaint, contentWidth - 24, isRtl))
        sec.lines.forEachIndexed { idx, line ->
          items += CvBodyLineItem(buildLayout(line, paints.bodyPaint, contentWidth - 18, isRtl), striped = idx % 2 == 1)
        }
        items += CvSpacerItem(9f)
      }
    } else if (report.extraNarrativeSections.isNotEmpty()) {
      report.extraNarrativeSections.forEach { sec ->
        items += CvSectionHeaderItem(sec.title, buildLayout(sec.title, paints.sectionPaint, contentWidth - 24, isRtl))
        sec.lines.forEachIndexed { idx, line ->
          items += CvBodyLineItem(buildLayout(line, paints.bodyPaint, contentWidth - 18, isRtl), striped = idx % 2 == 1)
        }
        items += CvSpacerItem(9f)
      }
    }

    // Paginate cleanly without shrinking font, preventing split cards/rows, orphan headers, and repeating table headers.
    val pages = mutableListOf<List<CvFlowItem>>()
    var current = mutableListOf<CvFlowItem>()
    val firstMax = (pageHeight - MARGIN_TOP - MARGIN_BOTTOM - FOOTER_SAFE_GAP - firstPageHeaderHeight).coerceAtLeast(110f)
    val nextMax = (pageHeight - MARGIN_TOP - MARGIN_BOTTOM - FOOTER_SAFE_GAP - nextPageHeaderHeight).coerceAtLeast(150f)
    var used = 0f
    var isFirst = true

    items.forEachIndexed { idx, item ->
      val limit = if (isFirst) firstMax else nextMax
      val requiredH =
        when {
          item is CvSectionHeaderItem && idx + 1 < items.size -> {
            val next = items[idx + 1]
            if (next is CvTableHeaderItem && idx + 2 < items.size && items[idx + 2] is CvTableDataRowItem) {
              item.height + next.height + items[idx + 2].height
            } else {
              item.height + next.height
            }
          }
          item is CvTableHeaderItem && idx + 1 < items.size && items[idx + 1] is CvTableDataRowItem ->
            item.height + items[idx + 1].height
          else -> item.height
        }

      if (used + requiredH > limit && current.isNotEmpty()) {
        pages += current
        current = mutableListOf()
        used = 0f
        isFirst = false
        // Repeat table header automatically when a table continues on the next page.
        if (item is CvTableDataRowItem) {
          current += item.headerRepeat
          used += item.headerRepeat.height
        }
      }
      if (!(current.isEmpty() && item is CvSpacerItem)) {
        current += item
        used += item.height
      }
    }
    if (current.isNotEmpty() || pages.isEmpty()) {
      pages += current
    }

    return CvLayoutPlan(
      contentWidth = contentWidth,
      firstPageHeaderHeight = firstPageHeaderHeight,
      nextPageHeaderHeight = nextPageHeaderHeight,
      pages = pages,
    )
  }

  fun countPages(report: StructuredPdfReport, pageWidth: Int = 595, pageHeight: Int = 842): Int =
    planLayout(pageWidth, pageHeight, report, makePaints()).pages.size

  fun renderDocument(
    pdfDoc: PdfDocument,
    pageWidth: Int,
    pageHeight: Int,
    report: StructuredPdfReport,
    logoBitmap: Bitmap? = null,
    avatarBitmap: Bitmap? = null,
  ) {
    val cvHeader = requireNotNull(report.cvHeader)
    val paints = makePaints()
    val plan = planLayout(pageWidth, pageHeight, report, paints)
    val contentWidth = plan.contentWidth
    val totalPages = plan.pages.size
    val isRtl = report.isRtl

    plan.pages.forEachIndexed { pageIndex, items ->
      val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
      val page = pdfDoc.startPage(pageInfo)
      val canvas = page.canvas
      var y = MARGIN_TOP

      if (pageIndex == 0) {
        y = drawFirstPageHeader(canvas, pageWidth, contentWidth, y, cvHeader, isRtl, logoBitmap, avatarBitmap, paints)
      } else {
        y = drawCompactPageHeader(canvas, pageWidth, y, cvHeader, isRtl, paints)
      }

      val colGap = 10f
      val infoColW = (contentWidth - colGap) / 2f

      items.forEach { item ->
        when (item) {
          is CvSectionHeaderItem -> {
            val boxBottom = y + item.layout.height + 8f
            val rect = RectF(MARGIN_H, y, pageWidth - MARGIN_H, boxBottom)
            canvas.drawRoundRect(rect, 5f, 5f, paints.surfaceFill)
            canvas.drawRoundRect(rect, 5f, 5f, paints.borderStroke)
            if (isRtl) {
              canvas.drawRect(pageWidth - MARGIN_H - 4.5f, y + 1.5f, pageWidth - MARGIN_H, boxBottom - 1.5f, paints.goldFill)
            } else {
              canvas.drawRect(MARGIN_H, y + 1.5f, MARGIN_H + 4.5f, boxBottom - 1.5f, paints.goldFill)
            }
            val textX = if (isRtl) MARGIN_H + 8f else MARGIN_H + 12f
            canvas.save()
            canvas.translate(textX, y + 4f)
            item.layout.draw(canvas)
            canvas.restore()
            y = boxBottom + 6f
          }
          is CvInfoPairRowItem -> {
            val leftRect = RectF(MARGIN_H, y, MARGIN_H + infoColW, y + item.rowHeight - 4f)
            val rightRect = RectF(MARGIN_H + infoColW + colGap, y, pageWidth - MARGIN_H, y + item.rowHeight - 4f)
            if (item.leftField != null && item.leftLayout != null) {
              canvas.drawRoundRect(leftRect, 5f, 5f, paints.surfaceFill)
              canvas.drawRoundRect(leftRect, 5f, 5f, paints.borderStroke)
              canvas.save()
              canvas.translate(leftRect.left + 9f, leftRect.top + 6f)
              item.leftLayout.draw(canvas)
              canvas.restore()
            }
            if (item.rightField != null && item.rightLayout != null) {
              canvas.drawRoundRect(rightRect, 5f, 5f, paints.surfaceFill)
              canvas.drawRoundRect(rightRect, 5f, 5f, paints.borderStroke)
              canvas.save()
              canvas.translate(rightRect.left + 9f, rightRect.top + 6f)
              item.rightLayout.draw(canvas)
              canvas.restore()
            }
            y += item.rowHeight
          }
          is CvTableHeaderItem -> {
            val colWidths = computeColumnWidths(item.columns, contentWidth, isRtl = false)
            val rect = RectF(MARGIN_H, y, pageWidth - MARGIN_H, y + item.rowHeight)
            canvas.drawRoundRect(rect, 4f, 4f, paints.obsidianFill)
            canvas.drawRect(MARGIN_H + 2f, y + item.rowHeight - 2f, pageWidth - MARGIN_H - 2f, y + item.rowHeight, paints.goldFill)
            var x = MARGIN_H
            item.colLayouts.forEachIndexed { idx, layout ->
              val w = colWidths[idx].toFloat()
              canvas.save()
              canvas.translate(x + 5f, y + (item.rowHeight - layout.height) / 2f)
              layout.draw(canvas)
              canvas.restore()
              x += w
            }
            y += item.rowHeight
          }
          is CvTableDataRowItem -> {
            val colWidths = computeColumnWidths(item.columns, contentWidth, isRtl = false)
            val rect = RectF(MARGIN_H, y, pageWidth - MARGIN_H, y + item.rowHeight)
            if (item.striped) {
              canvas.drawRect(rect, paints.stripeFill)
            }
            canvas.drawRect(rect, paints.borderStroke)
            var x = MARGIN_H
            item.cellLayouts.forEachIndexed { idx, layout ->
              val w = colWidths[idx].toFloat()
              canvas.save()
              canvas.translate(x + 5f, y + (item.rowHeight - layout.height) / 2f)
              layout.draw(canvas)
              canvas.restore()
              if (idx > 0) {
                canvas.drawLine(x, y, x, y + item.rowHeight, paints.borderStroke)
              }
              x += w
            }
            y += item.rowHeight
          }
          is CvFinancialCardItem -> {
            drawKpiStrip(canvas, MARGIN_H, y, contentWidth, 44f, item.metrics, isRtl, paints)
            y += item.height
          }
          is CvBodyLineItem -> {
            if (item.striped) {
              canvas.drawRect(MARGIN_H + 2f, y - 1f, pageWidth - MARGIN_H - 2f, y + item.layout.height + 4f, paints.stripeFill)
            }
            canvas.save()
            canvas.translate(MARGIN_H + 8f, y + 1f)
            item.layout.draw(canvas)
            canvas.restore()
            y += item.height
          }
          is CvSpacerItem -> y += item.height
        }
      }

      // Non-overlapping footer with gold hairline, brand, generation date, and page counter.
      val footerTop = pageHeight - MARGIN_BOTTOM + 4f
      canvas.drawLine(MARGIN_H, footerTop, pageWidth - MARGIN_H, footerTop, paints.goldFill)
      val pageWord = if (isRtl) "صفحة" else "Sayfa"
      val footerText = "${cvHeader.brandTitle}  •  ${cvHeader.generatedDateIso}  •  $pageWord ${pageIndex + 1} / $totalPages"
      canvas.drawText(footerText, pageWidth / 2f, pageHeight - 17f, paints.footerPaint)

      pdfDoc.finishPage(page)
    }
  }

  private fun drawFirstPageHeader(
    canvas: Canvas,
    pageWidth: Int,
    contentWidth: Int,
    startY: Float,
    cvHeader: CvHeaderMetadata,
    isRtl: Boolean,
    logoBitmap: Bitmap?,
    avatarBitmap: Bitmap?,
    paints: CvPaints,
  ): Float {
    var y = startY
    val bannerHeight = 64f
    val bannerPath = Path().apply {
      moveTo(MARGIN_H, y + 10f)
      quadTo(MARGIN_H, y, MARGIN_H + 10f, y)
      lineTo(pageWidth - MARGIN_H - 10f, y)
      quadTo(pageWidth - MARGIN_H, y, pageWidth - MARGIN_H, y + 10f)
      lineTo(pageWidth - MARGIN_H, y + bannerHeight - 14f)
      quadTo(pageWidth / 2f, y + bannerHeight + 10f, MARGIN_H, y + bannerHeight - 14f)
      close()
    }
    canvas.drawPath(bannerPath, paints.obsidianFill)

    // Gold curved accent along the bottom edge of the dark banner
    val goldCurvePath = Path().apply {
      moveTo(MARGIN_H, y + bannerHeight - 14f)
      quadTo(pageWidth / 2f, y + bannerHeight + 10f, pageWidth - MARGIN_H, y + bannerHeight - 14f)
    }
    canvas.drawPath(goldCurvePath, paints.goldAccentStroke)

    val safeLogo = logoBitmap?.takeIf { !it.isRecycled }
    if (safeLogo != null) {
      val logoSize = 30f
      val logoX = if (isRtl) pageWidth - MARGIN_H - 14f - logoSize else MARGIN_H + 14f
      val dst = RectF(logoX, y + 12f, logoX + logoSize, y + 12f + logoSize)
      drawScaledFitBitmap(canvas, safeLogo, dst)
    }
    val logoOffset = if (safeLogo != null) 42f else 0f
    if (isRtl) {
      paints.bannerTitlePaint.textAlign = Paint.Align.RIGHT
      paints.bannerBadgePaint.textAlign = Paint.Align.RIGHT
      paints.bannerDatePaint.textAlign = Paint.Align.LEFT
      val rightX = pageWidth - MARGIN_H - 14f - logoOffset
      canvas.drawText(cvHeader.brandTitle, rightX, y + 24f, paints.bannerTitlePaint)
      canvas.drawText(cvHeader.badgeLabel, rightX, y + 40f, paints.bannerBadgePaint)
      canvas.drawText(cvHeader.generatedDateIso, MARGIN_H + 14f, y + 32f, paints.bannerDatePaint)
    } else {
      paints.bannerTitlePaint.textAlign = Paint.Align.LEFT
      paints.bannerBadgePaint.textAlign = Paint.Align.LEFT
      paints.bannerDatePaint.textAlign = Paint.Align.RIGHT
      val leftX = MARGIN_H + 14f + logoOffset
      canvas.drawText(cvHeader.brandTitle, leftX, y + 24f, paints.bannerTitlePaint)
      canvas.drawText(cvHeader.badgeLabel, leftX, y + 40f, paints.bannerBadgePaint)
      canvas.drawText(cvHeader.generatedDateIso, pageWidth - MARGIN_H - 14f, y + 32f, paints.bannerDatePaint)
    }
    y += bannerHeight + 10f

    // Quick Info Box with circular gold-ringed portrait OR monogram initials fallback
    val avatarSize = 64f
    val textW = (contentWidth - avatarSize.toInt() - 40).coerceAtLeast(120)
    val nameLayout = buildLayout(cvHeader.fullName, paints.namePaint, textW, isRtl)
    val subLayout = buildLayout(cvHeader.subtitle, paints.subPaint, textW, isRtl)
    val metaLine = cvHeader.metaChips.filter { it.isNotBlank() }.joinToString("  •  ")
    val metaH = if (metaLine.isNotBlank() || cvHeader.statusLabel.isNotBlank()) 22f else 0f
    val cardH = maxOf(78f, nameLayout.height + subLayout.height + metaH + 24f)
    val cardRect = RectF(MARGIN_H, y, pageWidth - MARGIN_H, y + cardH)
    canvas.drawRoundRect(cardRect, 8f, 8f, paints.surfaceFill)
    canvas.drawRoundRect(cardRect, 8f, 8f, paints.borderStroke)

    val avatarLeft = if (isRtl) pageWidth - MARGIN_H - 14f - avatarSize else MARGIN_H + 14f
    val avatarTop = y + (cardH - avatarSize) / 2f
    val cx = avatarLeft + avatarSize / 2f
    val cy = avatarTop + avatarSize / 2f
    val radius = avatarSize / 2f

    val safeAvatar = avatarBitmap?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
    if (safeAvatar != null) {
      val shader = BitmapShader(safeAvatar, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
      val matrix = Matrix()
      val scale = maxOf(avatarSize / safeAvatar.width.toFloat(), avatarSize / safeAvatar.height.toFloat())
      matrix.setScale(scale, scale)
      val dx = (avatarSize - safeAvatar.width * scale) / 2f
      val dy = (avatarSize - safeAvatar.height * scale) / 2f
      matrix.postTranslate(avatarLeft + dx, avatarTop + dy)
      shader.setLocalMatrix(matrix)
      val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
      canvas.drawCircle(cx, cy, radius, photoPaint)
    } else {
      canvas.drawCircle(cx, cy, radius, paints.initialsBg)
      val fm = paints.initialsText.fontMetrics
      val baseline = cy - (fm.ascent + fm.descent) / 2f
      canvas.drawText(cvHeader.initials, cx, baseline, paints.initialsText)
    }
    canvas.drawCircle(cx, cy, radius - 1.5f, paints.avatarWhiteRing)
    canvas.drawCircle(cx, cy, radius + 1f, paints.goldStroke)

    val textLeft = if (isRtl) MARGIN_H + 14f else avatarLeft + avatarSize + 14f
    canvas.save()
    canvas.translate(textLeft, y + 11f)
    nameLayout.draw(canvas)
    canvas.translate(0f, nameLayout.height + 4f)
    subLayout.draw(canvas)
    canvas.restore()

    val metaY = y + 11f + nameLayout.height + subLayout.height + 9f
    val statusW =
      if (cvHeader.statusLabel.isNotBlank()) (paints.pillTextPaint.measureText(cvHeader.statusLabel) + 18f).coerceAtMost(120f)
      else 0f
    if (statusW > 0f) {
      val pillLeft = if (isRtl) textLeft + textW - statusW else textLeft
      val pillRect = RectF(pillLeft, metaY, pillLeft + statusW, metaY + 16f)
      canvas.drawRoundRect(pillRect, 8f, 8f, paints.pillBgPaint)
      canvas.drawRoundRect(pillRect, 8f, 8f, paints.pillBorderPaint)
      canvas.drawText(cvHeader.statusLabel, pillLeft + 9f, metaY + 11f, paints.pillTextPaint)
    }
    if (metaLine.isNotBlank()) {
      val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT_SECONDARY
        textSize = 8.1f
      }
      val chipStartX = if (isRtl) textLeft else textLeft + statusW + (if (statusW > 0f) 8f else 0f)
      val chipW = (textW - statusW.toInt() - (if (statusW > 0f) 8 else 0)).coerceAtLeast(60)
      val metaLayout = buildLayout(metaLine, metaPaint, chipW, isRtl)
      canvas.save()
      canvas.translate(chipStartX, metaY + 3f)
      metaLayout.draw(canvas)
      canvas.restore()
    }
    y += cardH + 10f

    if (cvHeader.kpis.isNotEmpty()) {
      drawKpiStrip(canvas, MARGIN_H, y, contentWidth, 46f, cvHeader.kpis.take(4), isRtl, paints)
      y += 56f
    }
    return y
  }

  private fun drawCompactPageHeader(
    canvas: Canvas,
    pageWidth: Int,
    startY: Float,
    cvHeader: CvHeaderMetadata,
    isRtl: Boolean,
    paints: CvPaints,
  ): Float {
    val barH = 28f
    canvas.drawRoundRect(RectF(MARGIN_H, startY, pageWidth - MARGIN_H, startY + barH), 6f, 6f, paints.obsidianFill)
    canvas.drawRect(MARGIN_H + 4f, startY + barH - 2.2f, pageWidth - MARGIN_H - 4f, startY + barH, paints.goldFill)
    val label = "${cvHeader.brandTitle}  •  ${cvHeader.fullName}  •  ${cvHeader.badgeLabel}"
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 9.0f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
    }
    val x = if (isRtl) pageWidth - MARGIN_H - 12f else MARGIN_H + 12f
    canvas.drawText(label, x, startY + 17.5f, paint)
    return startY + barH + 12f
  }

  private fun drawKpiStrip(
    canvas: Canvas,
    startX: Float,
    startY: Float,
    contentWidth: Int,
    kpiHeight: Float,
    kpis: List<CvKpiItem>,
    isRtl: Boolean,
    paints: CvPaints,
  ) {
    val gap = 8f
    val count = kpis.size.coerceAtLeast(1)
    val kpiW = (contentWidth - gap * (count - 1)) / count
    val ordered = if (isRtl) kpis.reversed() else kpis
    ordered.forEachIndexed { idx, kpi ->
      val left = startX + idx * (kpiW + gap)
      val rect = RectF(left, startY, left + kpiW, startY + kpiHeight)
      canvas.drawRoundRect(rect, 6f, 6f, paints.surfaceFill)
      canvas.drawRoundRect(rect, 6f, 6f, paints.borderStroke)
      canvas.drawRect(left + 6f, startY, left + kpiW - 6f, startY + 2.8f, paints.goldFill)
      canvas.drawText(kpi.value.take(18), left + kpiW / 2f, startY + 22f, paints.kpiValuePaint)
      canvas.drawText(kpi.label.take(22), left + kpiW / 2f, startY + 36f, paints.kpiLabelPaint)
    }
  }

  private fun drawScaledFitBitmap(canvas: Canvas, bmp: Bitmap, dst: RectF) {
    if (bmp.width <= 0 || bmp.height <= 0) return
    val scale = minOf(dst.width() / bmp.width.toFloat(), dst.height() / bmp.height.toFloat())
    val drawW = bmp.width * scale
    val drawH = bmp.height * scale
    val left = dst.left + (dst.width() - drawW) / 2f
    val top = dst.top + (dst.height() - drawH) / 2f
    canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), null)
  }
}
