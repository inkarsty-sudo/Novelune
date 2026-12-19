package com.novelune.ui.screen

import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import java.util.Locale

private const val UTTERANCE_ID = "novelune-proofread"

/**
 * Sidebar panel: read the current chapter aloud with the system text-to-speech
 * engine — a hands-free proofreading pass. Play/stop and speech rate.
 */
@Composable
fun ProofreadPanel(text: String) {
    val context = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ready by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var speaking by remember { mutableStateOf(false) }
    var rate by remember { mutableStateOf(1.0f) }

    DisposableEffect(Unit) {
        var engine: TextToSpeech? = null
        val mainHandler = Handler(Looper.getMainLooper())
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.setLanguage(Locale.getDefault())
                ready = true
            } else {
                failed = true
            }
        }
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) {
                mainHandler.post { speaking = false }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post { speaking = false }
            }
        })
        tts = engine
        onDispose {
            engine?.stop()
            engine?.shutdown()
            tts = null
            ready = false
            speaking = false
        }
    }

    Column {
        Text(
            if (failed)
                "No speech engine available. Install a text-to-speech voice in system settings."
            else
                "Listen to this chapter — fresh ears catch what your eyes skip.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary
        )

        Spacer(Modifier.height(14.dp))

        PillButton(
            text = if (speaking) "Stop" else "Read aloud",
            onClick = {
                val engine = tts ?: return@PillButton
                if (speaking) {
                    engine.stop()
                    speaking = false
                } else {
                    if (text.isBlank()) return@PillButton
                    engine.setSpeechRate(rate)
                    engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
                    speaking = true
                }
            },
            enabled = ready && !failed && text.isNotBlank(),
            height = 48.dp,
            modifier = Modifier.fillMaxWidth()
        )

        if (speaking) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Reading… leave the panel open to keep listening.",
                style = NoveluneTypography.bodySmall,
                color = NoveluneColors.TextDim
            )
        }

        Spacer(Modifier.height(16.dp))

        Text("Speed", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "0.75×" to 0.75f,
                "1×" to 1.0f,
                "1.25×" to 1.25f,
                "1.5×" to 1.5f
            ).forEach { (label, value) ->
                PillChip(
                    label = label,
                    onClick = {
                        rate = value
                        if (speaking) tts?.setSpeechRate(value)
                    },
                    selected = rate == value,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
