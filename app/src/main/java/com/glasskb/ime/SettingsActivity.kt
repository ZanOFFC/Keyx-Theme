package com.glasskb.ime

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.SeekBar
import android.widget.Switch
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
        val btnReset = findViewById<Button>(R.id.btnResetAppearance)
        val btnSystemDefault = findViewById<Button>(R.id.btnSwitchToSystemDefault)

        switchGlass.isChecked = ThemePrefs.isGlassEnabled(this)
        seekOpacity.progress = ThemePrefs.getOpacity(this)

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

        btnReset.setOnClickListener {
            ThemePrefs.resetToDefaultAppearance(this)
            switchGlass.isChecked = false
            seekOpacity.progress = 100
            Toast.makeText(this, "Tampilan keyboard direset ke bawaan", Toast.LENGTH_SHORT).show()
        }

        btnSystemDefault.setOnClickListener {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }
    }
}
