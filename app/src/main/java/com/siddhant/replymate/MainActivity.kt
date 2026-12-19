package com.siddhant.replymate

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.net.Uri
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.*
import android.view.View
import android.view.Gravity
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var groq: EditText
    private lateinit var gemini: EditText
    private lateinit var provider: Spinner
    private lateinit var mood: Spinner
    private lateinit var test: EditText
    private lateinit var output: TextView
    private lateinit var notificationStatus: TextView
    private lateinit var keyboardStatus: TextView

    private val bg = Color.rgb(8, 12, 24)
    private val panel = Color.rgb(18, 24, 42)
    private val field = Color.rgb(28, 36, 58)
    private val accent = Color.rgb(99, 126, 255)
    private val accentSoft = Color.rgb(38, 48, 84)
    private val white = Color.rgb(246, 248, 252)
    private val muted = Color.rgb(153, 164, 190)
    private val green = Color.rgb(79, 211, 160)
    private val amber = Color.rgb(255, 188, 92)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val scroll = ScrollView(this).apply {
            setBackgroundColor(bg)
            isFillViewport = true
            clipToPadding = false
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(28))
        }
        scroll.addView(root)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), 0, dp(4), dp(20))
        }
        header.addView(TextView(this).apply {
            text = "ReplyMate"
            textSize = 29f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(white)
        })
        header.addView(TextView(this).apply {
            text = "AI replies for every conversation"
            textSize = 14f
            setTextColor(muted)
            setPadding(0, dp(3), 0, 0)
        })
        root.addView(header)

        val accessCard = card()
        accessCard.addView(sectionTitle("SETUP & ACCESS", "1"))
        notificationStatus = statusText()
        keyboardStatus = statusText()
        accessCard.addView(notificationStatus)
        accessCard.addView(keyboardStatus)
        accessCard.addView(secondaryButton("Open notification access") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        })
        accessCard.addView(secondaryButton("Open ReplyMate app settings") {
            val details = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$packageName")
            )
            startActivity(details)
        })
        accessCard.addView(secondaryButton("Enable ReplyMate keyboard") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })
        accessCard.addView(primaryButton("Choose ReplyMate keyboard") {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        })
        root.addView(accessCard)

        val aiCard = card()
        aiCard.addView(sectionTitle("AI CONFIGURATION", "2"))
        aiCard.addView(fieldLabel("AI provider"))
        provider = spinner(listOf("AUTO · Groq then Gemini", "Groq only", "Gemini only"))
        aiCard.addView(provider)
        aiCard.addView(fieldLabel("Groq API key"))
        groq = edit("Paste Groq API key", true)
        aiCard.addView(groq)
        aiCard.addView(fieldLabel("Gemini API key"))
        gemini = edit("Paste Gemini API key", true)
        aiCard.addView(gemini)
        aiCard.addView(fieldLabel("Default reply tone"))
        mood = spinner(listOf("Friendly", "Funny", "Caring", "Professional", "Confident", "Flirty", "Emotional"))
        aiCard.addView(mood)
        aiCard.addView(primaryButton("Save AI settings") {
            save()
            Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show()
        })
        root.addView(aiCard)

        val testCard = card()
        testCard.addView(sectionTitle("TRY REPLYMATE", "3"))
        testCard.addView(fieldLabel("Incoming message"))
        test = edit("Type a message to test AI replies", false)
        testCard.addView(test)
        testCard.addView(primaryButton("Generate 3 replies") {
            save()
            output.text = "Generating replies…"
            thread {
                try {
                    val r = AiReplyClient.generate(this@MainActivity, test.text.toString(), mood.selectedItem.toString())
                    runOnUiThread {
                        output.text = "Generated by ${r.provider}\n\n1. ${r.replies[0]}\n\n2. ${r.replies[1]}\n\n3. ${r.replies[2]}"
                    }
                } catch (e: Exception) {
                    runOnUiThread { output.text = e.message ?: "Could not generate replies." }
                }
            }
        })
        output = TextView(this).apply {
            text = "Your three test replies will appear here."
            textSize = 14f
            setLineSpacing(dp(2).toFloat(), 1f)
            setTextColor(white)
            setPadding(dp(12), dp(14), dp(12), dp(14))
            background = rounded(field, 14f)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(12)
            }
        }
        testCard.addView(output)
        root.addView(testCard)

        root.addView(TextView(this).apply {
            text = "Privacy: ReplyMate can only use message previews exposed through Android notifications. When you request AI replies, the preview is sent to your selected AI provider over HTTPS. It does not read the full WhatsApp chat history."
            textSize = 12f
            setTextColor(muted)
            setPadding(dp(4), dp(4), dp(4), dp(4))
            setLineSpacing(dp(3).toFloat(), 1f)
        })
        setContentView(scroll)
        load()
        refreshStatuses()
    }

    override fun onResume() {
        super.onResume()
        if (::notificationStatus.isInitialized) refreshStatuses()
    }

    private fun refreshStatuses() {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners").orEmpty()
        val component = ComponentName(this, ReplyMateNotificationListener::class.java).flattenToString()
        val notificationEnabled = enabled.contains(component)
        notificationStatus.text = if (notificationEnabled) {
            "Notification access  •  Ready"
        } else {
            "Notification access  •  Needed — allow restricted settings"
        }
        notificationStatus.setTextColor(if (notificationEnabled) green else amber)

        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val isEnabled = imm.enabledInputMethodList.any { it.packageName == packageName }
        keyboardStatus.text = if (isEnabled) "ReplyMate keyboard  •  Ready" else "ReplyMate keyboard  •  Needed"
        keyboardStatus.setTextColor(if (isEnabled) green else amber)
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = rounded(panel, 20f)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(14)
        }
    }

    private fun sectionTitle(s: String, number: String): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(12))
        }
        row.addView(TextView(this).apply {
            text = number
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(accent)
            background = rounded(accentSoft, 999f)
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply {
                rightMargin = dp(10)
            }
        })
        row.addView(TextView(this).apply {
            text = s
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
            setTextColor(Color.rgb(164, 178, 255))
        })
        return row
    }

    private fun statusText() = TextView(this).apply {
        textSize = 13f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setPadding(dp(12), dp(9), dp(12), dp(9))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(6)
        }
        background = rounded(field, 12f)
    }

    private fun fieldLabel(s: String) = TextView(this).apply {
        text = s
        textSize = 13f
        setTextColor(muted)
        setPadding(dp(2), dp(10), 0, dp(6))
    }

    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun primaryButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 13f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(Color.WHITE)
        background = rounded(accent, 14f)
        minHeight = dp(48)
        stateListAnimator = null
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, dp(48)).apply {
            topMargin = dp(10)
        }
    }

    private fun secondaryButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 13f
        setTextColor(white)
        background = rounded(field, 12f)
        minHeight = dp(44)
        stateListAnimator = null
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, dp(44)).apply {
            topMargin = dp(7)
        }
    }

    private fun edit(hintText: String, secret: Boolean) = EditText(this).apply {
        hint = hintText
        setSingleLine(true)
        textSize = 14f
        setTextColor(white)
        setHintTextColor(muted)
        setPadding(dp(12), dp(12), dp(12), dp(12))
        minHeight = dp(48)
        background = rounded(field, 12f)
        if (secret) inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
    }

    private fun spinner(items: List<String>) = Spinner(this).apply {
        adapter = object : ArrayAdapter<String>(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, items) {
            override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View =
                (super.getView(position, convertView, parent) as TextView).apply {
                    setTextColor(white)
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    textSize = 14f
                }
        }
        setPadding(dp(4), 0, dp(4), 0)
        minimumHeight = dp(48)
        background = rounded(field, 12f)
    }

    private fun save() {
        val p = when (provider.selectedItemPosition) { 1 -> "GROQ"; 2 -> "GEMINI"; else -> "AUTO" }
        ReplyMatePrefs.save(this, groq.text.toString(), gemini.text.toString(), p, mood.selectedItem.toString())
    }

    private fun load() {
        groq.setText(ReplyMatePrefs.groq(this).takeUnless { it.startsWith("PASTE_") } ?: "")
        gemini.setText(ReplyMatePrefs.gemini(this).takeUnless { it.startsWith("PASTE_") } ?: "")
        provider.setSelection(when (ReplyMatePrefs.provider(this)) { "GROQ" -> 1; "GEMINI" -> 2; else -> 0 })
        mood.setSelection((0 until mood.count).firstOrNull { mood.getItemAtPosition(it) == ReplyMatePrefs.mood(this) } ?: 0)
    }
}
