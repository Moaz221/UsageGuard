package com.example.usageguard.utils

import android.content.Context
import android.graphics.pdf.PdfDocument
import com.example.usageguard.data.model.UsageReportData
import com.example.usageguard.utils.pdf.PdfStyleKit
import com.example.usageguard.utils.pdf.pages.CategoriesPage
import com.example.usageguard.utils.pdf.pages.CoverPage
import com.example.usageguard.utils.pdf.pages.DailyTrendsPage
import com.example.usageguard.utils.pdf.pages.InsightsPage
import com.example.usageguard.utils.pdf.pages.SummaryPage
import com.example.usageguard.utils.pdf.pages.TopAppsPage
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 📄 PdfReportGenerator - مولّد تقارير UsageGuard الفخم
 * 
 * يولّد تقرير PDF من 6 صفحات:
 * 1. Cover (غلاف)
 * 2. Summary (ملخص تنفيذي)
 * 3. Daily Trends (ترندات يومية)
 * 4. Top Apps (أعلى التطبيقات)
 * 5. Categories (فئات)
 * 6. Insights (رؤى ذكية)
 */
class PdfReportGenerator(private val context: Context) {

    /**
     * Configuration للتقرير
     */
    data class ReportOptions(
        val includeCover: Boolean = true,
        val includeSummary: Boolean = true,
        val includeDailyTrends: Boolean = true,
        val includeTopApps: Boolean = true,
        val includeCategories: Boolean = true,
        val includeInsights: Boolean = true
    ) {
        fun pageCount(): Int = listOf(
            includeCover, includeSummary, includeDailyTrends,
            includeTopApps, includeCategories, includeInsights
        ).count { it }
    }

    /**
     * توليد التقرير
     */
    suspend fun generateReport(
        data: UsageReportData,
        options: ReportOptions = ReportOptions()
    ): File {
        val pdfDocument = PdfDocument()
        val fonts = PdfStyleKit.Fonts(context)
        val totalPages = options.pageCount()
        var pageNumber = 0

        // ═══ Page 1: Cover ═══
        if (options.includeCover) {
            pageNumber++
            createPage(pdfDocument, pageNumber) { canvas ->
                CoverPage.draw(canvas, data, fonts)
            }
        }

        // ═══ Page 2: Summary ═══
        if (options.includeSummary) {
            pageNumber++
            createPage(pdfDocument, pageNumber) { canvas ->
                SummaryPage.draw(canvas, data, fonts, pageNumber, totalPages)
            }
        }

        // ═══ Page 3: Daily Trends ═══
        if (options.includeDailyTrends) {
            pageNumber++
            createPage(pdfDocument, pageNumber) { canvas ->
                DailyTrendsPage.draw(canvas, data, fonts, pageNumber, totalPages)
            }
        }

        // ═══ Page 4: Top Apps ═══
        if (options.includeTopApps) {
            pageNumber++
            createPage(pdfDocument, pageNumber) { canvas ->
                TopAppsPage.draw(canvas, data, fonts, pageNumber, totalPages)
            }
        }

        // ═══ Page 5: Categories ═══
        if (options.includeCategories) {
            pageNumber++
            createPage(pdfDocument, pageNumber) { canvas ->
                CategoriesPage.draw(canvas, data, fonts, pageNumber, totalPages)
            }
        }

        // ═══ Page 6: Insights ═══
        if (options.includeInsights) {
            pageNumber++
            createPage(pdfDocument, pageNumber) { canvas ->
                InsightsPage.draw(canvas, data, fonts, pageNumber, totalPages)
            }
        }

        // ═══ Save ═══
        val fileName = "UsageGuard_Report_${formatFileDate()}.pdf"
        val file = File(context.cacheDir, fileName)
        FileOutputStream(file).use { pdfDocument.writeTo(it) }
        pdfDocument.close()

        return file
    }

    /**
     * Helper لإنشاء صفحة
     */
    private inline fun createPage(
        document: PdfDocument,
        pageNumber: Int,
        drawBlock: (android.graphics.Canvas) -> Unit
    ) {
        val pageInfo = PdfDocument.PageInfo.Builder(
            PdfStyleKit.PAGE_WIDTH,
            PdfStyleKit.PAGE_HEIGHT,
            pageNumber
        ).create()
        val page = document.startPage(pageInfo)
        page.canvas.drawColor(PdfStyleKit.Colors.BG_WHITE)
        drawBlock(page.canvas)
        document.finishPage(page)
    }

    private fun formatFileDate(): String {
        return SimpleDateFormat("yyyy_MM_dd_HHmm", Locale.getDefault()).format(Date())
    }
}
