package io.freemytv

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class SettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this).apply {
            text = "Free My TV Settings"
            textSize = 20f
            setPadding(64, 64, 64, 64)
        }
        setContentView(tv)
    }
}
