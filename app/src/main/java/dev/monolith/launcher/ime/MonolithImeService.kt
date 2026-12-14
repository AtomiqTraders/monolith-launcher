package dev.monolith.launcher.ime

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Locale

class MonolithImeService : InputMethodService() {

    private enum class Mode { ABC, SYM, KAOMOJI, EMOJI }

    private var mode = Mode.ABC
    private var shiftOn = false
    private var capsLock = false
    private lateinit var rootLayout: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private val deleteRunnable = object : Runnable {
        override fun run() {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            handler.postDelayed(this, 65L)
        }
    }

    override fun onCreateInputView(): View {
        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            val pad = dp(6)
            setPadding(pad, pad, pad, dp(10))
        }

        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { v, insets ->
            val navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            val pad = dp(6)
            v.setPadding(pad, pad, pad, pad + navBottom)
            insets
        }

        renderKeyboard()
        return rootLayout
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        mode = Mode.ABC
        renderKeyboard()
    }

    private fun renderKeyboard() {
        if (!::rootLayout.isInitialized) return
        rootLayout.removeAllViews()

        when (mode) {
            Mode.ABC -> {
                val r1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
                val r2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
                val r3 = listOf("z", "x", "c", "v", "b", "n", "m")

                rootLayout.addView(buildCharRow(r1, applyCase = true))
                rootLayout.addView(buildCharRow(r2, applyCase = true, sideMarginDp = 14))
                rootLayout.addView(buildRowWithShiftAndDel(r3))
            }

            Mode.SYM -> {
                val r1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
                val r2 = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/")
                val r3 = listOf("*", "\"", "'", ":", ";", "!", "?", ".", ",")

                rootLayout.addView(buildCharRow(r1, applyCase = false))
                rootLayout.addView(buildCharRow(r2, applyCase = false))
                rootLayout.addView(buildSymBottomRow(r3))
            }

            Mode.KAOMOJI -> {
                val rows = listOf(
                    listOf("T^T", "(¬_¬)", "¯\\_(ツ)_/¯", "(╥_╥)"),
                    listOf("(•_•)", "ಠ_ಠ", "(ง'̀-'́)ง", "ʕ•ᴥ•ʔ"),
                    listOf(">_<", "—_—", "(≧▽≦)", "(╯°□°)╯︵┻━┻")
                )
                rows.forEach { row ->
                    rootLayout.addView(buildCharRow(row, applyCase = false, compact = true))
                }
            }

            Mode.EMOJI -> {
                val rows = listOf(
                    listOf("🖤", "💀", "⚡", "🔥", "⚔️", "🌙"),
                    listOf("👁️", "✅", "❌", "📌", "🔒", "🎯"),
                    listOf("💻", "📱", "🎧", "☕", "🥀", "🗿")
                )
                rows.forEach { row ->
                    rootLayout.addView(buildCharRow(row, applyCase = false))
                }
            }
        }

        rootLayout.addView(buildControlRow())
    }

    private fun buildCharRow(
        keys: List<String>,
        applyCase: Boolean,
        sideMarginDp: Int = 0,
        compact: Boolean = false
    ): LinearLayout {
        return createRowContainer(sideMarginDp).apply {
            keys.forEach { raw ->
                val text = if (applyCase && (shiftOn || capsLock)) {
                    raw.uppercase(Locale.getDefault())
                } else {
                    raw
                }
                addView(
                    createKeyView(
                        label = text,
                        weight = 1f,
                        isAction = false,
                        compact = compact
                    ) {
                        currentInputConnection?.commitText(text, 1)
                        if (applyCase && shiftOn && !capsLock) {
                            shiftOn = false
                            renderKeyboard()
                        }
                    }
                )
            }
        }
    }

    private fun buildRowWithShiftAndDel(keys: List<String>): LinearLayout {
        return createRowContainer().apply {
            val shiftLabel = when {
                capsLock -> "CAPS"
                shiftOn -> "SHF*"
                else -> "SHF"
            }
            addView(
                createKeyView(
                    label = shiftLabel,
                    weight = 1.45f,
                    isAction = true,
                    highlighted = shiftOn || capsLock
                ) {
                    if (!shiftOn && !capsLock) {
                        shiftOn = true
                    } else if (shiftOn && !capsLock) {
                        capsLock = true
                        shiftOn = false
                    } else {
                        capsLock = false
                        shiftOn = false
                    }
                    renderKeyboard()
                }
            )
            keys.forEach { raw ->
                val text = if (shiftOn || capsLock) raw.uppercase(Locale.getDefault()) else raw
                addView(
                    createKeyView(label = text, weight = 1f, isAction = false) {
                        currentInputConnection?.commitText(text, 1)
                        if (shiftOn && !capsLock) {
                            shiftOn = false
                            renderKeyboard()
                        }
                    }
                )
            }
            addView(createDelKeyView(weight = 1.45f))
        }
    }

    private fun buildSymBottomRow(keys: List<String>): LinearLayout {
        return createRowContainer().apply {
            keys.forEach { sym ->
                addView(
                    createKeyView(label = sym, weight = 1f, isAction = false) {
                        currentInputConnection?.commitText(sym, 1)
                    }
                )
            }
            addView(createDelKeyView(weight = 1.6f))
        }
    }

    private fun buildControlRow(): LinearLayout {
        return createRowContainer().apply {
            addView(
                createKeyView(
                    label = if (mode == Mode.SYM) "ABC" else "123",
                    weight = 1.25f,
                    isAction = true
                ) {
                    mode = if (mode == Mode.SYM) Mode.ABC else Mode.SYM
                    renderKeyboard()
                }
            )
            addView(
                createKeyView(
                    label = if (mode == Mode.KAOMOJI) "ABC" else "^_^",
                    weight = 1.15f,
                    isAction = true
                ) {
                    mode = if (mode == Mode.KAOMOJI) Mode.ABC else Mode.KAOMOJI
                    renderKeyboard()
                }
            )
            addView(
                createKeyView(
                    label = if (mode == Mode.EMOJI) "ABC" else "EMO",
                    weight = 1.15f,
                    isAction = true
                ) {
                    mode = if (mode == Mode.EMOJI) Mode.ABC else Mode.EMOJI
                    renderKeyboard()
                }
            )
            addView(
                createKeyView(
                    label = "SPACE",
                    weight = 2.6f,
                    isAction = false,
                    onLongClick = {
                        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                        imm.showInputMethodPicker()
                    }
                ) {
                    currentInputConnection?.commitText(" ", 1)
                }
            )
            addView(
                createKeyView(
                    label = "RET",
                    weight = 1.45f,
                    isAction = true,
                    highlighted = true
                ) {
                    handleEnter()
                }
            )
        }
    }

    private fun handleEnter() {
        val ic = currentInputConnection ?: return
        val info = currentInputEditorInfo
        val action = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        val noEnterAction = (info?.imeOptions?.and(EditorInfo.IME_FLAG_NO_ENTER_ACTION) ?: 0) != 0

        if (!noEnterAction && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(action)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
    }

    private fun createRowContainer(sideMarginDp: Int = 0): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                val side = dp(sideMarginDp)
                setMargins(side, dp(2), side, dp(2))
            }
            layoutParams = lp
        }
    }

    private fun createKeyView(
        label: String,
        weight: Float,
        isAction: Boolean,
        highlighted: Boolean = false,
        compact: Boolean = false,
        onLongClick: (() -> Unit)? = null,
        onClick: () -> Unit
    ): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#F5F5F5"))
            setTextSize(
                TypedValue.COMPLEX_UNIT_SP,
                when {
                    compact -> 11f
                    isAction || label.length > 1 -> 11.5f
                    else -> 16f
                }
            )
            maxLines = 1
            background = keyDrawable(isAction, highlighted)
            layoutParams = LinearLayout.LayoutParams(0, dp(46), weight).apply {
                setMargins(dp(2), 0, dp(2), 0)
            }
            setOnClickListener { onClick() }
            if (onLongClick != null) {
                setOnLongClickListener {
                    onLongClick()
                    true
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createDelKeyView(weight: Float): TextView {
        return TextView(this).apply {
            text = "DEL"
            gravity = Gravity.CENTER
            typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#F5F5F5"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            background = keyDrawable(isAction = true, highlighted = false)
            layoutParams = LinearLayout.LayoutParams(0, dp(46), weight).apply {
                setMargins(dp(2), 0, dp(2), 0)
            }
            setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        v.isPressed = true
                        sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                        handler.postDelayed(deleteRunnable, 350L)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.isPressed = false
                        handler.removeCallbacks(deleteRunnable)
                        true
                    }
                    else -> false
                }
            }
        }
    }

    private fun keyDrawable(isAction: Boolean, highlighted: Boolean): StateListDrawable {
        val normalColor = when {
            highlighted -> Color.parseColor("#111111")
            isAction -> Color.parseColor("#000000")
            else -> Color.parseColor("#070707")
        }
        val borderColor = if (highlighted) {
            Color.parseColor("#DADADA")
        } else {
            Color.parseColor("#242424")
        }
        val pressedColor = Color.parseColor("#222222")

        val normal = GradientDrawable().apply {
            setColor(normalColor)
            setStroke(dp(1), borderColor)
        }
        val pressed = GradientDrawable().apply {
            setColor(pressedColor)
            setStroke(dp(1), Color.parseColor("#DADADA"))
        }

        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressed)
            addState(intArrayOf(), normal)
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }
}
