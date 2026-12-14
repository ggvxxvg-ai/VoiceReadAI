package com.voiceread.ai

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.SharedPreferences
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.Toast

class ScreenReaderService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: SharedPreferences
    private lateinit var aiEngine: SherpaTtsEngine

    private var floatingView: View? = null
    private var isFemale = true
    private var lastPackageName: String? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "btn_size" || key == "btn_opacity") {
            applyFloatingStyle()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = getSharedPreferences("VoiceReadPrefs", Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(prefListener)

        aiEngine = SherpaTtsEngine(this)
        aiEngine.loadModel(isFemale) {
            showToast("AI वॉइस इंजन तैयार है ✅")
        }

        setupFloatingWidget()
    }

    private fun applyFloatingStyle() {
        val scale = prefs.getFloat("btn_size", 1.0f)
        val alpha = prefs.getFloat("btn_opacity", 0.9f)
        floatingView?.apply {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        }
    }

    private fun setupFloatingWidget() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        floatingView = LayoutInflater.from(this).inflate(R.layout.floating_widget, null)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 20
            y = 300
        }

        windowManager.addView(floatingView, params)
        applyFloatingStyle()

        val btnPlay = floatingView!!.findViewById<Button>(R.id.btnPlay)
        val btnStop = floatingView!!.findViewById<Button>(R.id.btnStop)
        val btnVoice = floatingView!!.findViewById<Button>(R.id.btnVoice)

        btnPlay.setOnClickListener { readCurrentScreen() }
        btnStop.setOnClickListener { aiEngine.stop() }

        btnVoice.setOnClickListener {
            isFemale = !isFemale
            btnVoice.text = if (isFemale) "👩" else "👨"
            val label = if (isFemale) "फीमेल AI लोड हो रही है..." else "मेल AI लोड हो रही है..."
            showToast(label)

            aiEngine.loadModel(isFemale) {
                showToast(if (isFemale) "फीमेल AI तैयार ✅" else "मेल AI तैयार ✅")
            }
        }

        floatingView!!.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var touchX = 0f
            private var touchY = 0f

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = initialX + (event.rawX - touchX).toInt()
                        params.y = initialY + (event.rawY - touchY).toInt()
                        windowManager.updateViewLayout(floatingView, params)
                        return true
                    }
                }
                return false
            }
        })
    }

    private fun readCurrentScreen() {
        val rootNode = rootInActiveWindow ?: return
        val extractedText = StringBuilder()
        collectTextFromNode(rootNode, extractedText)

        val cleanedText = cleanText(extractedText.toString())
        if (cleanedText.isEmpty()) {
            showToast("स्क्रीन पर कोई टेक्स्ट नहीं मिला")
            return
        }

        val sentences = cleanedText.split(Regex("[।.?!\\n]+"))
            .map { it.trim() }
            .filter { it.length > 2 }

        val speed = prefs.getFloat("speed", 1.0f)
        aiEngine.speakChunks(sentences, speed)
    }

    private fun collectTextFromNode(node: AccessibilityNodeInfo?, sb: StringBuilder) {
        if (node == null) return
        if (node.text != null && node.text.isNotBlank()) {
            sb.append(node.text).append("। ")
        }
        for (i in 0 until node.childCount) {
            collectTextFromNode(node.getChild(i), sb)
        }
    }

    private fun cleanText(raw: String): String {
        return raw
            .replace(Regex("https?://\\S+"), "")
            .replace(Regex("[*_#~`<>|\\[\\]{}]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun showToast(msg: String) {
        mainHandler.post {
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val currentPkg = event.packageName?.toString()
            if (prefs.getBoolean("auto_pause", false) &&
                currentPkg != null &&
                lastPackageName != null &&
                currentPkg != lastPackageName &&
                currentPkg != packageName
            ) {
                aiEngine.stop()
            }
            if (currentPkg != null) lastPackageName = currentPkg
        }
    }

    override fun onInterrupt() {
        aiEngine.stop()
    }

    override fun onDestroy() {
        super.onDestroy()
        prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        aiEngine.shutdown()
        if (floatingView != null) {
            windowManager.removeView(floatingView)
        }
    }
}
