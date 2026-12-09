package com.glasskb.ime

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.SeekBar
import android.widget.TextView

class GlassKeyboardService : InputMethodService() {

    private var outerContainer: FrameLayout? = null
    private var keyboardRoot: LinearLayout? = null

    private var panelKeys: LinearLayout? = null
    private var panelHomeMenu: LinearLayout? = null
    private var panelEmoji: LinearLayout? = null
    private var panelClipboard: LinearLayout? = null
    private var panelResize: LinearLayout? = null

    private var isShift = false
    private var isSymbols = false
    private var currentEmojiCategory = 0

    private var keyPopupWindow: PopupWindow? = null
    private var keyPopupText: TextView? = null

    private lateinit var clipboardManager: ClipboardManager
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        captureSystemClipboard()
    }

    private val handler = Handler(Looper.getMainLooper())
    private val deleteRunnable = object : Runnable {
        override fun run() {
            currentInputConnection?.deleteSurroundingText(1, 0)
            handler.postDelayed(this, 55)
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

    private val emojiCategories = listOf(
        "😊" to listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂",
            "🙂", "🙃", "😉", "😊", "😇", "🥰", "😍", "🤩",
            "😘", "😗", "😚", "😙", "🥲", "😋", "😛", "😜",
            "🤪", "😝", "🤑", "🤗", "🤭", "🤫", "🤔", "🤐",
            "🤨", "😐", "😑", "😶", "😏", "😒", "🙄", "😬",
            "🤥", "😌", "😔", "😪", "🤤", "😴", "😷", "🤒",
            "🤕", "🤢", "🤮", "🤧", "🥵", "🥶", "🥴", "😵",
            "🤯", "🤠", "🥳", "🥸", "😎", "🤓", "🧐", "😕",
            "😟", "🙁", "☹️", "😮", "😯", "😲", "😳", "🥺",
            "😦", "😧", "😨", "😰", "😥", "😢", "😭", "😱",
            "😖", "😣", "😞", "😓", "😩", "😫", "🥱", "😤",
            "😡", "😠", "🤬", "😈", "👿", "💀", "💩", "🤡"
        ),
        "👋" to listOf(
            "👋", "🤚", "🖐️", "✋", "🖖", "👌", "🤌", "🤏",
            "✌️", "🤞", "🤟", "🤘", "🤙", "👈", "👉", "👆",
            "👇", "☝️", "👍", "👎", "✊", "👊", "🤛", "🤜",
            "👏", "🙌", "👐", "🤲", "🤝", "🙏", "✍️", "💪",
            "🦾", "🦵", "🦶", "👂", "👃", "🧠", "🫀", "👀",
            "👁️", "👅", "👄", "👶", "🧒", "👦", "👧", "🧑",
            "👨", "👩", "🧓", "👴", "👵", "👮", "🕵️", "💂",
            "👷", "🤴", "👸", "👳", "👲", "🧕", "🤵", "👰"
        ),
        "🐱" to listOf(
            "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼",
            "🐻‍❄️", "🐨", "🐯", "🦁", "🐮", "🐷", "🐸", "🐵",
            "🙈", "🙉", "🙊", "🐒", "🐔", "🐧", "🐦", "🐤",
            "🦆", "🦅", "🦉", "🦇", "🐺", "🐗", "🐴", "🦄",
            "🐝", "🐛", "🦋", "🐌", "🐞", "🐜", "🐢", "🐍",
            "🦎", "🦖", "🦕", "🐙", "🦑", "🦐", "🦞", "🦀",
            "🐡", "🐠", "🐟", "🐬", "🐳", "🐋", "🦈", "🐊",
            "🌸", "🌹", "🌺", "🌻", "🌼", "🌷", "🌱", "🌲",
            "🌳", "🌴", "🌵", "🍀", "🍁", "🍂", "🍃", "🌍",
            "🌙", "⭐", "🌟", "✨", "⚡", "🔥", "🌈", "☀️"
        ),
        "🍔" to listOf(
            "🍏", "🍎", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇",
            "🍓", "🫐", "🍈", "🍒", "🍑", "🥭", "🍍", "🥥",
            "🥝", "🍅", "🥑", "🥦", "🥬", "🥒", "🌶️", "🌽",
            "🥕", "🧄", "🧅", "🥔", "🍠", "🥐", "🥯", "🍞",
            "🥖", "🥨", "🧀", "🥚", "🍳", "🥞", "🧇", "🥓",
            "🥩", "🍗", "🍖", "🌭", "🍔", "🍟", "🍕", "🥪",
            "🥙", "🌮", "🌯", "🥗", "🍝", "🍜", "🍲", "🍛",
            "🍣", "🍱", "🥟", "🍤", "🍙", "🍚", "🍘", "🍦",
            "🍧", "🍨", "🍩", "🍪", "🎂", "🍰", "🧁", "🍫",
            "🍬", "🍭", "☕", "🍵", "🧋", "🥤", "🧃", "🍹"
        ),
        "⚽" to listOf(
            "⚽", "🏀", "🏈", "⚾", "🥎", "🎾", "🏐", "🏉",
            "🥏", "🎱", "🏓", "🏸", "🏒", "🥊", "🥋", "⛳",
            "⛸️", "🎣", "🎽", "🎿", "🎮", "🕹️", "🎲", "🧩",
            "♟️", "🎭", "🎨", "🎬", "🎤", "🎧", "🎼", "🎹",
            "🥁", "🎷", "🎺", "🎸", "🎻", "🚗", "🚕", "🚙",
            "🚌", "🏎️", "🚓", "🚑", "🚒", "🚐", "🚚", "🚜",
            "🏍️", "🚲", "🛴", "🚨", "✈️", "🚀", "🛸", "⛵",
            "⌚", "📱", "💻", "⌨️", "🖥️", "🖨️", "📷", "🎥",
            "📺", "📻", "⏰", "💡", "🔦", "💸", "💵", "💳",
            "💎", "⚖️", "🔧", "🔨", "⚙️", "🔒", "🔑", "🎁"
        ),
        "❤️" to listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
            "🤎", "💔", "❤️‍🔥", "❣️", "💕", "💞", "💓", "💗",
            "💖", "💘", "💝", "💟", "☮️", "✝️", "☪️", "🕉️",
            "☸️", "✡️", "🔯", "🕎", "☯️", "☦️", "🛐", "⛎",
            "♈", "♉", "♊", "♋", "♌", "♍", "♎", "♏",
            "♐", "♑", "♒", "♓", "🆔", "⚛️", "🉑", "☢️",
            "☣️", "📴", "📳", "🆚", "💮", "🉐", "㊙️", "㊗️",
            "🈴", "🈵", "🈹", "🈲", "🅰️", "🅱️", "🆎", "🆑",
            "🅾️", "🆘", "❌", "⭕", "🛑", "⛔", "📛", "🚫",
            "💯", "💢", "♨️", "🚷", "🚯", "🚳", "🚱", "🔞",
            "✅", "☑️", "✔️", "❎", "➕", "➖", "➗", "✖️",
            "♾️", "💲", "💱", "™️", "©️", "®️", "〰️", "➰"
        )
    )

    override fun onCreate() {
        super.onCreate()
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboardManager.addPrimaryClipChangedListener(clipListener)
        captureSystemClipboard()
    }

    override fun onDestroy() {
        super.onDestroy()
        dismissKeyPopup()
        try {
            clipboardManager.removePrimaryClipChangedListener(clipListener)
        } catch (_: Exception) {
        }
    }

    @SuppressLint("InflateParams")
    override fun onCreateInputView(): View {
        outerContainer = layoutInflater.inflate(R.layout.keyboard_glass_view, null) as FrameLayout
        keyboardRoot = outerContainer!!.findViewById(R.id.keyboardRoot)

        panelKeys = outerContainer!!.findViewById(R.id.panelKeys)
        panelHomeMenu = outerContainer!!.findViewById(R.id.panelHomeMenu)
        panelEmoji = outerContainer!!.findViewById(R.id.panelEmoji)
        panelClipboard = outerContainer!!.findViewById(R.id.panelClipboard)
        panelResize = outerContainer!!.findViewById(R.id.panelResize)

        setupKeyPopup()
        setupToolbarAndMenus()
        setupEmojiPanel()
        setupResizePanel()
        applyDimensionsAndTheme()
        renderKeyboard()

        return outerContainer!!
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        applyDimensionsAndTheme()
        showPanel(panelKeys)
        renderKeyboard()
    }

    private fun setupKeyPopup() {
        val density = resources.displayMetrics.density
        keyPopupText = TextView(this).apply {
            setBackgroundResource(R.drawable.bg_key_popup_glass)
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#111827"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            elevation = 12f
        }
        keyPopupWindow = PopupWindow(
            keyPopupText,
            (46 * density).toInt(),
            (54 * density).toInt(),
            false
        ).apply {
            isTouchable = false
            isClippingEnabled = false
        }
    }

    private fun showKeyPopup(anchor: View, label: String) {
        val popup = keyPopupWindow ?: return
        val tv = keyPopupText ?: return
        val root = outerContainer ?: return

        tv.text = label
        val loc = IntArray(2)
        anchor.getLocationInWindow(loc)

        val popupW = popup.width
        val popupH = popup.height
        val x = loc[0] + (anchor.width - popupW) / 2
        val y = loc[1] - popupH - (6 * resources.displayMetrics.density).toInt()

        if (popup.isShowing) {
            popup.update(x, y, popupW, popupH)
        } else {
            popup.showAtLocation(root, Gravity.NO_GRAVITY, x, y)
        }

        tv.scaleX = 0.72f
        tv.scaleY = 0.72f
        tv.animate()
            .scaleX(1.04f)
            .scaleY(1.04f)
            .setDuration(65)
            .setInterpolator(OvershootInterpolator(2.0f))
            .start()
    }

    private fun dismissKeyPopup() {
        try {
            if (keyPopupWindow?.isShowing == true) {
                keyPopupWindow?.dismiss()
            }
        } catch (_: Exception) {
        }
    }

    private fun showPanel(target: View?) {
        dismissKeyPopup()
        listOf(panelKeys, panelHomeMenu, panelEmoji, panelClipboard, panelResize).forEach { panel ->
            panel?.visibility = if (panel == target) View.VISIBLE else View.GONE
        }
    }

    private fun setupToolbarAndMenus() {
        val root = outerContainer ?: return

        val btnHome = root.findViewById<TextView>(R.id.btnToolHome)
        val btnEmoji = root.findViewById<TextView>(R.id.btnToolEmoji)
        val btnClip = root.findViewById<TextView>(R.id.btnToolClip)
        val btnCopy = root.findViewById<TextView>(R.id.btnToolCopy)
        val btnPaste = root.findViewById<TextView>(R.id.btnToolPaste)

        attachBounceClick(btnHome) {
            if (panelHomeMenu?.visibility == View.VISIBLE) {
                showPanel(panelKeys)
            } else {
                showPanel(panelHomeMenu)
            }
        }

        attachBounceClick(btnEmoji) {
            if (panelEmoji?.visibility == View.VISIBLE) {
                showPanel(panelKeys)
            } else {
                renderEmojiGrid()
                showPanel(panelEmoji)
            }
        }

        attachBounceClick(btnClip) {
            if (panelClipboard?.visibility == View.VISIBLE) {
                showPanel(panelKeys)
            } else {
                captureSystemClipboard()
                renderClipboardList()
                showPanel(panelClipboard)
            }
        }

        attachBounceClick(btnCopy) {
            performCopyAction(btnCopy)
        }

        attachBounceClick(btnPaste) {
            performPasteAction()
        }

        // Item di dalam Menu Home
        attachBounceClick(root.findViewById(R.id.menuItemEmoji)) {
            renderEmojiGrid()
            showPanel(panelEmoji)
        }

        attachBounceClick(root.findViewById(R.id.menuItemClipboard)) {
            captureSystemClipboard()
            renderClipboardList()
            showPanel(panelClipboard)
        }

        attachBounceClick(root.findViewById(R.id.menuItemResize)) {
            syncResizeSliders()
            showPanel(panelResize)
        }

        attachBounceClick(root.findViewById(R.id.menuItemSelectAll)) {
            currentInputConnection?.performContextMenuAction(android.R.id.selectAll)
            showPanel(panelKeys)
        }

        attachBounceClick(root.findViewById(R.id.menuItemCut)) {
            val selected = currentInputConnection?.getSelectedText(0)?.toString()
            if (!selected.isNullOrEmpty()) {
                copyTextToSystem(selected)
            }
            currentInputConnection?.performContextMenuAction(android.R.id.cut)
            showPanel(panelKeys)
        }

        attachBounceClick(root.findViewById(R.id.menuItemBackToKeys)) {
            showPanel(panelKeys)
        }

        // Tombol di dalam Panel Clipboard
        attachBounceClick(root.findViewById(R.id.btnClearClipboard)) {
            ThemePrefs.clearClipboardHistory(this)
            renderClipboardList()
        }

        attachBounceClick(root.findViewById(R.id.btnClipBack)) {
            showPanel(panelKeys)
        }
    }

    private fun performCopyAction(feedbackView: TextView) {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)?.toString()
        if (!selected.isNullOrEmpty()) {
            copyTextToSystem(selected)
        } else {
            ic.performContextMenuAction(android.R.id.copy)
            handler.postDelayed({ captureSystemClipboard() }, 120)
        }
        val oldText = feedbackView.text
        feedbackView.text = "Tersalin ✓"
        handler.postDelayed({ feedbackView.text = oldText }, 900)
    }

    private fun performPasteAction() {
        val ic = currentInputConnection ?: return
        val clip = clipboardManager.primaryClip
        val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
        if (!text.isNullOrEmpty()) {
            ic.commitText(text, 1)
        } else {
            ic.performContextMenuAction(android.R.id.paste)
        }
    }

    private fun copyTextToSystem(text: String) {
        val clip = ClipData.newPlainText("GlassKeyboard", text)
        clipboardManager.setPrimaryClip(clip)
        ThemePrefs.addClipboardItem(this, text)
    }

    private fun captureSystemClipboard() {
        try {
            val clip = clipboardManager.primaryClip ?: return
            if (clip.itemCount > 0) {
                val text = clip.getItemAt(0).coerceToText(this)?.toString()
                if (!text.isNullOrBlank()) {
                    ThemePrefs.addClipboardItem(this, text)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun renderClipboardList() {
        val container = outerContainer?.findViewById<LinearLayout>(R.id.clipboardListContainer) ?: return
        container.removeAllViews()

        val items = ThemePrefs.getClipboardHistory(this)
        val density = resources.displayMetrics.density

        if (items.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = "Belum ada riwayat salinan.\nSalin teks apa saja, otomatis muncul di sini."
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#4B5563"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setPadding(0, (36 * density).toInt(), 0, 0)
            }
            container.addView(emptyTv)
            return
        }

        items.forEach { clipText ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundResource(R.drawable.bg_key_glass)
                setPadding(
                    (10 * density).toInt(),
                    (8 * density).toInt(),
                    (8 * density).toInt(),
                    (8 * density).toInt()
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, 0, (6 * density).toInt())
                }
            }

            val textTv = TextView(this).apply {
                text = clipText
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(Color.parseColor("#111827"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val deleteBtn = TextView(this).apply {
                text = "✕"
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#6B7280"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                layoutParams = LinearLayout.LayoutParams((32 * density).toInt(), (32 * density).toInt())
            }

            attachBounceClick(row) {
                currentInputConnection?.commitText(clipText, 1)
                copyTextToSystem(clipText)
            }

            attachBounceClick(deleteBtn) {
                ThemePrefs.removeClipboardItem(this, clipText)
                renderClipboardList()
            }

            row.addView(textTv)
            row.addView(deleteBtn)
            container.addView(row)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupEmojiPanel() {
        val root = outerContainer ?: return
        val catBar = root.findViewById<LinearLayout>(R.id.emojiCategoryBar)
        val density = resources.displayMetrics.density

        catBar.removeAllViews()
        emojiCategories.forEachIndexed { index, (icon, _) ->
            val tab = TextView(this).apply {
                text = icon
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                setBackgroundResource(
                    if (index == currentEmojiCategory) R.drawable.bg_key_action_glass
                    else R.drawable.bg_key_glass
                )
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                    setMargins((2 * density).toInt(), 0, (2 * density).toInt(), 0)
                }
            }
            attachBounceClick(tab) {
                currentEmojiCategory = index
                setupEmojiPanel()
                renderEmojiGrid()
            }
            catBar.addView(tab)
        }

        attachBounceClick(root.findViewById(R.id.btnEmojiBack)) {
            showPanel(panelKeys)
        }

        attachBounceClick(root.findViewById(R.id.btnEmojiSpace)) {
            currentInputConnection?.commitText(" ", 1)
        }

        val btnEmojiDel = root.findViewById<TextView>(R.id.btnEmojiDel)
        btnEmojiDel.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    v.animate().scaleX(0.90f).scaleY(0.90f).setDuration(45).start()
                    currentInputConnection?.deleteSurroundingText(1, 0)
                    handler.postDelayed(deleteRunnable, 350)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    v.animate().scaleX(1f).scaleY(1f)
                        .setInterpolator(OvershootInterpolator(2.2f))
                        .setDuration(100).start()
                    handler.removeCallbacks(deleteRunnable)
                    true
                }
                else -> false
            }
        }
    }

    private fun renderEmojiGrid() {
        val grid = outerContainer?.findViewById<LinearLayout>(R.id.emojiGridContainer) ?: return
        grid.removeAllViews()

        val emojis = emojiCategories[currentEmojiCategory].second
        val columns = 8
        val density = resources.displayMetrics.density
        val cellHeight = (40 * density).toInt()

        emojis.chunked(columns).forEach { rowEmojis ->
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    cellHeight
                )
            }
            for (i in 0 until columns) {
                val emojiStr = rowEmojis.getOrNull(i) ?: ""
                val cell = TextView(this).apply {
                    text = emojiStr
                    gravity = Gravity.CENTER
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                }
                if (emojiStr.isNotEmpty()) {
                    attachBounceClick(cell) {
                        currentInputConnection?.commitText(emojiStr, 1)
                    }
                }
                rowLayout.addView(cell)
            }
            grid.addView(rowLayout)
        }
    }

    private fun setupResizePanel() {
        val root = outerContainer ?: return
        val seekH = root.findViewById<SeekBar>(R.id.seekKbHeight)
        val seekW = root.findViewById<SeekBar>(R.id.seekKbWidth)
        val txtH = root.findViewById<TextView>(R.id.txtHeightLabel)
        val txtW = root.findViewById<TextView>(R.id.txtWidthLabel)

        syncResizeSliders()

        seekH.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val percent = 70 + progress
                txtH.text = "Tinggi Keyboard: $percent%"
                if (fromUser) {
                    ThemePrefs.setHeightPercent(this@GlassKeyboardService, percent)
                    applyDimensionsAndTheme()
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        seekW.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val percent = 75 + progress
                txtW.text = "Lebar Keyboard: $percent%"
                if (fromUser) {
                    ThemePrefs.setWidthPercent(this@GlassKeyboardService, percent)
                    applyDimensionsAndTheme()
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        attachBounceClick(root.findViewById(R.id.btnResizeReset)) {
            ThemePrefs.setHeightPercent(this, 100)
            ThemePrefs.setWidthPercent(this, 100)
            syncResizeSliders()
            applyDimensionsAndTheme()
        }

        attachBounceClick(root.findViewById(R.id.btnResizeDone)) {
            showPanel(panelKeys)
        }
    }

    private fun syncResizeSliders() {
        val root = outerContainer ?: return
        val h = ThemePrefs.getHeightPercent(this)
        val w = ThemePrefs.getWidthPercent(this)
        root.findViewById<SeekBar>(R.id.seekKbHeight).progress = (h - 70).coerceIn(0, 70)
        root.findViewById<SeekBar>(R.id.seekKbWidth).progress = (w - 75).coerceIn(0, 25)
        root.findViewById<TextView>(R.id.txtHeightLabel).text = "Tinggi Keyboard: $h%"
        root.findViewById<TextView>(R.id.txtWidthLabel).text = "Lebar Keyboard: $w%"
    }

    private fun applyDimensionsAndTheme() {
        val kb = keyboardRoot ?: return
        val isGlass = ThemePrefs.isGlassEnabled(this)
        val opacity = ThemePrefs.getOpacity(this) / 100f
        val heightPercent = ThemePrefs.getHeightPercent(this)
        val widthPercent = ThemePrefs.getWidthPercent(this)

        kb.setBackgroundResource(
            if (isGlass) R.drawable.bg_keyboard_glass else R.drawable.bg_keyboard_default
        )
        kb.alpha = if (isGlass) opacity else 1.0f

        // Atur lebar keyboard proporsional terhadap lebar layar
        val screenWidth = resources.displayMetrics.widthPixels
        val targetWidth = if (widthPercent >= 100) {
            FrameLayout.LayoutParams.MATCH_PARENT
        } else {
            (screenWidth * (widthPercent / 100f)).toInt()
        }
        kb.layoutParams = FrameLayout.LayoutParams(
            targetWidth,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER_HORIZONTAL
        )

        // Atur tinggi setiap baris tombol berdasarkan persentase tinggi
        val density = resources.displayMetrics.density
        val rowHeightPx = (46f * (heightPercent / 100f) * density).toInt()
        val marginBottomPx = (7f * (heightPercent / 100f) * density).toInt()

        listOf(R.id.row1, R.id.row2, R.id.row3, R.id.row4).forEachIndexed { idx, rowId ->
            val row = kb.findViewById<LinearLayout>(rowId)
            val lp = row.layoutParams as LinearLayout.LayoutParams
            lp.height = rowHeightPx
            lp.bottomMargin = if (idx < 3) marginBottomPx else 0
            row.layoutParams = lp
        }
    }

    private fun renderKeyboard() {
        val kb = keyboardRoot ?: return
        val isGlass = ThemePrefs.isGlassEnabled(this)
        val rowIds = listOf(R.id.row1, R.id.row2, R.id.row3, R.id.row4)
        val activeRows = if (isSymbols) symbolRows else alphaRows

        rowIds.forEachIndexed { index, rowId ->
            val rowLayout = kb.findViewById<LinearLayout>(rowId)
            rowLayout.removeAllViews()
            activeRows[index].forEach { keyCode ->
                rowLayout.addView(createKeyView(keyCode, isGlass))
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createKeyView(code: String, isGlass: Boolean): TextView {
        val isActionKey = code in listOf("SHIFT", "DEL", "123", "ABC", "ENTER")
        val displayLabel = when (code) {
            "SHIFT" -> if (isShift) "⬆" else "⇧"
            "DEL" -> "⌫"
            "SPACE" -> "spasi"
            "ENTER" -> "↵"
            else -> if (isShift && !isSymbols) code.uppercase() else code
        }

        val tv = TextView(this).apply {
            text = displayLabel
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
                    v.animate()
                        .scaleX(0.88f)
                        .scaleY(0.88f)
                        .setDuration(40)
                        .start()

                    // Tampilkan gelembung kaca preview untuk huruf/angka/simbol
                    if (!isActionKey && code != "SPACE") {
                        showKeyPopup(v, displayLabel)
                    }

                    if (code == "DEL") {
                        currentInputConnection?.deleteSurroundingText(1, 0)
                        handler.postDelayed(deleteRunnable, 350)
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    v.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setInterpolator(OvershootInterpolator(2.4f))
                        .setDuration(110)
                        .start()

                    dismissKeyPopup()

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

    @SuppressLint("ClickableViewAccessibility")
    private fun attachBounceClick(view: View, onClick: () -> Unit) {
        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(45).start()
                    true
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    v.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setInterpolator(OvershootInterpolator(2.0f))
                        .setDuration(95)
                        .start()
                    onClick()
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    v.animate().scaleX(1f).scaleY(1f).setDuration(80).start()
                    true
                }
                else -> false
            }
        }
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
