package com.siddhant.replymate

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.concurrent.thread

class ReplyMateImeService : InputMethodService() {
    private var selectedMood = "Friendly"
    private var capsLock = false
    private var root: LinearLayout? = null
    private var suggestions: LinearLayout? = null
    private var messageLabel: TextView? = null
    private var lastSignature = ""
    private var lastMessage = ""
    private val handler = Handler(Looper.getMainLooper())

    private val notificationPrefs by lazy {
        getSharedPreferences(ReplyMateNotificationListener.PREFS, MODE_PRIVATE)
    }

    private val notificationWatcher = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "message") {
            val newMessage = notificationPrefs.getString("message", "").orEmpty()
            if (newMessage.isNotBlank() && newMessage != lastMessage) {
                handler.post { generateForLatestNotification() }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        notificationPrefs.registerOnSharedPreferenceChangeListener(notificationWatcher)
    }

    override fun onDestroy() {
        notificationPrefs.unregisterOnSharedPreferenceChangeListener(notificationWatcher)
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(6), dp(8), dp(7))
            background = rounded(Color.rgb(31, 37, 52), 0f)
        }
        root = panel

        panel.addView(TextView(this).apply {
            text = "ReplyMate AI"
            textSize = 15f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            setPadding(dp(5), 0, dp(5), dp(4))
        })

        messageLabel = TextView(this).apply {
            text = "Waiting for a WhatsApp message notification…"
            textSize = 12f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(Color.rgb(209, 215, 228))
            setPadding(dp(9), dp(6), dp(9), dp(6))
            background = rounded(Color.rgb(43, 50, 68), 10f)
            maxLines = 2
        }
        panel.addView(messageLabel)

        val moodRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        listOf("Friendly", "Funny", "Caring", "Professional", "Confident").forEach { mood ->
            moodRow.addView(smallButton(mood) {
                selectedMood = mood
                lastSignature = ""
                for (i in 0 until moodRow.childCount) {
                    val button = moodRow.getChildAt(i) as Button
                    val active = button.text.toString() == selectedMood
                    button.background = rounded(if (active) Color.rgb(99, 126, 255) else Color.rgb(55, 63, 82), 9f)
                }
                generateForLatestNotification()
            }, LinearLayout.LayoutParams(0, dp(34), 1f).apply { setMargins(dp(2), dp(5), dp(2), dp(4)) })
        }
        panel.addView(moodRow)

        suggestions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(1), 0, dp(3))
        }
        panel.addView(suggestions)

        val topRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        "qwertyuiop".forEach { ch ->
            topRow.addView(key(ch.toString()) {
                val letter = if (capsLock) ch.toString().uppercase() else ch.toString()
                currentInputConnection?.commitText(letter, 1)
            }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
        }
        panel.addView(topRow)

        val homeRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        "asdfghjkl".forEach { ch ->
            homeRow.addView(key(ch.toString()) {
                val letter = if (capsLock) ch.toString().uppercase() else ch.toString()
                currentInputConnection?.commitText(letter, 1)
            }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { setMargins(dp(3), dp(2), dp(3), dp(2)) })
        }
        panel.addView(homeRow)

        val bottomLetterRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        bottomLetterRow.addView(specialKey("⇧") {
            capsLock = !capsLock
        }, LinearLayout.LayoutParams(dp(48), dp(46)).apply { setMargins(dp(2), dp(2), dp(3), dp(2)) })
        "zxcvbnm".forEach { ch ->
            bottomLetterRow.addView(key(ch.toString()) {
                val letter = if (capsLock) ch.toString().uppercase() else ch.toString()
                currentInputConnection?.commitText(letter, 1)
            }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
        }
        bottomLetterRow.addView(specialKey("⌫") {
            currentInputConnection?.deleteSurroundingText(1, 0)
        }, LinearLayout.LayoutParams(dp(48), dp(46)).apply { setMargins(dp(3), dp(2), dp(2), dp(2)) })
        panel.addView(bottomLetterRow)

        val bottom = LinearLayout(this).apply { gravity = Gravity.CENTER }
        bottom.addView(specialKey("?123") {}, LinearLayout.LayoutParams(dp(58), dp(46)).apply { setMargins(dp(2), dp(2), dp(3), dp(2)) })
        bottom.addView(specialKey(",") {
            currentInputConnection?.commitText(",", 1)
        }, LinearLayout.LayoutParams(dp(42), dp(46)).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
        bottom.addView(specialKey("space") {
            currentInputConnection?.commitText(" ", 1)
        }, LinearLayout.LayoutParams(0, dp(46), 3f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
        bottom.addView(specialKey(".") {
            currentInputConnection?.commitText(".", 1)
        }, LinearLayout.LayoutParams(dp(42), dp(46)).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
        bottom.addView(specialKey("enter") {
            currentInputConnection?.commitText("\n", 1)
        }, LinearLayout.LayoutParams(dp(58), dp(46)).apply { setMargins(dp(3), dp(2), dp(2), dp(2)) })
        panel.addView(bottom)

        generateForLatestNotification()
        return panel
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        generateForLatestNotification()
    }

    private fun generateForLatestNotification() {
        val target = suggestions ?: return
        val message = notificationPrefs.getString("message", "").orEmpty()
        val title = notificationPrefs.getString("title", "").orEmpty()
        lastMessage = message
        if (message.isBlank()) {
            messageLabel?.text = "No message preview yet. Enable notification access and wait for a WhatsApp message."
            target.removeAllViews()
            target.addView(infoText("No notification preview available."))
            return
        }

        messageLabel?.text = "WhatsApp / message preview · $title\n${message.take(180)}"
        val signature = "$title|$message|${notificationPrefs.getLong("received_at", 0L)}"
        if (signature == lastSignature && target.childCount > 1) return
        lastSignature = signature
        target.removeAllViews()
        val loading = infoText("Generating 3 $selectedMood replies…")
        target.addView(loading)

        thread {
            try {
                val result = AiReplyClient.generate(this, message, selectedMood)
                handler.post {
                    target.removeAllViews()
                    target.addView(infoText("AI suggestions · ${result.provider} · Tap to insert"))
                    result.replies.forEachIndexed { index, reply ->
                        target.addView(suggestionButton("${index + 1}.  $reply") {
                            currentInputConnection?.commitText(reply, 1)
                        })
                    }
                }
            } catch (e: Exception) {
                handler.post {
                    target.removeAllViews()
                    target.addView(infoText(e.message ?: "AI unavailable. Check API key and internet."))
                }
            }
        }
    }

    private fun infoText(value: String) = TextView(this).apply {
        text = value
        textSize = 11f
        setTextColor(Color.rgb(180, 193, 220))
        setPadding(dp(7), dp(5), dp(7), dp(5))
    }

    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius
    }

    private fun key(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = 18f
        isAllCaps = false
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        setTextColor(Color.rgb(28, 32, 42))
        background = rounded(Color.rgb(248, 249, 252), 8f)
        stateListAnimator = null
        setPadding(0, 0, 0, 0)
        setOnClickListener { action() }
    }

    private fun specialKey(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = if (value.length > 3) 11f else 14f
        isAllCaps = false
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(Color.rgb(238, 241, 248))
        background = rounded(Color.rgb(55, 63, 82), 8f)
        stateListAnimator = null
        setPadding(dp(3), 0, dp(3), 0)
        setOnClickListener { action() }
    }

    private fun smallButton(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = 10f
        isAllCaps = false
        setTextColor(Color.WHITE)
        background = rounded(if (value == selectedMood) Color.rgb(99, 126, 255) else Color.rgb(38, 48, 84), 10f)
        stateListAnimator = null
        setPadding(0, 0, 0, 0)
        setOnClickListener { action() }
    }

    private fun suggestionButton(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = 12f
        isAllCaps = false
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        setTextColor(Color.WHITE)
        background = rounded(Color.rgb(42, 57, 91), 12f)
        stateListAnimator = null
        setPadding(dp(12), dp(5), dp(12), dp(5))
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(2), 0, dp(2)) }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
