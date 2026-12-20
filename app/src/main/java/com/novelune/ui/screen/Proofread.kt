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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.PillVariant
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import java.util.Locale

private const val UTTERANCE_ID = "novelune-proofread"

/**
 * Sidebar panel: read the current chapter aloud with the system text-to-speech
 * engine. The engine lives in this panel, so closing the panel stops speech.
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
                "No speech engine is available on this device. Install or enable a text-to-speech engine in system settings."
            else if (!ready)
                "Starting the device's speech engine…"
            else
                "Listen to this chapter — fresh ears catch what your eyes skip.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary
        )

        Spacer(Modifier.height(16.dp))

        PillButton(
            text = if (speaking) "Stop reading" else "Read aloud",
            onClick = {
                val engine = tts ?: return@PillButton
                if (speaking) {
                    engine.stop()
                    speaking = false
                } else {
                    if (text.isBlank()) return@PillButton
                    engine.setSpeechRate(rate)
                    engine.speak(text, TextToSpeech.QUEUE_FLUSH, android.os.Bundle(), UTTERANCE_ID)
                    speaking = true
                }
            },
            enabled = ready && !failed && text.isNotBlank(),
            variant = if (speaking) PillVariant.Secondary else PillVariant.Primary,
            height = 50.dp,
            modifier = Modifier.fillMaxWidth()
        )

        if (text.isBlank() && !failed) {
            Text(
                "This chapter is blank — write a few lines first.",
                style = NoveluneTypography.bodySmall,
                color = NoveluneColors.TextDim,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (speaking) {
            Text(
                "Reading now. Keep this panel open while you listen; closing it stops speech.",
                style = NoveluneTypography.bodySmall,
                color = NoveluneColors.TextDim,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(Modifier.height(20.dp))

        SectionLabel("Reading speed")
        Spacer(Modifier.height(10.dp))
        listOf(
            listOf("0.75×" to 0.75f, "1×" to 1.0f),
            listOf("1.25×" to 1.25f, "1.5×" to 1.5f)
        ).forEach { rowRates ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowRates.forEach { (label, value) ->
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
}
