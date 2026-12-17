package ir.ghaam.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import ir.ghaam.app.data.ClassEntry
import ir.ghaam.app.data.StudyEntry
import ir.ghaam.app.ui.GhaamPalette

/** Creates readable, shareable report pages. A normal day produces one image; long reports are paginated. */
object ReportImageRenderer {
    private const val WIDTH = 1080
    private const val MARGIN = 64f
    private const val CONTENT_WIDTH = 952
    private const val MAX_CONTENT_Y = 2820f
    private const val FOOTER_HEIGHT = 130f

    private data class PreparedStudy(
        val subject: StaticLayout,
        val mode: StaticLayout,
        val description: StaticLayout?,
        val time: StaticLayout?,
        val duration: StaticLayout,
        val tests: StaticLayout?,
        val cardHeight: Float
    )

    private data class PreparedClass(
        val name: StaticLayout,
        val time: StaticLayout,
        val duration: StaticLayout,
        val cardHeight: Float
    )

    private data class PageBlock(
        val height: Float,
        val draw: (Canvas, Float) -> Unit,
        val isSection: Boolean = false,
        val sectionName: String? = null
    )

    fun renderPages(
        context: Context,
        dayEpoch: Long,
        studies: List<StudyEntry>,
        classes: List<ClassEntry>,
        palette: GhaamPalette,
        dark: Boolean
    ): List<Bitmap> {
        @Suppress("UNUSED_VARIABLE")
        val appContext = context.applicationContext

        val background = (if (dark) palette.darkBackground else palette.lightBackground).toArgb()
        val surface = (if (dark) palette.darkSurface else palette.lightSurface).toArgb()
        val card = (if (dark) palette.darkCard else palette.lightCard).toArgb()
        val primary = (if (dark) palette.darkPrimary else palette.lightPrimary).toArgb()
        val accent = (if (dark) palette.darkAccent else palette.lightAccent).toArgb()
        val mainText = (if (dark) palette.darkText else palette.lightText).toArgb()
        val muted = (if (dark) palette.darkMuted else palette.lightMuted).toArgb()

        val titlePaint = textPaint(54f, mainText, true)
        val continuationTitlePaint = textPaint(43f, mainText, true)
        val datePaint = textPaint(30f, mainText, false)
        val sectionPaint = textPaint(35f, mainText, true)
        val subjectPaint = textPaint(34f, mainText, true)
        val bodyPaint = textPaint(27f, muted, false)
        val smallPaint = textPaint(24f, muted, false)
        val strongPaint = textPaint(28f, primary, true)
        val footerPaint = textPaint(23f, mainText, true)

        fun textBlock(text: String, paint: TextPaint, spacing: Float = 22f, section: String? = null): PageBlock {
            val layout = makeLayout(text, paint, CONTENT_WIDTH)
            return PageBlock(
                height = layout.height + spacing,
                draw = { canvas, y -> drawPreparedLayout(canvas, layout, MARGIN, y) },
                isSection = section != null,
                sectionName = section
            )
        }

        fun emptyBlock(message: String, section: String): PageBlock = PageBlock(
            height = 132f,
            sectionName = section,
            draw = { canvas, y ->
                canvas.drawRoundRect(RectF(MARGIN, y, WIDTH - MARGIN, y + 100f), 24f, 24f, fillPaint(card))
                drawLayout(canvas, message, MARGIN + 28f, y + 31f, CONTENT_WIDTH - 56, bodyPaint)
            }
        )

        val preparedStudies = studies.mapIndexed { index, entry ->
            val subject = makeLayout("${(index + 1).toPersianDigits()}. ${entry.subject}", subjectPaint, CONTENT_WIDTH - 60)
            val modeText = if (entry.mode == "TEST") "نوع مطالعه: تستی" else "نوع مطالعه: تشریحی"
            val mode = makeLayout(modeText, strongPaint, CONTENT_WIDTH - 60)
            val description = entry.description.takeIf { it.isNotBlank() }?.let {
                makeLayout(it, bodyPaint, CONTENT_WIDTH - 72)
            }
            val time = if (entry.manualDurationMinutes == null) {
                makeLayout("بازه مطالعه: ${formatClock(entry.startMinute)} تا ${formatClock(entry.endMinute)}", bodyPaint, CONTENT_WIDTH - 60)
            } else null
            val duration = makeLayout("مدت مطالعه: ${formatMinutes(entry.durationMinutes)}", bodyPaint, CONTENT_WIDTH - 60)
            val tests = if (entry.mode == "TEST") {
                makeLayout("تعداد تست حل‌شده: ${(entry.testCount ?: 0).toPersianDigits()}", smallPaint, CONTENT_WIDTH - 60)
            } else null
            val cardHeight = 25f + subject.height + 8f + mode.height + 8f +
                (description?.height ?: 0f) + (if (description != null) 8f else 0f) +
                (time?.height ?: 0f) + (if (time != null) 7f else 0f) + duration.height +
                (if (tests != null) 7f + tests.height else 0f) + 25f
            PreparedStudy(subject, mode, description, time, duration, tests, cardHeight)
        }

        val preparedClasses = classes.mapIndexed { index, entry ->
            val name = makeLayout("${(index + 1).toPersianDigits()}. ${entry.name}", subjectPaint, CONTENT_WIDTH - 60)
            val time = makeLayout("زمان: ${formatClock(entry.startMinute)} تا ${formatClock(entry.endMinute)}", bodyPaint, CONTENT_WIDTH - 60)
            val duration = makeLayout("مدت کلاس: ${formatMinutes(entry.durationMinutes)}", bodyPaint, CONTENT_WIDTH - 60)
            val cardHeight = 25f + name.height + 9f + time.height + 7f + duration.height + 25f
            PreparedClass(name, time, duration, cardHeight)
        }

        val blocks = ArrayList<PageBlock>()
        blocks += textBlock("فعالیت‌های مطالعاتی", sectionPaint, spacing = 24f, section = "فعالیت‌های مطالعاتی")
        if (preparedStudies.isEmpty()) {
            blocks += emptyBlock("فعالیت مطالعاتی ثبت نشده است.", "فعالیت‌های مطالعاتی")
        } else {
            preparedStudies.forEach { prepared ->
                blocks += PageBlock(
                    height = prepared.cardHeight + 17f,
                    sectionName = "فعالیت‌های مطالعاتی",
                    draw = { canvas, y ->
                        canvas.drawRoundRect(RectF(MARGIN, y, WIDTH - MARGIN, y + prepared.cardHeight), 28f, 28f, fillPaint(card))
                        val x = MARGIN + 30f
                        var lineY = y + 25f
                        lineY += drawPreparedLayout(canvas, prepared.subject, x, lineY) + 8f
                        lineY += drawPreparedLayout(canvas, prepared.mode, x, lineY) + 8f
                        prepared.description?.let { lineY += drawPreparedLayout(canvas, it, x, lineY) + 8f }
                        prepared.time?.let { lineY += drawPreparedLayout(canvas, it, x, lineY) + 7f }
                        lineY += drawPreparedLayout(canvas, prepared.duration, x, lineY) + 7f
                        prepared.tests?.let { drawPreparedLayout(canvas, it, x, lineY) }
                    }
                )
            }
        }

        blocks += textBlock("کلاس‌ها", sectionPaint, spacing = 24f, section = "کلاس‌ها")
        if (preparedClasses.isEmpty()) {
            blocks += emptyBlock("کلاسی ثبت نشده است.", "کلاس‌ها")
        } else {
            preparedClasses.forEach { prepared ->
                blocks += PageBlock(
                    height = prepared.cardHeight + 17f,
                    sectionName = "کلاس‌ها",
                    draw = { canvas, y ->
                        canvas.drawRoundRect(RectF(MARGIN, y, WIDTH - MARGIN, y + prepared.cardHeight), 25f, 25f, fillPaint(card))
                        val x = MARGIN + 30f
                        var lineY = y + 25f
                        lineY += drawPreparedLayout(canvas, prepared.name, x, lineY) + 9f
                        lineY += drawPreparedLayout(canvas, prepared.time, x, lineY) + 7f
                        drawPreparedLayout(canvas, prepared.duration, x, lineY)
                    }
                )
            }
        }

        // Paginate at card boundaries. Long reports become several readable images rather than one tiny, very tall image.
        val pageBlocks = mutableListOf<MutableList<PageBlock>>()
        var currentPage = mutableListOf<PageBlock>()
        var cursorY = firstPageContentStart()
        var activeSection: String? = null

        for (index in blocks.indices) {
            val block = blocks[index]
            if (block.isSection) activeSection = block.sectionName
            val keepWithNextHeight = if (block.isSection) blocks.getOrNull(index + 1)?.height ?: 0f else 0f
            val needsNewPage = currentPage.isNotEmpty() && cursorY + block.height + keepWithNextHeight > MAX_CONTENT_Y

            if (needsNewPage) {
                pageBlocks += currentPage
                currentPage = mutableListOf()
                cursorY = continuationPageContentStart()

                if (!block.isSection && activeSection != null) {
                    val continuation = textBlock("$activeSection · ادامه", sectionPaint, spacing = 22f)
                    currentPage += continuation
                    cursorY += continuation.height
                }
            }

            currentPage += block
            cursorY += block.height
        }
        if (currentPage.isNotEmpty()) pageBlocks += currentPage
        if (pageBlocks.isEmpty()) pageBlocks += mutableListOf()

        return pageBlocks.mapIndexed { pageNumber, page ->
            val isFirstPage = pageNumber == 0
            val contentStart = if (isFirstPage) firstPageContentStart() else continuationPageContentStart()
            val usedContentHeight = page.sumOf { it.height.toDouble() }.toFloat()
            val footerTop = contentStart + usedContentHeight + 26f
            val bitmapHeight = (footerTop + FOOTER_HEIGHT).toInt().coerceAtLeast(1200).coerceAtMost(3300)
            val bitmap = Bitmap.createBitmap(WIDTH, bitmapHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(background)
            drawPageHeader(
                canvas = canvas,
                date = JalaliDateUtils.fullDate(dayEpoch),
                continued = !isFirstPage,
                pageNumber = pageNumber + 1,
                pageCount = pageBlocks.size,
                card = card,
                surface = surface,
                accent = accent,
                titlePaint = titlePaint,
                continuationTitlePaint = continuationTitlePaint,
                datePaint = datePaint,
                smallPaint = smallPaint
            )
            if (isFirstPage) {
                drawSummary(
                    canvas = canvas,
                    studies = studies,
                    classes = classes,
                    surface = surface,
                    strongPaint = strongPaint,
                    bodyPaint = bodyPaint,
                    smallPaint = smallPaint
                )
            }

            var y = contentStart
            page.forEach { block ->
                block.draw(canvas, y)
                y += block.height
            }
            drawFooter(canvas, y + 18f, pageNumber + 1, pageBlocks.size, surface, footerPaint, smallPaint)
            bitmap
        }
    }

    private fun firstPageContentStart() = 650f
    private fun continuationPageContentStart() = 300f

    private fun drawPageHeader(
        canvas: Canvas,
        date: String,
        continued: Boolean,
        pageNumber: Int,
        pageCount: Int,
        card: Int,
        surface: Int,
        accent: Int,
        titlePaint: TextPaint,
        continuationTitlePaint: TextPaint,
        datePaint: TextPaint,
        smallPaint: TextPaint
    ) {
        val headerBottom = if (continued) 260f else 420f
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, WIDTH.toFloat(), headerBottom, intArrayOf(card, surface, accent), null, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(RectF(38f, 38f, WIDTH - 38f, headerBottom), 48f, 48f, headerPaint)
        headerPaint.shader = null

        if (!continued) {
            var y = 110f
            y += drawLayout(canvas, "گزارش کار روزانه", MARGIN, y, CONTENT_WIDTH, titlePaint) + 22f
            y += drawLayout(canvas, date, MARGIN, y, CONTENT_WIDTH, datePaint) + 22f
            drawLayout(canvas, "گزارش فعالیت‌های تحصیلی", MARGIN, y, CONTENT_WIDTH, smallPaint)
        } else {
            var y = 83f
            y += drawLayout(canvas, "گزارش کار روزانه · ادامه", MARGIN, y, CONTENT_WIDTH, continuationTitlePaint) + 20f
            y += drawLayout(canvas, date, MARGIN, y, CONTENT_WIDTH, datePaint) + 15f
            drawLayout(canvas, "صفحه ${pageNumber.toPersianDigits()} از ${pageCount.toPersianDigits()}", MARGIN, y, CONTENT_WIDTH, smallPaint)
        }
    }

    private fun drawSummary(
        canvas: Canvas,
        studies: List<StudyEntry>,
        classes: List<ClassEntry>,
        surface: Int,
        strongPaint: TextPaint,
        bodyPaint: TextPaint,
        smallPaint: TextPaint
    ) {
        val studyTotal = studies.sumOf { it.durationMinutes }
        val classTotal = classes.sumOf { it.durationMinutes }
        val testsTotal = studies.filter { it.mode == "TEST" }.sumOf { it.testCount ?: 0 }
        val summaryTop = 470f
        canvas.drawRoundRect(RectF(MARGIN, summaryTop, WIDTH - MARGIN, summaryTop + 132f), 28f, 28f, fillPaint(surface))
        drawLayout(canvas, "مجموع مطالعه: ${formatMinutes(studyTotal)}", MARGIN + 28f, summaryTop + 22f, CONTENT_WIDTH - 56, strongPaint)
        drawLayout(canvas, "مجموع کلاس: ${formatMinutes(classTotal)}", MARGIN + 28f, summaryTop + 68f, CONTENT_WIDTH - 56, bodyPaint)
        if (testsTotal > 0) drawLayout(canvas, "مجموع تست: ${testsTotal.toPersianDigits()}", MARGIN + 28f, summaryTop + 101f, CONTENT_WIDTH - 56, smallPaint)
    }

    private fun drawFooter(
        canvas: Canvas,
        y: Float,
        pageNumber: Int,
        pageCount: Int,
        surface: Int,
        footerPaint: TextPaint,
        smallPaint: TextPaint
    ) {
        val footerRect = RectF(MARGIN, y, WIDTH - MARGIN, y + 98f)
        canvas.drawRoundRect(footerRect, 25f, 25f, fillPaint(surface))
        drawLayout(canvas, "گام · گزارش امروز من", MARGIN + 25f, y + 22f, CONTENT_WIDTH - 50, footerPaint)
        val subText = if (pageCount > 1) {
            "صفحه ${pageNumber.toPersianDigits()} از ${pageCount.toPersianDigits()} · هر روز، یک گام به جلو"
        } else {
            "هر روز، یک گام به جلو"
        }
        drawLayout(canvas, subText, MARGIN + 25f, y + 56f, CONTENT_WIDTH - 50, smallPaint)
    }

    private fun textPaint(size: Float, color: Int, bold: Boolean): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = if (bold) android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        else android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        isSubpixelText = true
    }

    private fun fillPaint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun makeLayout(text: String, paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .setLineSpacing(2f, 1.08f)
            .build()

    private fun drawPreparedLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float): Float {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun drawLayout(canvas: Canvas, text: String, x: Float, y: Float, width: Int, paint: TextPaint): Float {
        if (text.isBlank()) return 0f
        val layout = makeLayout(text, paint, width)
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }
}
