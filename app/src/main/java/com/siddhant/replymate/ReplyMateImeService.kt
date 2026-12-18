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
            setPadding(10, 10, 10, 10)
            background = rounded(Color.rgb(12, 18, 35), 18f)
        }
        root = panel

        panel.addView(TextView(this).apply {
            text = "ReplyMate AI"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(4, 2, 4, 6)
        })

        messageLabel = TextView(this).apply {
            text = "Waiting for a WhatsApp message notification…"
            textSize = 11f
            setTextColor(Color.rgb(183, 195, 220))
            setPadding(7, 7, 7, 7)
            background = rounded(Color.rgb(27, 38, 64), 12f)
        }
        panel.addView(messageLabel)

        val moodRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Friendly", "Funny", "Caring", "Professional", "Confident").forEach { mood ->
            moodRow.addView(smallButton(mood) {
                selectedMood = mood
                lastSignature = ""
                generateForLatestNotification()
            }, LinearLayout.LayoutParams(0, 38, 1f).apply { setMargins(2, 7, 2, 5) })
        }
        panel.addView(moodRow)

        suggestions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 2, 0, 4)
        }
        panel.addView(suggestions)

        listOf("qwertyuiop", "asdfghjkl", "zxcvbnm").forEach { row ->
            val line = LinearLayout(this).apply { gravity = Gravity.CENTER }
            row.forEach { ch ->
                line.addView(key(ch.toString()) {
                    currentInputConnection?.commitText(ch.toString(), 1)
                }, LinearLayout.LayoutParams(0, 42, 1f).apply { setMargins(2, 2, 2, 2) })
            }
            panel.addView(line)
        }

        val bottom = LinearLayout(this).apply { gravity = Gravity.CENTER }
        bottom.addView(key("?123") {}, LinearLayout.LayoutParams(0, 42, 1f).apply { setMargins(2, 2, 2, 2) })
        bottom.addView(key("Space") { currentInputConnection?.commitText(" ", 1) }, LinearLayout.LayoutParams(0, 42, 3f).apply { setMargins(2, 2, 2, 2) })
        bottom.addView(key("⌫") { currentInputConnection?.deleteSurroundingText(1, 0) }, LinearLayout.LayoutParams(0, 42, 1f).apply { setMargins(2, 2, 2, 2) })
        bottom.addView(key("↵") { currentInputConnection?.commitText("\n", 1) }, LinearLayout.LayoutParams(0, 42, 1f).apply { setMargins(2, 2, 2, 2) })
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
        setPadding(7, 6, 7, 6)
    }

    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius
    }

    private fun key(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = 13f
        isAllCaps = false
        setTextColor(Color.WHITE)
        background = rounded(Color.rgb(43, 55, 82), 9f)
        setPadding(0, 0, 0, 0)
        setOnClickListener { action() }
    }

    private fun smallButton(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = 9f
        isAllCaps = false
        setTextColor(Color.WHITE)
        background = rounded(Color.rgb(63, 82, 158), 10f)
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
        setPadding(12, 3, 12, 3)
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 3, 0, 3) }
    }
}
