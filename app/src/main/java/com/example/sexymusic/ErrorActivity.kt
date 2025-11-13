package com.example.sexymusic

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class ErrorActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_error)

        val stacktrace = intent.getStringExtra("stacktrace")
        findViewById<TextView>(R.id.error_text).text = stacktrace
    }
}