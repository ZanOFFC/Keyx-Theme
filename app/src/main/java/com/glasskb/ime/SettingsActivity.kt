package com.glasskb.ime

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val btnEnable = findViewById<Button>(R.id.btnEnableKeyboard)
        val btnSelect = findViewById<Button>(R.id.btnSelectKeyboard)
        val switchGlass = findViewById<Switch>(R.id.switchGlassMode)
        val seekOpacity = findViewById<SeekBar>(R.id.seekOpacity)
        val seekHeight = findViewById<SeekBar>(R.id.seekSettingsHeight)
        val seekWidth = findViewById<SeekBar>(R.id.seekSettingsWidth)
        val txtHeight = findViewById<TextView>(R.id.txtSettingsHeight)
        val txtWidth = findViewById<TextView>(R.id.txtSettingsWidth)
        val btnReset = findViewById<Button>(R.id.btnResetAppearance)
        val btnSystemDefault = findViewById<Button>(R.id.btnSwitchToSystemDefault)

        switchGlass.isChecked = ThemePrefs.isGlassEnabled(this)
        seekOpacity.progress = ThemePrefs.getOpacity(this)

        val currentH = ThemePrefs.getHeightPercent(this)
        val currentW = ThemePrefs.getWidthPercent(this)
        seekHeight.progress = (currentH - 70).coerceIn(0, 70)
        seekWidth.progress = (currentW - 75).coerceIn(0, 25)
        txtHeight.text = "Tinggi Keyboard: $currentH%"
        txtWidth.text = "Lebar Keyboard: $currentW%"

        btnEnable.setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        btnSelect.setOnClickListener {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        switchGlass.setOnCheckedChangeListener { _, isChecked ->
            ThemePrefs.setGlassEnabled(this, isChecked)
        }

        seekOpacity.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) ThemePrefs.setOpacity(this@SettingsActivity, progress)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        seekHeight.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val percent = 70 + progress
                txtHeight.text = "Tinggi Keyboard: $percent%"
                if (fromUser) ThemePrefs.setHeightPercent(this@SettingsActivity, percent)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        seekWidth.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val percent = 75 + progress
                txtWidth.text = "Lebar Keyboard: $percent%"
                if (fromUser) ThemePrefs.setWidthPercent(this@SettingsActivity, percent)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        btnReset.setOnClickListener {
            ThemePrefs.resetToDefaultAppearance(this)
            switchGlass.isChecked = false
            seekOpacity.progress = 100
            seekHeight.progress = 30
            seekWidth.progress = 25
            txtHeight.text = "Tinggi Keyboard: 100%"
            txtWidth.text = "Lebar Keyboard: 100%"
            Toast.makeText(this, "Tampilan & ukuran keyboard direset ke bawaan", Toast.LENGTH_SHORT).show()
        }

        btnSystemDefault.setOnClickListener {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }
    }
}
