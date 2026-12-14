package com.voiceread.ai

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("VoiceReadPrefs", Context.MODE_PRIVATE)

        val scroll = ScrollView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            isFillViewport = true
            setBackgroundColor(Color.parseColor("#12121A"))
        }

        val root = LinearLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 64)
        }
        scroll.addView(root)

        val title = TextView(this).apply {
            text = "VoiceRead AI (Offline)"
            setTextColor(Color.WHITE)
            textSize = 24f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 0, 32)
        }
        root.addView(title)

        val btnOverlay = Button(this).apply {
            text = "1. फ्लोटिंग बटन की परमिशन दें"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                } else {
                    Toast.makeText(this@MainActivity, "फ्लोटिंग परमिशन ऑन है ✅", Toast.LENGTH_SHORT).show()
                }
            }
        }
        root.addView(btnOverlay)

        val btnAccess = Button(this).apply {
            text = "2. स्क्रीन रीडर सर्विस ऑन करें"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                Toast.makeText(this@MainActivity, "'VoiceRead AI' को ऑन करें", Toast.LENGTH_LONG).show()
            }
        }
        root.addView(btnAccess)

        // स्पीड कंट्रोल
        val savedSpeed = prefs.getFloat("speed", 1.0f)
        val tvSpeed = TextView(this).apply {
            text = "\nबोलने की स्पीड: ${String.format("%.1f", savedSpeed)}x"
            setTextColor(Color.WHITE)
        }
        root.addView(tvSpeed)

        val sbSpeed = SeekBar(this).apply {
            max = 15
            progress = ((savedSpeed - 0.5f) * 10).toInt()
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) {
                        val v = 0.5f + (p * 0.1f)
                        tvSpeed.text = "\nबोलने की स्पीड: ${String.format("%.1f", v)}x"
                        prefs.edit().putFloat("speed", v).apply()
                    }
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        root.addView(sbSpeed)

        // बटन साइज़
        val savedSize = prefs.getFloat("btn_size", 1.0f)
        val tvSize = TextView(this).apply {
            text = "\nफ्लोटिंग बटन साइज़: ${(savedSize * 100).toInt()}%"
            setTextColor(Color.WHITE)
        }
        root.addView(tvSize)

        val sbSize = SeekBar(this).apply {
            max = 7
            progress = ((savedSize - 0.7f) * 10).toInt()
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) {
                        val v = 0.7f + (p * 0.1f)
                        tvSize.text = "\nफ्लोटिंग बटन साइज़: ${(v * 100).toInt()}%"
                        prefs.edit().putFloat("btn_size", v).apply()
                    }
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        root.addView(sbSize)

        // पारदर्शिता (Opacity)
        val savedOp = prefs.getFloat("btn_opacity", 0.9f)
        val tvOpacity = TextView(this).apply {
            text = "\nबटन की पारदर्शिता: ${(savedOp * 100).toInt()}%"
            setTextColor(Color.WHITE)
        }
        root.addView(tvOpacity)

        val sbOpacity = SeekBar(this).apply {
            max = 7
            progress = ((savedOp - 0.3f) * 10).toInt()
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) {
                        val v = 0.3f + (p * 0.1f)
                        tvOpacity.text = "\nबटन की पारदर्शिता: ${(v * 100).toInt()}%"
                        prefs.edit().putFloat("btn_opacity", v).apply()
                    }
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        root.addView(sbOpacity)

        // ऑटो-पॉज़
        val swPause = Switch(this).apply {
            text = "\nदूसरी ऐप पर जाने पर आवाज़ अपने आप रुक जाए"
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("auto_pause", false)
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean("auto_pause", isChecked).apply()
            }
        }
        root.addView(swPause)

        setContentView(scroll)
    }
}
