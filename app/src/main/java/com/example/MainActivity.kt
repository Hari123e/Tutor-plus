package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.TutorPulseApp
import com.example.ui.theme.TutorPulseTheme

class MainActivity : ComponentActivity() {
    private var incomingInviteCode by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        incomingInviteCode = extractInviteCode(intent)
        setContent {
            TutorPulseTheme {
                TutorPulseApp(incomingInviteCode = incomingInviteCode)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractInviteCode(intent)?.let { code ->
            incomingInviteCode = code
        }
    }

    private fun extractInviteCode(intent: Intent?): String? {
        val data = intent?.data ?: return null
        val codeParam = data.getQueryParameter("code")?.trim()?.uppercase()
        if (!codeParam.isNullOrBlank()) return codeParam
        val lastSeg = data.lastPathSegment?.trim()?.uppercase()
        if (!lastSeg.isNullOrBlank() && lastSeg != "JOIN") return lastSeg
        return null
    }
}
