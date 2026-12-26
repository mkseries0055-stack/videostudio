package com.example.videostudio

import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView

// অডিও সেটিংসের Volume আর Edit Metadata ডায়ালগ
object Sheets4 {
    private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    private fun button(ctx: Context, label: String, filled: Boolean, onClick: () -> Unit): TextView {
        val d = { v: Int -> UI.dp(ctx, v) }
        return TextView(ctx).apply {
            text = label
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(if (filled) Color.WHITE else UI.blue)
            background = if (filled) UI.round(ctx, UI.blue, 10) else GradientDrawable().apply {
                setColor(Color.TRANSPARENT)
                cornerRadius = d(10).toFloat()
                setStroke(d(2), UI.blue)
            }
            setPadding(d(8), d(12), d(8), d(12))
            isClickable = true
            setOnClickListener { onClick() }
        }
    }

    // শিরোনাম + ভেতরের অংশ + CANCEL/OK। onOk true দিলে বন্ধ হয়।
    private fun show(
        ctx: Context,
        title: String,
        fill: (LinearLayout) -> Unit,
        onOk: () -> Boolean
    ) {
        val d = { v: Int -> UI.dp(ctx, v) }
        val dlg = Dialog(ctx)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UI.round(ctx, UI.card, 18)
            setPadding(d(22), d(20), d(22), d(16))
        }
        box.addView(TextView(ctx).apply {
            text = title
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(UI.blue)
        })
        fill(box)

        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(button(ctx, "CANCEL", false) { dlg.dismiss() }, LinearLayout.LayoutParams(0, WRAP, 1f))
        row.addView(
            button(ctx, "OK", true) { if (onOk()) dlg.dismiss() },
            LinearLayout.LayoutParams(0, WRAP, 1f).apply { leftMargin = d(12) }
        )
        box.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = d(16) })

        val scroll = ScrollView(ctx).apply { addView(box) }
        dlg.setContentView(scroll)
        dlg.window?.apply {
            setLayout((ctx.resources.displayMetrics.widthPixels * 0.88f).toInt(), WRAP)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        dlg.show()
    }

    // ভলিউম: ০% থেকে ৩০০%
    fun volume(ctx: Context, current: Int, onOk: (Int) -> Unit) {
        val d = { v: Int -> UI.dp(ctx, v) }
        var value = current.coerceIn(0, 300)

        show(ctx, "VOLUME", { box ->
            val valueText = TextView(ctx).apply {
                text = "$value%"
                textSize = 36f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(UI.textMain)
                gravity = Gravity.CENTER
            }
            box.addView(valueText, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = d(14) })

            val seek = SeekBar(ctx).apply {
                max = 60
                progress = value / 5
                progressTintList = ColorStateList.valueOf(UI.blue)
                thumbTintList = ColorStateList.valueOf(UI.blue)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                        value = p * 5
                        valueText.text = "$value%"
                    }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {}
                })
            }
            box.addView(seek, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = d(8) })

            val chips = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            for (p in listOf(50, 100, 150, 200)) {
                chips.addView(TextView(ctx).apply {
                    text = "$p%"
                    textSize = 13f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(UI.blue)
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        setColor(Color.TRANSPARENT)
                        cornerRadius = d(16).toFloat()
                        setStroke(d(1), UI.blue)
                    }
                    setPadding(d(12), d(6), d(12), d(6))
                    setOnClickListener { seek.progress = p / 5 }
                }, LinearLayout.LayoutParams(WRAP, WRAP).apply {
                    leftMargin = d(4)
                    rightMargin = d(4)
                })
            }
            box.addView(chips, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = d(12) })

            box.addView(TextView(ctx).apply {
                text = "১০০%-এর বেশি করলে আওয়াজ ফেটে যেতে পারে।"
                textSize = 12f
                setTextColor(UI.textSub)
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = d(10) })
        }) {
            onOk(value)
            true
        }
    }

    // মেটাডেটা: নাম, শিল্পী, অ্যালবাম ইত্যাদি
    fun metadata(ctx: Context, initial: Map<String, String>, onOk: (Map<String, String>) -> Unit) {
        val d = { v: Int -> UI.dp(ctx, v) }
        val keys = listOf(
            "title" to "Title",
            "artist" to "Artist",
            "album" to "Album",
            "genre" to "Genre",
            "date" to "Year",
            "comment" to "Comment"
        )
        val fields = ArrayList<Pair<String, EditText>>()

        show(ctx, "EDIT METADATA", { box ->
            for ((k, label) in keys) {
                box.addView(TextView(ctx).apply {
                    text = label
                    textSize = 12f
                    setTextColor(UI.textSub)
                }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = d(10) })
                val et = EditText(ctx).apply {
                    setText(initial[k] ?: "")
                    setTextColor(UI.textMain)
                    textSize = 15f
                    setSingleLine(true)
                    inputType = if (k == "date") InputType.TYPE_CLASS_NUMBER else InputType.TYPE_CLASS_TEXT
                    backgroundTintList = ColorStateList.valueOf(UI.blue)
                }
                fields.add(Pair(k, et))
                box.addView(et, LinearLayout.LayoutParams(MATCH, WRAP))
            }
        }) {
            val out = LinkedHashMap<String, String>()
            for ((k, et) in fields) out[k] = et.text.toString().trim()
            onOk(out)
            true
        }
    }
}
