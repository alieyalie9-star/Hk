package com.example.nylonguitar

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs
import kotlin.math.floor

class MainActivity : Activity() {
    private lateinit var fretboard: FretboardView
    private lateinit var selectedNote: TextView
    private lateinit var styleButtons: List<TextView>
    private val audioPlayer by lazy { GuitarAudioPlayer(this) }
    private var selectedStyle = PlayingStyle.FINGER

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(16, 25, 29)
        window.navigationBarColor = Color.rgb(16, 25, 29)
        window.decorView.systemUiVisibility = 0

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(dp(18), dp(18), dp(18), dp(16))
            setBackgroundColor(Color.rgb(16, 25, 29))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val brand = makeText("گیتار نایلون", 27f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        }
        page.addView(brand, matchWrap())

        val subtitle = makeText("صدای ضبط‌شدهٔ گیتار کلاسیک", 13f, Color.rgb(164, 181, 181), false).apply {
            gravity = Gravity.RIGHT
        }
        page.addView(subtitle, LinearLayout.LayoutParams(-1, dp(28)))
        addGap(page, 13)

        val styleLabel = makeText("نوع نوازندگی", 14f, Color.rgb(226, 231, 224), true).apply {
            gravity = Gravity.RIGHT
        }
        page.addView(styleLabel, LinearLayout.LayoutParams(-1, dp(26)))

        val stylesRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        styleButtons = PlayingStyle.values().map { style ->
            makeText(style.title, 13f, Color.rgb(218, 227, 222), true).apply {
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(11), dp(4), dp(11))
                background = roundedBackground(Color.rgb(29, 45, 50), Color.rgb(62, 80, 81))
                setOnClickListener { selectStyle(style) }
                stylesRow.addView(this, LinearLayout.LayoutParams(0, dp(46), 1f).apply {
                    marginStart = dp(4)
                    marginEnd = dp(4)
                })
            }
        }
        page.addView(stylesRow, LinearLayout.LayoutParams(-1, dp(54)))
        addGap(page, 12)

        val boardHeading = makeText("فرت‌بورد", 15f, Color.WHITE, true).apply {
            gravity = Gravity.RIGHT
        }
        page.addView(boardHeading, LinearLayout.LayoutParams(-1, dp(28)))

        val boardScroll = HorizontalScrollView(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            isHorizontalScrollBarEnabled = true
            isFillViewport = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            setBackgroundColor(Color.rgb(24, 37, 41))
            clipToPadding = false
            setPadding(dp(5), dp(5), dp(5), dp(5))
        }
        fretboard = FretboardView(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            onNoteTap = { stringIndex, fret, note ->
                selectedNote.text = "نت انتخاب‌شده: $note   ·   سیم ${stringIndex + 1}   ·   فرت $fret"
                audioPlayer.play(stringIndex, fret, selectedStyle) { message ->
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        boardScroll.addView(fretboard, FrameLayout.LayoutParams(-2, -1))
        page.addView(boardScroll, LinearLayout.LayoutParams(-1, dp(354)))
        addGap(page, 13)

        selectedNote = makeText("نت انتخاب‌شده: —", 14f, Color.rgb(238, 190, 115), true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = roundedBackground(Color.rgb(28, 42, 46), Color.rgb(79, 91, 83))
        }
        page.addView(selectedNote, LinearLayout.LayoutParams(-1, dp(48)))
        addGap(page, 11)

        val hint = makeText("برای نواختن، روی هر خانه از فرت‌بورد بزن. برای آکورد، چند سیم را پشت سر هم لمس کن.", 12f, Color.rgb(167, 182, 177), false).apply {
            gravity = Gravity.CENTER
            setLineSpacing(dp(2).toFloat(), 1f)
        }
        page.addView(hint, LinearLayout.LayoutParams(-1, dp(48)))

        val footer = makeText("۶ سیم  ·  ۱۳ فرت  ·  نمونه‌های صوتی واقعی", 11f, Color.rgb(114, 139, 137), false).apply {
            gravity = Gravity.CENTER
        }
        page.addView(footer, LinearLayout.LayoutParams(-1, dp(28)))

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(page)
        }
        setContentView(scroll)
        selectStyle(PlayingStyle.FINGER)
    }

    private fun selectStyle(style: PlayingStyle) {
        selectedStyle = style
        PlayingStyle.values().forEachIndexed { index, item ->
            val active = item == style
            styleButtons[index].background = roundedBackground(
                if (active) Color.rgb(213, 158, 83) else Color.rgb(29, 45, 50),
                if (active) Color.rgb(245, 204, 139) else Color.rgb(62, 80, 81)
            )
            styleButtons[index].setTextColor(
                if (active) Color.rgb(35, 29, 22) else Color.rgb(218, 227, 222)
            )
        }
        fretboard.invalidate()
    }

    private fun makeText(value: String, size: Float, color: Int, bold: Boolean): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            includeFontPadding = true
        }

    private fun roundedBackground(fill: Int, stroke: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(13).toFloat()
            setColor(fill)
            setStroke(dp(1), stroke)
        }

    private fun addGap(parent: LinearLayout, heightDp: Int) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(heightDp)))
    }

    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    override fun onDestroy() {
        audioPlayer.releaseAll()
        super.onDestroy()
    }
}

enum class PlayingStyle(val title: String, val sampleLayer: String) {
    FINGER("انگشتی", "Vel01Finger"),
    PICK("پیک نرم", "Vel02Pick"),
    STRONG_PICK("پیک قوی", "Vel03Pick")
}

private object GuitarTuning {
    // Fretboard is drawn from the high E string (top) to the low E string (bottom).
    val zones = listOf("StringHighE", "StringB", "StringG", "StringD", "StringA", "StringLowE")
    val openMidi = listOf(64, 59, 55, 50, 45, 40)
    val labels = listOf("E4", "B3", "G3", "D3", "A2", "E2")
    private val noteNames = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

    fun noteName(midi: Int): String = noteNames[midi % 12] + (midi / 12 - 1)

    fun sampleNoteName(midi: Int): String = noteNames[midi % 12]
        .replace("#", "s") + (midi / 12 - 1)
}

private class GuitarAudioPlayer(private val context: Context) {
    private val activePlayers = mutableMapOf<Int, MediaPlayer>()

    fun play(stringIndex: Int, fret: Int, style: PlayingStyle, onError: (String) -> Unit) {
        val midi = GuitarTuning.openMidi[stringIndex] + fret
        val fileName = "INSGuitarNylon_${GuitarTuning.zones[stringIndex]}_${style.sampleLayer}_" +
            "${GuitarTuning.sampleNoteName(midi)}_01.ogg"
        val assetPath = "guitar/$fileName"

        activePlayers.remove(stringIndex)?.let { old ->
            old.setOnCompletionListener(null)
            old.setOnPreparedListener(null)
            old.release()
        }

        val player = MediaPlayer()
        activePlayers[stringIndex] = player
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            context.assets.openFd(assetPath).use { descriptor ->
                player.setDataSource(
                    descriptor.fileDescriptor,
                    descriptor.startOffset,
                    descriptor.length
                )
            }
            player.setVolume(1f, 1f)
            player.setOnPreparedListener { ready ->
                if (activePlayers[stringIndex] === ready) ready.start() else ready.release()
            }
            player.setOnCompletionListener { finished ->
                if (activePlayers[stringIndex] === finished) activePlayers.remove(stringIndex)
                finished.release()
            }
            player.setOnErrorListener { failed, _, _ ->
                if (activePlayers[stringIndex] === failed) activePlayers.remove(stringIndex)
                failed.release()
                onError("پخش این نت با خطا روبه‌رو شد")
                true
            }
            player.prepareAsync()
        } catch (_: Exception) {
            if (activePlayers[stringIndex] === player) activePlayers.remove(stringIndex)
            player.release()
            onError("فایل صدای نت پیدا نشد")
        }
    }

    fun releaseAll() {
        activePlayers.values.forEach { player ->
            try {
                player.setOnCompletionListener(null)
                player.setOnPreparedListener(null)
                player.release()
            } catch (_: Exception) {
                // Ignore players already released by a completion callback.
            }
        }
        activePlayers.clear()
    }
}

private class FretboardView(context: Context) : View(context) {
    var onNoteTap: ((stringIndex: Int, fret: Int, noteName: String) -> Unit)? = null
    private val density = resources.displayMetrics.density
    private fun dp(value: Float): Float = value * density

    private val leftGutter = dp(58f)
    private val openWidth = dp(48f)
    private val fretWidth = dp(61f)
    private val headerHeight = dp(40f)
    private val rowHeight = dp(51f)
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val panel = RectF()
    private var downX = 0f
    private var downY = 0f
    private var selectedString = -1
    private var selectedFret = -1

    init {
        isClickable = true
        contentDescription = "فرت‌بورد گیتار شش سیم، فرت صفر تا دوازده"
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredWidth = (leftGutter + openWidth + 12f * fretWidth + dp(14f)).toInt()
        val desiredHeight = (headerHeight + 6f * rowHeight + dp(10f)).toInt()
        setMeasuredDimension(desiredWidth, resolveSize(desiredHeight, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        panel.set(dp(1f), dp(1f), w - dp(1f), h - dp(1f))

        backgroundPaint.shader = android.graphics.LinearGradient(
            0f, 0f, w, h,
            Color.rgb(82, 57, 37), Color.rgb(43, 34, 28),
            android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(panel, dp(12f), dp(12f), backgroundPaint)
        backgroundPaint.shader = null

        // The narrow head area keeps string names separate from the playable neck.
        backgroundPaint.color = Color.argb(105, 13, 23, 24)
        canvas.drawRoundRect(
            RectF(dp(2f), dp(2f), leftGutter, h - dp(2f)),
            dp(10f), dp(10f), backgroundPaint
        )

        textPaint.color = Color.rgb(227, 193, 139)
        textPaint.textSize = dp(10f)
        textPaint.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("FRET", leftGutter / 2f, headerHeight * 0.65f, textPaint)

        for (fret in 0..12) {
            textPaint.color = if (fret == 0) Color.rgb(241, 210, 165) else Color.rgb(216, 205, 184)
            textPaint.textSize = dp(11f)
            canvas.drawText(fret.toString(), centerX(fret), headerHeight * 0.65f, textPaint)
        }

        linePaint.color = Color.rgb(190, 165, 128)
        linePaint.strokeWidth = dp(2f)
        for (boundary in 0..12) {
            val x = leftGutter + openWidth + boundary * fretWidth
            canvas.drawLine(x, headerHeight, x, h - dp(7f), linePaint)
        }
        // Nut, just to the right of the open-string positions.
        linePaint.color = Color.rgb(229, 218, 194)
        linePaint.strokeWidth = dp(3f)
        val nutX = leftGutter + openWidth
        canvas.drawLine(nutX, headerHeight, nutX, h - dp(7f), linePaint)

        for (row in 0 until 6) {
            val y = rowY(row)
            linePaint.color = Color.rgb(210, 199, 177)
            linePaint.strokeWidth = dp(1f + row * 0.18f)
            canvas.drawLine(leftGutter, y, w - dp(9f), y, linePaint)

            textPaint.color = Color.rgb(247, 232, 205)
            textPaint.textSize = dp(13f)
            textPaint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(GuitarTuning.labels[row], leftGutter / 2f, y + dp(4.5f), textPaint)

            for (fret in 0..12) {
                val midi = GuitarTuning.openMidi[row] + fret
                val x = centerX(fret)
                val selected = row == selectedString && fret == selectedFret
                circlePaint.color = if (selected) Color.rgb(237, 185, 107) else Color.rgb(34, 43, 42)
                canvas.drawCircle(x, y, dp(17.5f), circlePaint)

                borderPaint.style = Paint.Style.STROKE
                borderPaint.strokeWidth = dp(1f)
                borderPaint.color = if (selected) Color.rgb(255, 227, 176) else Color.rgb(171, 146, 111)
                canvas.drawCircle(x, y, dp(17.5f), borderPaint)
                borderPaint.style = Paint.Style.FILL

                textPaint.color = if (selected) Color.rgb(41, 31, 21) else Color.rgb(245, 236, 218)
                textPaint.textSize = dp(10.2f)
                textPaint.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                textPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(GuitarTuning.noteName(midi), x, y + dp(3.6f), textPaint)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                return true
            }
            MotionEvent.ACTION_MOVE -> return true
            MotionEvent.ACTION_UP -> {
                val moved = abs(event.x - downX) > touchSlop || abs(event.y - downY) > touchSlop
                if (!moved) {
                    val row = floor((event.y - headerHeight) / rowHeight).toInt()
                    val fret = fretFromX(event.x)
                    if (row in 0..5 && fret in 0..12) {
                        selectedString = row
                        selectedFret = fret
                        val note = GuitarTuning.noteName(GuitarTuning.openMidi[row] + fret)
                        invalidate()
                        performClick()
                        onNoteTap?.invoke(row, fret, note)
                    }
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> return true
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun centerX(fret: Int): Float =
        if (fret == 0) leftGutter + openWidth / 2f
        else leftGutter + openWidth + (fret - 0.5f) * fretWidth

    private fun rowY(row: Int): Float = headerHeight + row * rowHeight + rowHeight / 2f

    private fun fretFromX(x: Float): Int {
        if (x < leftGutter || x > leftGutter + openWidth + 12f * fretWidth) return -1
        if (x < leftGutter + openWidth) return 0
        return floor((x - leftGutter - openWidth) / fretWidth).toInt() + 1
    }
}
