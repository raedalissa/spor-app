package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.FileOutputStream

object QrCodeTools {

  fun generateQrBitmap(payload: String, sizePx: Int = 560): Bitmap? {
    if (payload.isBlank() || sizePx <= 0) return null
    return runCatching {
      val hints =
        mapOf(
          EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
          EncodeHintType.MARGIN to 2,
          EncodeHintType.CHARACTER_SET to "UTF-8",
        )
      val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
      val width = matrix.width
      val height = matrix.height
      val pixels = IntArray(width * height)
      val darkNavy = 0xFF0A285B.toInt()
      val white = Color.WHITE
      for (y in 0 until height) {
        val offset = y * width
        for (x in 0 until width) {
          pixels[offset + x] = if (matrix[x, y]) darkNavy else white
        }
      }
      Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
        setPixels(pixels, 0, width, 0, 0, width, height)
      }
    }.getOrNull()
  }

  fun buildPrintableQrPosterBitmap(
    academyName: String,
    title: String,
    subtitle: String,
    payload: String,
    widthPx: Int = 900,
    heightPx: Int = 1140,
  ): Bitmap {
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.WHITE)

    val headerPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF144A9A.toInt()
        style = Paint.Style.FILL
      }
    canvas.drawRect(0f, 0f, widthPx.toFloat(), 210f, headerPaint)

    val academyPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 42f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
    canvas.drawText(academyName.take(40), widthPx / 2f, 92f, academyPaint)

    val titlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE6EFFC.toInt()
        textSize = 34f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
    canvas.drawText(title.take(40), widthPx / 2f, 162f, titlePaint)

    val cardBorderPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFD9E3F0.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 4f
      }
    val qrCardRect = RectF(90f, 260f, widthPx - 90f, 940f)
    canvas.drawRoundRect(qrCardRect, 32f, 32f, cardBorderPaint)

    val qrBitmap = generateQrBitmap(payload, sizePx = 620)
    if (qrBitmap != null) {
      val qrTarget = Rect(140, 290, widthPx - 140, 910)
      canvas.drawBitmap(qrBitmap, null, qrTarget, null)
      qrBitmap.recycle()
    }

    val subPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF132033.toInt()
        textSize = 28f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
      }
    canvas.drawText(subtitle.take(60), widthPx / 2f, 1020f, subPaint)

    return bitmap
  }

  fun writeQrPosterPngToUri(
    context: Context,
    uri: Uri,
    academyName: String,
    title: String,
    subtitle: String,
    payload: String,
  ): Result<Unit> = runCatching {
    val poster =
      buildPrintableQrPosterBitmap(
        academyName = academyName,
        title = title,
        subtitle = subtitle,
        payload = payload,
      )
    try {
      val stream =
        context.contentResolver.openOutputStream(uri)
          ?: throw IllegalStateException("Unable to open destination URI")
      stream.use { out ->
        check(poster.compress(Bitmap.CompressFormat.PNG, 100, out)) {
          "PNG compression failed"
        }
      }
    } finally {
      poster.recycle()
    }
  }

  fun printQrPoster(
    context: Context,
    jobName: String,
    academyName: String,
    title: String,
    subtitle: String,
    payload: String,
  ): Boolean {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
    val adapter =
      object : PrintDocumentAdapter() {
        private var currentAttributes: PrintAttributes? = null

        override fun onLayout(
          oldAttributes: PrintAttributes?,
          newAttributes: PrintAttributes,
          cancellationSignal: CancellationSignal?,
          callback: LayoutResultCallback,
          extras: Bundle?,
        ) {
          if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
          }
          currentAttributes = newAttributes
          val info =
            PrintDocumentInfo.Builder(jobName)
              .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
              .setPageCount(1)
              .build()
          callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
          pages: Array<out PageRange>,
          destination: ParcelFileDescriptor,
          cancellationSignal: CancellationSignal?,
          callback: WriteResultCallback,
        ) {
          val attrs =
            currentAttributes
              ?: PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .build()
          val pdfDoc = PrintedPdfDocument(context, attrs)
          val poster =
            buildPrintableQrPosterBitmap(
              academyName = academyName,
              title = title,
              subtitle = subtitle,
              payload = payload,
            )
          try {
            if (cancellationSignal?.isCanceled == true) {
              callback.onWriteCancelled()
              return
            }
            val page = pdfDoc.startPage(0)
            val canvas = page.canvas
            val margin = 36f
            val availW = canvas.width - margin * 2f
            val availH = canvas.height - margin * 2f
            val scale = minOf(availW / poster.width.toFloat(), availH / poster.height.toFloat())
            val drawW = poster.width * scale
            val drawH = poster.height * scale
            val left = (canvas.width - drawW) / 2f
            val top = (canvas.height - drawH) / 2f
            val destRect = RectF(left, top, left + drawW, top + drawH)
            canvas.drawBitmap(poster, null, destRect, null)
            pdfDoc.finishPage(page)
            FileOutputStream(destination.fileDescriptor).use { out ->
              pdfDoc.writeTo(out)
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
          } catch (e: Exception) {
            callback.onWriteFailed(e.message)
          } finally {
            poster.recycle()
            pdfDoc.close()
          }
        }
      }
    printManager.print(jobName, adapter, null)
    return true
  }
}
