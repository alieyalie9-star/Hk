package com.example.nylonguitar

import android.app.Activity
import android.content.res.AssetFileDescriptor
import android.content.res.AssetManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

class MainActivity : Activity() {
    private lateinit var audio: GuitarAudioEngine
    private lateinit var statusText: TextView
    private lateinit var loadingBar: ProgressBar
    private lateinit var styleButtons: List<TextView>
    private lateinit var modeButtons: List<TextView>
    private lateinit var chordButtons: List<TextView>
    private lateinit var chordTitle: TextView
    private lateinit var chordPanel: LinearLayout
    private lateinit var fretboardPanel: LinearLayout
    private lateinit var strumPad: StrumPadView
    private lateinit var fretboard: FretboardView

    private val uiHandler = Handler(Looper.getMainLooper())
    private var selectedStyle = PlayingStyle.FINGER
    private var selectedMode = PlayingMode.CHORDS
    private var selectedChord = ChordPreset.ALL.first()
    private var volume = 0.86f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(15, 23, 26)
        window.navigationBarColor = Color.rgb(15, 23, 26)
        window.decorView.systemUiVisibility = 0

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(14), dp(14), dp(14), dp(16))
            setBackgroundColor(COLORS.background)
        }

        val title = makeText("گیتار نایلون", 25f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
        }
        page.addView(title, LinearLayout.LayoutParams(-1, dp(36)))

        val subtitle = makeText("گیتار کلاسیک با نمونه‌های صوتی واقعی", 12f, COLORS.muted, false).apply {
            gravity = Gravity.CENTER
        }
        page.addView(subtitle, LinearLayout.LayoutParams(-1, dp(24)))
        addGap(page, 5)

        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        statusText = makeText("در حال آماده‌سازی صداها…", 11f, COLORS.gold, true)
        statusRow.addView(statusText, LinearLayout.LayoutParams(0, dp(25), 1f))
        page.addView(statusRow, LinearLayout.LayoutParams(-1, dp(27)))
        loadingBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 234
            progress = 0
            progressTintList = android.content.res.ColorStateList.valueOf(COLORS.gold)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(COLORS.panel)
        }
        page.addView(loadingBar, LinearLayout.LayoutParams(-1, dp(4)))
        addGap(page, 11)

        val styleLabel = makeText("نوع صدای گیتار", 13f, COLORS.label, true).apply {
            gravity = Gravity.RIGHT
        }
        page.addView(styleLabel, LinearLayout.LayoutParams(-1, dp(24)))
        val styleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        styleButtons = PlayingStyle.entries.map { style ->
            makeChip(style.title, selected = style == selectedStyle).apply {
                setOnClickListener { selectStyle(style) }
                styleRow.addView(this, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                    marginStart = dp(3)
                    marginEnd = dp(3)
                })
            }
        }
        page.addView(styleRow, LinearLayout.LayoutParams(-1, dp(46)))
        addGap(page, 9)

        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = roundedBackground(COLORS.panel, COLORS.border, 15)
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        modeButtons = PlayingMode.entries.map { mode ->
            makeChip(mode.title, selected = mode == selectedMode).apply {
                setOnClickListener { selectMode(mode) }
                modeRow.addView(this, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                    marginStart = dp(3)
                    marginEnd = dp(3)
                })
            }
        }
        page.addView(modeRow, LinearLayout.LayoutParams(-1, dp(50)))
        addGap(page, 10)

        chordPanel = buildChordPanel()
        fretboardPanel = buildFretboardPanel()
        page.addView(chordPanel, LinearLayout.LayoutParams(-1, -2))
        page.addView(fretboardPanel, LinearLayout.LayoutParams(-1, -2))

        val volumeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(3), dp(5), dp(3), dp(2))
        }
        val volumeLabel = makeText("صدا", 12f, COLORS.label, true)
        volumeRow.addView(volumeLabel, LinearLayout.LayoutParams(dp(42), dp(38)))
        val volumeSeek = SeekBar(this).apply {
            max = 100
            progress = (volume * 100).roundToInt()
            progressTintList = android.content.res.ColorStateList.valueOf(COLORS.gold)
            thumbTintList = android.content.res.ColorStateList.valueOf(COLORS.gold)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    volume = (progress / 100f).coerceIn(0f, 1f)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        volumeRow.addView(volumeSeek, LinearLayout.LayoutParams(0, dp(38), 1f))
        page.addView(volumeRow, LinearLayout.LayoutParams(-1, dp(42)))

        val footer = makeText("برای بهترین واکنش، صداها را یک‌بار تا پایان بارگذاری کن.", 10f, COLORS.muted, false).apply {
            gravity = Gravity.CENTER
        }
        page.addView(footer, LinearLayout.LayoutParams(-1, dp(25)))

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            addView(page)
        }
        setContentView(scroll)

        selectStyle(PlayingStyle.FINGER)
        selectMode(PlayingMode.CHORDS)
        selectChord(selectedChord)

        audio = GuitarAudioEngine(assets) { done, total, failures, fingerReady, allReady ->
            runOnUiThread {
                loadingBar.progress = done.coerceIn(0, total)
                statusText.text = when {
                    allReady && failures == 0 -> "همهٔ صداها آماده‌اند · آمادهٔ نوازندگی"
                    fingerReady && failures == 0 -> "صدای گیتار آماده است · در حال تکمیل حالت‌های دیگر $done/$total"
                    done >= total && failures > 0 -> "بارگذاری با $failures فایل ناموفق تمام شد"
                    else -> "آماده‌سازی صداها $done/$total"
                }
                statusText.setTextColor(if (fingerReady) COLORS.green else COLORS.gold)
            }
        }
        audio.prepare()
    }

    private fun buildChordPanel(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL

        addView(makeText("آکوردهای آماده", 14f, COLORS.label, true).apply {
            gravity = Gravity.RIGHT
        }, LinearLayout.LayoutParams(-1, dp(27)))

        val chordScroll = HorizontalScrollView(this@MainActivity).apply {
            isHorizontalScrollBarEnabled = false
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            clipToPadding = false
        }
        val row = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        chordButtons = ChordPreset.ALL.map { chord ->
            makeChip(chord.label, selected = chord == selectedChord).apply {
                textSize = 14f
                setOnClickListener { selectChord(chord) }
                row.addView(this, LinearLayout.LayoutParams(dp(54), dp(43)).apply {
                    marginStart = dp(4)
                    marginEnd = dp(4)
                })
            }
        }
        chordScroll.addView(row)
        addView(chordScroll, LinearLayout.LayoutParams(-1, dp(47)))

        chordTitle = makeText("آکورد C", 13f, COLORS.gold, true).apply {
            gravity = Gravity.CENTER
            background = roundedBackground(COLORS.panel, COLORS.border, 12)
            setPadding(dp(8), dp(5), dp(8), dp(5))
        }
        addView(chordTitle, LinearLayout.LayoutParams(-1, dp(34)))
        addGap(this, 7)

        val strumButtons = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val down = makeChip("ضربه پایین ↓", selected = true).apply {
            setOnClickListener { playChordStrum(downward = true) }
        }
        val up = makeChip("ضربه بالا ↑", selected = false).apply {
            setOnClickListener { playChordStrum(downward = false) }
        }
        strumButtons.addView(down, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
            marginStart = dp(4)
        })
        strumButtons.addView(up, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
            marginEnd = dp(4)
        })
        addView(strumButtons, LinearLayout.LayoutParams(-1, dp(45)))
        addGap(this, 5)

        strumPad = StrumPadView(this@MainActivity).apply {
            onPlayString = { stringIndex, fret -> playNote(stringIndex, fret) }
        }
        addView(strumPad, LinearLayout.LayoutParams(-1, dp(315)))
        addView(makeText("روی سیم‌ها بزن یا انگشتت را از بالا به پایین بکش تا آکورد نواخته شود.", 11f, COLORS.muted, false).apply {
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(-1, dp(34)))
    }

    private fun buildFretboardPanel(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        addView(makeText("فرت‌بورد چندلمسی", 14f, COLORS.label, true).apply {
            gravity = Gravity.RIGHT
        }, LinearLayout.LayoutParams(-1, dp(27)))
        addView(makeText("چند خانه را هم‌زمان لمس کن؛ با حرکت انگشت هم نت‌های تازه اجرا می‌شوند.", 11f, COLORS.muted, false).apply {
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(-1, dp(29)))
        fretboard = FretboardView(this@MainActivity).apply {
            onNoteTap = { stringIndex, fret -> playNote(stringIndex, fret) }
        }
        addView(fretboard, LinearLayout.LayoutParams(-1, dp(550)))
    }

    private fun selectStyle(style: PlayingStyle) {
        selectedStyle = style
        styleButtons.forEachIndexed { index, view ->
            val active = PlayingStyle.entries[index] == style
            view.background = roundedBackground(
                if (active) COLORS.gold else COLORS.panel,
                if (active) COLORS.goldLight else COLORS.border,
                12
            )
            view.setTextColor(if (active) COLORS.ink else COLORS.label)
        }
        fretboard.invalidate()
        if (::audio.isInitialized && !audio.isStyleReady(style)) {
            Toast.makeText(this, "این حالت هنوز در حال آماده‌سازی صداهاست", Toast.LENGTH_SHORT).show()
        }
    }

    private fun selectMode(mode: PlayingMode) {
        selectedMode = mode
        chordPanel.visibility = if (mode == PlayingMode.CHORDS) View.VISIBLE else View.GONE
        fretboardPanel.visibility = if (mode == PlayingMode.FRETBOARD) View.VISIBLE else View.GONE
        modeButtons.forEachIndexed { index, view ->
            val active = PlayingMode.entries[index] == mode
            view.background = roundedBackground(
                if (active) COLORS.gold else COLORS.panel,
                if (active) COLORS.goldLight else COLORS.border,
                12
            )
            view.setTextColor(if (active) COLORS.ink else COLORS.label)
        }
    }

    private fun selectChord(chord: ChordPreset) {
        selectedChord = chord
        if (!::chordTitle.isInitialized) return
        chordButtons.forEachIndexed { index, view ->
            val active = ChordPreset.ALL[index] == chord
            view.background = roundedBackground(
                if (active) COLORS.gold else COLORS.panel,
                if (active) COLORS.goldLight else COLORS.border,
                12
            )
            view.setTextColor(if (active) COLORS.ink else COLORS.label)
        }
        val fingering = chord.frets.joinToString("  ") { if (it < 0) "×" else it.toString() }
        chordTitle.text = "آکورد ${chord.label}  ·  فرت‌بندی سیم‌ها: $fingering"
        if (::strumPad.isInitialized) strumPad.setChord(chord)
    }

    private fun playNote(stringIndex: Int, fret: Int) {
        if (!::audio.isInitialized) return
        val played = audio.play(stringIndex, fret, selectedStyle, volume)
        if (!played && !audio.isStyleReady(selectedStyle)) {
            Toast.makeText(this, "در حال بارگذاری صدای انتخاب‌شده…", Toast.LENGTH_SHORT).show()
        }
    }

    private fun playChordStrum(downward: Boolean) {
        if (!::audio.isInitialized) return
        val order = if (downward) (0..5).toList() else (5 downTo 0).toList()
        order.forEachIndexed { step, stringIndex ->
            val fret = selectedChord.frets[stringIndex]
            if (fret >= 0) {
                uiHandler.postDelayed({ playNote(stringIndex, fret) }, step * 17L)
            }
        }
    }

    private fun makeChip(value: String, selected: Boolean): TextView =
        makeText(value, 12f, if (selected) COLORS.ink else COLORS.label, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(7), dp(5), dp(7))
            background = roundedBackground(
                if (selected) COLORS.gold else COLORS.panel,
                if (selected) COLORS.goldLight else COLORS.border,
                12
            )
            isClickable = true
            isFocusable = true
        }

    private fun makeText(value: String, size: Float, color: Int, bold: Boolean): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            includeFontPadding = false
        }

    private fun roundedBackground(fill: Int, stroke: Int, radiusDp: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(fill)
            setStroke(dp(1), stroke)
        }

    private fun addGap(parent: LinearLayout, heightDp: Int) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(heightDp)))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    override fun onPause() {
        if (::audio.isInitialized) audio.pauseAll()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (::audio.isInitialized) audio.resumeAll()
    }

    override fun onDestroy() {
        if (::audio.isInitialized) audio.release()
        uiHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    companion object {
        private val COLORS = GuitarColors
    }
}

private object GuitarColors {
    val background = Color.rgb(15, 23, 26)
    val panel = Color.rgb(27, 40, 43)
    val border = Color.rgb(57, 75, 76)
    val label = Color.rgb(232, 235, 226)
    val muted = Color.rgb(157, 176, 171)
    val gold = Color.rgb(225, 169, 94)
    val goldLight = Color.rgb(248, 207, 145)
    val ink = Color.rgb(35, 29, 22)
    val green = Color.rgb(127, 207, 155)
}

private enum class PlayingMode(val title: String) {
    CHORDS("آکورد و ریتم"),
    FRETBOARD("نت‌ها و فرت‌بورد")
}

private enum class PlayingStyle(val title: String, val sampleLayer: String) {
    FINGER("انگشتی", "Vel01Finger"),
    PICK("پیک نرم", "Vel02Pick"),
    STRONG_PICK("پیک قوی", "Vel03Pick")
}

private data class ChordPreset(val label: String, val frets: List<Int>) {
    companion object {
        val ALL = listOf(
            ChordPreset("C", listOf(-1, 3, 2, 0, 1, 0)),
            ChordPreset("G", listOf(3, 2, 0, 0, 0, 3)),
            ChordPreset("D", listOf(-1, -1, 0, 2, 3, 2)),
            ChordPreset("Em", listOf(0, 2, 2, 0, 0, 0)),
            ChordPreset("Am", listOf(-1, 0, 2, 2, 1, 0)),
            ChordPreset("A", listOf(-1, 0, 2, 2, 2, 0)),
            ChordPreset("E", listOf(0, 2, 2, 1, 0, 0)),
            ChordPreset("F", listOf(1, 3, 3, 2, 1, 1))
        )
    }
}

private object GuitarTuning {
    // String order follows guitar tablature: low E first, high E last.
    val zones = listOf("StringLowE", "StringA", "StringD", "StringG", "StringB", "StringHighE")
    val openMidi = listOf(40, 45, 50, 55, 59, 64)
    val labels = listOf("E2", "A2", "D3", "G3", "B3", "E4")
    private val noteNames = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

    fun noteName(midi: Int): String = noteNames[midi % 12] + (midi / 12 - 1)

    fun sampleNoteName(midi: Int): String = noteNames[midi % 12]
        .replace("#", "s") + (midi / 12 - 1)
}

private data class SampleKey(val stringIndex: Int, val fret: Int, val style: PlayingStyle)

/** Predecoded samples make each touch a short SoundPool.play() call, rather than creating a decoder. */
private class GuitarAudioEngine(
    private val assets: AssetManager,
    private val onProgress: (done: Int, total: Int, failures: Int, fingerReady: Boolean, allReady: Boolean) -> Unit
) {
    private val totalSamples = 6 * 13 * PlayingStyle.entries.size
    private val callbackHandler = Handler(Looper.getMainLooper())
    private var disposed = false
    private val pool = SoundPool.Builder()
        .setMaxStreams(24)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        .build()

    private val sampleIds = mutableMapOf<SampleKey, Int>()
    private val keysBySampleId = mutableMapOf<Int, SampleKey>()
    private val loadedIds = mutableSetOf<Int>()
    private val openDescriptors = mutableMapOf<Int, AssetFileDescriptor>()
    private val activeStreamsByString = mutableMapOf<Int, Int>()
    private val completedByStyle = PlayingStyle.entries.associateWith { 0 }.toMutableMap()
    private val failuresByStyle = PlayingStyle.entries.associateWith { 0 }.toMutableMap()
    private var queueFinished = false
    private var totalCompleted = 0
    private var totalFailures = 0

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            callbackHandler.post {
                if (disposed) return@post
                openDescriptors.remove(sampleId)?.let { descriptor ->
                    try { descriptor.close() } catch (_: Exception) { }
                }
                val key = keysBySampleId[sampleId] ?: return@post
                totalCompleted++
                completedByStyle[key.style] = (completedByStyle[key.style] ?: 0) + 1
                if (status == 0) loadedIds.add(sampleId) else {
                    totalFailures++
                    failuresByStyle[key.style] = (failuresByStyle[key.style] ?: 0) + 1
                }
                reportProgress()
            }
        }
    }

    fun prepare() {
        for (style in PlayingStyle.entries) {
            for (stringIndex in GuitarTuning.zones.indices) {
                for (fret in 0..12) {
                    val key = SampleKey(stringIndex, fret, style)
                    val midi = GuitarTuning.openMidi[stringIndex] + fret
                    val fileName = "INSGuitarNylon_${GuitarTuning.zones[stringIndex]}_${style.sampleLayer}_" +
                        "${GuitarTuning.sampleNoteName(midi)}_01.ogg"
                    var descriptor: AssetFileDescriptor? = null
                    try {
                        val opened = assets.openFd("guitar/$fileName")
                        descriptor = opened
                        val id = pool.load(opened, 1)
                        if (id == 0) {
                            opened.close()
                            totalCompleted++
                            totalFailures++
                            completedByStyle[style] = (completedByStyle[style] ?: 0) + 1
                            failuresByStyle[style] = (failuresByStyle[style] ?: 0) + 1
                        } else {
                            // Keep the descriptor open until the asynchronous load callback arrives.
                            sampleIds[key] = id
                            keysBySampleId[id] = key
                            openDescriptors[id] = opened
                        }
                    } catch (_: Exception) {
                        try { descriptor?.close() } catch (_: Exception) { }
                        totalCompleted++
                        totalFailures++
                        completedByStyle[style] = (completedByStyle[style] ?: 0) + 1
                        failuresByStyle[style] = (failuresByStyle[style] ?: 0) + 1
                    }
                }
            }
        }
        queueFinished = true
        reportProgress()
    }

    fun isStyleReady(style: PlayingStyle): Boolean {
        return (completedByStyle[style] ?: 0) == 78 && (failuresByStyle[style] ?: 0) == 0
    }

    fun play(stringIndex: Int, fret: Int, style: PlayingStyle, volume: Float): Boolean {
        if (stringIndex !in 0..5 || fret !in 0..12) return false
        val key = SampleKey(stringIndex, fret, style)
        val id = sampleIds[key] ?: return false
        if (id !in loadedIds) return false

        activeStreamsByString.remove(stringIndex)?.let { oldStream -> pool.stop(oldStream) }
        val streamId = pool.play(id, volume, volume, 1, 0, 1f)
        if (streamId != 0) activeStreamsByString[stringIndex] = streamId
        return streamId != 0
    }

    fun pauseAll() = pool.autoPause()

    fun resumeAll() = pool.autoResume()

    fun release() {
        disposed = true
        activeStreamsByString.clear()
        pool.setOnLoadCompleteListener(null)
        openDescriptors.values.forEach { descriptor ->
            try { descriptor.close() } catch (_: Exception) { }
        }
        openDescriptors.clear()
        callbackHandler.removeCallbacksAndMessages(null)
        pool.release()
    }

    private fun reportProgress() {
        val fingerReady = isStyleReady(PlayingStyle.FINGER)
        val allReady = queueFinished && totalCompleted >= totalSamples
        onProgress(totalCompleted, totalSamples, totalFailures, fingerReady, allReady)
    }
}

private class StrumPadView(context: android.content.Context) : View(context) {
    var onPlayString: ((stringIndex: Int, fret: Int) -> Unit)? = null
    private var chord = ChordPreset.ALL.first()
    private val density = resources.displayMetrics.density
    private fun dp(value: Float): Float = value * density
    private val rowHeight = dp(45f)
    private val top = dp(25f)
    private val gutter = dp(65f)
    private val pointerRows = mutableMapOf<Int, Int>()
    private var highlightedRow = -1
    private val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stringPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val notePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val panelRect = RectF()

    init {
        isClickable = true
        contentDescription = "سطح ضربه زدن و کشیدن انگشت برای نواختن شش سیم گیتار"
    }

    fun setChord(value: ChordPreset) {
        chord = value
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredWidth = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) dp(340f).toInt() else MeasureSpec.getSize(widthMeasureSpec)
        val desiredHeight = (top + rowHeight * 6 + dp(18f)).toInt()
        setMeasuredDimension(desiredWidth, resolveSize(desiredHeight, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        panelRect.set(dp(1f), dp(1f), width - dp(1f), height - dp(1f))
        panelPaint.color = GuitarColors.panel
        canvas.drawRoundRect(panelRect, dp(14f), dp(14f), panelPaint)

        for (row in 0 until 6) {
            val y = top + row * rowHeight + rowHeight / 2f
            val active = row == highlightedRow
            textPaint.color = if (active) GuitarColors.goldLight else GuitarColors.label
            textPaint.textSize = dp(12f)
            textPaint.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("${6 - row}  ${GuitarTuning.labels[row]}", dp(14f), y + dp(4f), textPaint)

            val lineStart = gutter
            val lineEnd = width - dp(17f)
            stringPaint.color = if (active) GuitarColors.gold else Color.rgb(182, 170, 146)
            stringPaint.strokeWidth = dp(1.2f + row * 0.22f)
            stringPaint.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(lineStart, y, lineEnd, y, stringPaint)

            val fret = chord.frets[row]
            val note = if (fret < 0) "×" else if (fret == 0) "باز" else fret.toString()
            notePaint.color = if (fret < 0) Color.rgb(235, 130, 116) else GuitarColors.goldLight
            notePaint.textSize = dp(12f)
            notePaint.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            notePaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(note, width - dp(13f), y + dp(4f), notePaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                processPointer(event, event.actionIndex)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                for (index in 0 until event.pointerCount) processPointer(event, index)
                return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                pointerRows.remove(event.getPointerId(event.actionIndex))
                return true
            }
            MotionEvent.ACTION_UP -> {
                pointerRows.remove(event.getPointerId(event.actionIndex))
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                pointerRows.clear()
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun processPointer(event: MotionEvent, index: Int) {
        val pointerId = event.getPointerId(index)
        val row = floor((event.getY(index) - top) / rowHeight).toInt()
        if (row !in 0..5) return
        val previous = pointerRows[pointerId]
        if (previous == null) {
            playRow(row)
        } else if (previous != row) {
            val direction = if (row > previous) 1 else -1
            var next = previous + direction
            while (next != row + direction) {
                playRow(next)
                next += direction
            }
        }
        pointerRows[pointerId] = row
    }

    private fun playRow(row: Int) {
        val fret = chord.frets[row]
        highlightedRow = row
        invalidate()
        if (fret >= 0) onPlayString?.invoke(row, fret)
    }
}

private data class FretCell(val stringIndex: Int, val fret: Int)

private class FretboardView(context: android.content.Context) : View(context) {
    var onNoteTap: ((stringIndex: Int, fret: Int) -> Unit)? = null
    private val density = resources.displayMetrics.density
    private fun dp(value: Float): Float = value * density
    private val gutter = dp(29f)
    private val headerHeight = dp(38f)
    private val rowHeight = dp(39f)
    private val pointerCells = mutableMapOf<Int, FretCell>()
    private val lastFretByString = mutableMapOf<Int, Int>()
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val panel = RectF()

    init {
        isClickable = true
        contentDescription = "فرت‌بورد چندلمسی شش سیم، فرت صفر تا دوازده"
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) dp(360f).toInt() else MeasureSpec.getSize(widthMeasureSpec)
        val height = (headerHeight + rowHeight * 13 + dp(8f)).toInt()
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        panel.set(dp(1f), dp(1f), width - dp(1f), height - dp(1f))
        backgroundPaint.color = GuitarColors.panel
        canvas.drawRoundRect(panel, dp(13f), dp(13f), backgroundPaint)
        val columnWidth = (width - gutter - dp(5f)) / 6f

        textPaint.color = GuitarColors.goldLight
        textPaint.textSize = dp(10.5f)
        textPaint.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        textPaint.textAlign = Paint.Align.CENTER
        for (stringIndex in 0 until 6) {
            val x = gutter + columnWidth * (stringIndex + 0.5f)
            canvas.drawText("${6 - stringIndex}", x, dp(15f), textPaint)
            textPaint.color = GuitarColors.label
            textPaint.textSize = dp(10f)
            canvas.drawText(GuitarTuning.labels[stringIndex], x, dp(30f), textPaint)
            textPaint.color = GuitarColors.goldLight
            textPaint.textSize = dp(10.5f)
        }

        val radius = dp(5f)
        for (fret in 0..12) {
            val y = headerHeight + fret * rowHeight
            textPaint.color = GuitarColors.muted
            textPaint.textSize = dp(10f)
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(if (fret == 0) "۰" else fret.toString(), gutter / 2f, y + rowHeight * 0.63f, textPaint)

            for (stringIndex in 0 until 6) {
                val x0 = gutter + stringIndex * columnWidth + dp(2f)
                val x1 = gutter + (stringIndex + 1) * columnWidth - dp(2f)
                val rect = RectF(x0, y + dp(2f), x1, y + rowHeight - dp(2f))
                val active = lastFretByString[stringIndex] == fret
                val midi = GuitarTuning.openMidi[stringIndex] + fret
                val sharp = GuitarTuning.noteName(midi).contains('#')
                cellPaint.color = when {
                    active -> GuitarColors.gold
                    sharp -> Color.rgb(36, 49, 51)
                    else -> Color.rgb(31, 45, 47)
                }
                canvas.drawRoundRect(rect, radius, radius, cellPaint)
                linePaint.color = if (active) GuitarColors.goldLight else GuitarColors.border
                linePaint.strokeWidth = dp(0.7f)
                linePaint.style = Paint.Style.STROKE
                canvas.drawRoundRect(rect, radius, radius, linePaint)
                linePaint.style = Paint.Style.FILL
                textPaint.color = if (active) GuitarColors.ink else GuitarColors.label
                textPaint.textSize = dp(10.5f)
                textPaint.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                textPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(GuitarTuning.noteName(midi), rect.centerX(), rect.centerY() + dp(3.5f), textPaint)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                processPointer(event, event.actionIndex)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                for (index in 0 until event.pointerCount) processPointer(event, index)
                return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                pointerCells.remove(event.getPointerId(event.actionIndex))
                return true
            }
            MotionEvent.ACTION_UP -> {
                pointerCells.remove(event.getPointerId(event.actionIndex))
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                pointerCells.clear()
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun processPointer(event: MotionEvent, index: Int) {
        val pointerId = event.getPointerId(index)
        val cell = cellFrom(event.getX(index), event.getY(index)) ?: return
        val previous = pointerCells[pointerId]
        if (previous == null) {
            trigger(cell)
        } else if (previous != cell) {
            val stringDelta = cell.stringIndex - previous.stringIndex
            val fretDelta = cell.fret - previous.fret
            val steps = max(abs(stringDelta), abs(fretDelta)).coerceAtLeast(1)
            for (step in 1..steps) {
                val next = FretCell(
                    (previous.stringIndex + stringDelta * step.toFloat() / steps).roundToInt(),
                    (previous.fret + fretDelta * step.toFloat() / steps).roundToInt()
                )
                if (next != previous) trigger(next)
            }
        }
        pointerCells[pointerId] = cell
    }

    private fun cellFrom(x: Float, y: Float): FretCell? {
        if (x < gutter || x >= width || y < headerHeight || y >= headerHeight + rowHeight * 13) return null
        val columnWidth = (width - gutter - dp(5f)) / 6f
        val stringIndex = floor((x - gutter) / columnWidth).toInt()
        val fret = floor((y - headerHeight) / rowHeight).toInt()
        return if (stringIndex in 0..5 && fret in 0..12) FretCell(stringIndex, fret) else null
    }

    private fun trigger(cell: FretCell) {
        lastFretByString[cell.stringIndex] = cell.fret
        invalidate()
        onNoteTap?.invoke(cell.stringIndex, cell.fret)
    }
}
