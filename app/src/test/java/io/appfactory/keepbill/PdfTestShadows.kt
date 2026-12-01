package io.appfactory.keepbill

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadow.api.Shadow
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter
import java.io.OutputStream

@Implements(PdfDocument::class)
class ShadowPdfDocumentStub {
    private val bitmaps = mutableListOf<Bitmap>()

    @Suppress("ktlint:standard:function-naming", "FunctionNaming")
    @Implementation
    fun __constructor__() = Unit

    @Implementation
    fun startPage(pageInfo: PdfDocument.PageInfo): PdfDocument.Page {
        val bitmap = Bitmap.createBitmap(pageInfo.pageWidth, pageInfo.pageHeight, Bitmap.Config.ARGB_8888)
        bitmaps += bitmap
        val canvas = Canvas(bitmap)
        return ReflectionHelpers.callConstructor(
            PdfDocument.Page::class.java,
            ClassParameter.from(Canvas::class.java, canvas),
            ClassParameter.from(PdfDocument.PageInfo::class.java, pageInfo),
        )
    }

    @Implementation
    fun finishPage(page: PdfDocument.Page) {
        check(page.info.pageWidth > 0)
    }

    @Implementation
    fun writeTo(out: OutputStream) {
        val payload = "%PDF-1.4\n%%KeepBillTestPdf\n" + "% keepbill archival pdf test payload\n".repeat(35)
        out.write(payload.toByteArray(Charsets.US_ASCII))
    }

    @Implementation
    fun close() {
        bitmaps.forEach { if (!it.isRecycled) it.recycle() }
        bitmaps.clear()
    }
}

@Implements(PdfRenderer::class)
class ShadowPdfRendererStub {
    private var pages: Int = 1

    @Suppress("ktlint:standard:function-naming", "FunctionNaming", "UNUSED_PARAMETER")
    @Implementation
    fun __constructor__(input: ParcelFileDescriptor) {
        pages = 1
    }

    @Implementation
    fun getPageCount(): Int = pages

    @Implementation
    fun openPage(
        @Suppress("UNUSED_PARAMETER") pageIndex: Int,
    ): PdfRenderer.Page = Shadow.newInstanceOf(PdfRenderer.Page::class.java)

    @Implementation
    fun close() = Unit
}

@Implements(PdfRenderer.Page::class)
class ShadowPdfRendererPageStub {
    private var pageWidth: Int = 300
    private var pageHeight: Int = 400

    @Suppress("ktlint:standard:function-naming", "FunctionNaming", "UNUSED_PARAMETER")
    @Implementation
    fun __constructor__(renderer: PdfRenderer) {
        pageWidth = 300
        pageHeight = 400
    }

    @Implementation
    fun getWidth(): Int = pageWidth

    @Implementation
    fun getHeight(): Int = pageHeight

    @Implementation
    fun render(
        destination: Bitmap,
        @Suppress("UNUSED_PARAMETER") destClip: Rect?,
        @Suppress("UNUSED_PARAMETER") transform: Matrix?,
        @Suppress("UNUSED_PARAMETER") renderMode: Int,
    ) {
        val canvas = Canvas(destination)
        canvas.drawColor(Color.WHITE)
        val paint =
            Paint().apply {
                color = Color.BLACK
                textSize = 18f
            }
        canvas.drawText("BEST BUY RECEIPT", 24f, 60f, paint)
    }

    @Implementation
    fun close() = Unit
}
