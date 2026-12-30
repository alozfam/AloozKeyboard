package com.alooz.keyboard

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout

class SimpleKeyboardService : InputMethodService() {

    private var isBangla = false
    private var isCaps = false
    private var isDark = true
    private var buffer = StringBuilder()

    // বেসিক ফোনেটিক ডিকশনারি (ইচ্ছেমতো আরও শব্দ যোগ করতে পারবেন)
    private val phoneticMap = mapOf(
        "ami" to "আমি", "tumi" to "তুমি", "apni" to "আপনি", "kemon" to "কেমন",
        "aso" to "আছো", "acho" to "আছো", "bhalo" to "ভালো", "valo" to "ভালো",
        "bhai" to "ভাই", "vai" to "ভাই", "amar" to "আমার", "tomar" to "তোমার",
        "bangla" to "বাংলা", "bangladesh" to "বাংলাদেশ", "ki" to "কি", "koro" to "করো",
        "khaiso" to "খাইছো", "ghum" to "ঘুম", "nam" to "নাম", "kothay" to "কোথায়",
        "dhaka" to "ঢাকা", "rangpur" to "রংপুর", "alo" to "আলো", "hello" to "হ্যালো",
        "ok" to "ওকে", "hmm" to "হুম", "na" to "না", "ha" to "হ্যাঁ", "ei" to "এই"
    )

    override fun onCreateInputView(): View {
        return buildKeyboard()
    }

    private fun buildKeyboard(): View {
        val bgColor = if (isDark) Color.parseColor("#18181B") else Color.parseColor("#E4E4E7")
        val keyBgColor = if (isDark) Color.parseColor("#27272A") else Color.WHITE
        val textColor = if (isDark) Color.WHITE else Color.BLACK
        val accentColor = Color.parseColor("#3B82F6")

        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            setPadding(8, 12, 8, 16)
        }

        // টপ বার (মোড সুইচ ও থিম বাটন)
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(4, 0, 4, 8)
        }

        val langBtn = createKey(if (isBangla) "বাংলা (ফোনেটিক)" else "ENG (QWERTY)", accentColor, Color.WHITE) {
            isBangla = !isBangla
            buffer.clear()
            setInputView(buildKeyboard())
        }
        val themeBtn = createKey(if (isDark) "☀ Light" else "🌙 Dark", keyBgColor, textColor) {
            isDark = !isDark
            setInputView(buildKeyboard())
        }
        topBar.addView(langBtn, LinearLayout.LayoutParams(0, 90, 2f).apply { setMargins(4, 0, 4, 0) })
        topBar.addView(themeBtn, LinearLayout.LayoutParams(0, 90, 1f).apply { setMargins(4, 0, 4, 0) })
        mainLayout.addView(topBar)

        val rows = listOf(
            listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
            listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
            listOf("⇧", "z", "x", "c", "v", "b", "n", "m", "⌫"),
            listOf("123", ",", "SPACE", ".", "↵")
        )

        for (row in rows) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 130
                ).apply { setMargins(0, 4, 0, 4) }
            }

            for (key in row) {
                val weight = if (key == "SPACE") 4f else if (key == "⇧" || key == "⌫" || key == "↵") 1.5f else 1f
                val displayText = if (key == "SPACE") (if (isBangla) "স্পেস (বাংলা)" else "Space") else if (isCaps && key.length == 1) key.uppercase() else key
                val btnBg = if (key == "↵") accentColor else keyBgColor
                val btnText = if (key == "↵") Color.WHITE else textColor

                val btn = createKey(displayText, btnBg, btnText) {
                    handleKeyPress(key)
                }
                rowLayout.addView(btn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight).apply {
                    setMargins(4, 0, 4, 0)
                })
            }
            mainLayout.addView(rowLayout)
        }
        return mainLayout
    }

    private fun createKey(text: String, bgColor: Int, txtColor: Int, onClick: () -> Unit): Button {
        return Button(this).apply {
            this.text = text
            setTextColor(txtColor)
            setBackgroundColor(bgColor)
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, 0)
            setOnClickListener {
                vibrate()
                onClick()
            }
        }
    }

    private fun handleKeyPress(key: String) {
        val ic = currentInputConnection ?: return
        when (key) {
            "⌫" -> {
                if (buffer.isNotEmpty()) buffer.deleteCharAt(buffer.length - 1)
                ic.deleteSurroundingText(1, 0)
            }
            "⇧" -> {
                isCaps = !isCaps
                setInputView(buildKeyboard())
            }
            "SPACE" -> {
                commitPhoneticWord()
                ic.commitText(" ", 1)
            }
            "↵" -> {
                commitPhoneticWord()
                ic.commitText("\n", 1)
            }
            else -> {
                val charToInsert = if (isCaps && key.length == 1) key.uppercase() else key
                if (isBangla && key.length == 1 && key[0].isLetter()) {
                    buffer.append(key.lowercase())
                }
                ic.commitText(charToInsert, 1)
            }
        }
    }

    private fun commitPhoneticWord() {
        if (!isBangla || buffer.isEmpty()) return
        val word = buffer.toString()
        val banglaWord = phoneticMap[word]
        if (banglaWord != null) {
            currentInputConnection?.deleteSurroundingText(word.length, 0)
            currentInputConnection?.commitText(banglaWord, 1)
        }
        buffer.clear()
    }

    private fun vibrate() {
        val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(25)
        }
    }
}
