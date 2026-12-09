package com.glasskb.ime

import android.annotation.SuppressLint
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.TextView

class GlassKeyboardService : InputMethodService() {

    private var rootView: LinearLayout? = null
    private var isShift = false
    private var isSymbols = false

    private val handler = Handler(Looper.getMainLooper())
    private val deleteRunnable = object : Runnable {
        override fun run() {
            currentInputConnection?.deleteSurroundingText(1, 0)
            handler.postDelayed(this, 60)
        }
    }

    private val alphaRows = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("SHIFT", "z", "x", "c", "v", "b", "n", "m", "DEL"),
        listOf("123", ",", "SPACE", ".", "ENTER")
    )

    private val symbolRows = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("-", "/", ":", ";", "(", ")", "Rp", "&", "@", "\""),
        listOf("ABC", ".", ",", "?", "!", "'", "_", "+", "DEL"),
        listOf("ABC", ",", "SPACE", ".", "ENTER")
    )

    override fun onCreateInputView(): View {
        rootView = layoutInflater.inflate(R.layout.keyboard_glass_view, null) as LinearLayout
        renderKeyboard()
        return rootView!!
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        renderKeyboard()
    }

    private fun renderKeyboard() {
        val root = rootView ?: return
        val isGlass = ThemePrefs.isGlassEnabled(this)
        val opacity = ThemePrefs.getOpacity(this) / 100f

        root.setBackgroundResource(
            if (isGlass) R.drawable.bg_keyboard_glass else R.drawable.bg_keyboard_default
        )
        root.alpha = if (isGlass) opacity else 1.0f

        val rowIds = listOf(R.id.row1, R.id.row2, R.id.row3, R.id.row4)
        val activeRows = if (isSymbols) symbolRows else alphaRows

        rowIds.forEachIndexed { index, rowId ->
            val rowLayout = root.findViewById<LinearLayout>(rowId)
            rowLayout.removeAllViews()
            activeRows[index].forEach { keyCode ->
                rowLayout.addView(createKeyView(keyCode, isGlass))
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createKeyView(code: String, isGlass: Boolean): TextView {
        val isActionKey = code in listOf("SHIFT", "DEL", "123", "ABC", "ENTER")
        val tv = TextView(this).apply {
            text = when (code) {
                "SHIFT" -> if (isShift) "⬆" else "⇧"
                "DEL" -> "⌫"
                "SPACE" -> "spasi"
                "ENTER" -> "↵"
                else -> if (isShift && !isSymbols) code.uppercase() else code
            }
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#111827"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (code == "SPACE") 15f else 19f)
            elevation = if (isGlass) 4f else 1f
            setBackgroundResource(
                when {
                    !isGlass -> R.drawable.bg_key_default
                    isActionKey -> R.drawable.bg_key_action_glass
                    else -> R.drawable.bg_key_glass
                }
            )
        }

        val weight = when (code) {
            "SPACE" -> 4.5f
            "SHIFT", "DEL", "123", "ABC", "ENTER" -> 1.5f
            else -> 1f
        }

        val marginPx = (3 * resources.displayMetrics.density).toInt()
        tv.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight).apply {
            setMargins(marginPx, 0, marginPx, 0)
        }

        tv.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(45).start()
                    if (code == "DEL") {
                        currentInputConnection?.deleteSurroundingText(1, 0)
                        handler.postDelayed(deleteRunnable, 350)
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    v.animate().scaleX(1f).scaleY(1f).setDuration(60).start()
                    if (code == "DEL") {
                        handler.removeCallbacks(deleteRunnable)
                    } else if (event.action == MotionEvent.ACTION_UP) {
                        handleKeyPress(code)
                    }
                    true
                }
                else -> false
            }
        }
        return tv
    }

    private fun handleKeyPress(code: String) {
        val ic = currentInputConnection ?: return
        when (code) {
            "SHIFT" -> {
                isShift = !isShift
                renderKeyboard()
            }
            "123" -> {
                isSymbols = true
                renderKeyboard()
            }
            "ABC" -> {
                isSymbols = false
                renderKeyboard()
            }
            "SPACE" -> ic.commitText(" ", 1)
            "ENTER" -> ic.commitText("\n", 1)
            else -> {
                val output = if (isShift && !isSymbols) code.uppercase() else code
                ic.commitText(output, 1)
                if (isShift) {
                    isShift = false
                    renderKeyboard()
                }
            }
        }
    }
}
