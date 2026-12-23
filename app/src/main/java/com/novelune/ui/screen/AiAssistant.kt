package com.novelune.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.novelune.data.ai.AiClient
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val aiActions = linkedMapOf(
    "Summarize" to "Summarize the following passage concisely.",
    "Improve prose" to "Improve the prose while preserving its meaning and voice. Return only the revised passage.",
    "Expand" to "Expand this passage with vivid, appropriate detail. Return only the revised passage.",
    "Shorten" to "Shorten this passage while preserving its meaning. Return only the revised passage.",
    "Continue scene" to "Continue this scene in a style consistent with the passage. Return only the continuation.",
    "Brainstorm" to "Brainstorm five creative ideas based on this context.",
    "Dialogue" to "Suggest dialogue suitable for the characters and situation in this context.",
    "Change tone" to "Rewrite this passage in the tone specified in the additional instructions. Return only the revised passage.",
    "Change tense or POV" to "Rewrite this passage in the tense and point of view specified in the additional instructions. Return only the revised passage.",
    "Feedback" to "Give constructive feedback on pacing, clarity, dialogue, and prose, with concrete suggestions.",
    "Outline" to "Create a scene or chapter outline from this context.",
    "Custom" to "Follow the additional instructions."
)

/** Session-only credentials and explicit requests; manuscript text never leaves without a tap. */
@Composable
fun AiAssistantPanel(chapter: String, selectedText: String) {
    var endpoint by remember { mutableStateOf("https://api.openai.com/v1/chat/completions") }
    var model by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var action by remember { mutableStateOf("Summarize") }
    var menu by remember { mutableStateOf(false) }
    var contextMode by remember { mutableStateOf("None") }
    var extra by remember { mutableStateOf("") }
    var response by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val context = when (contextMode) { "Selection" -> selectedText; "Chapter" -> chapter; else -> "" }

    Text("Optional online feature. Your key, instruction and chosen text are sent to the endpoint below when you tap Send. Provider charges and data policies apply. The key is kept only while this panel is open.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
    Spacer(Modifier.height(12.dp))
    SectionLabel("Provider")
    OutlinedTextField(endpoint, { endpoint = it }, label = { Text("HTTPS chat completions URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    OutlinedTextField(model, { model = it }, label = { Text("Model") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    OutlinedTextField(key, { key = it }, label = { Text("Your API key") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation())
    Spacer(Modifier.height(12.dp))
    SectionLabel("Action")
    Box {
        OutlinedButton(onClick = { menu = true }) { Text(action) }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            aiActions.keys.forEach { name -> DropdownMenuItem(text = { Text(name) }, onClick = { action = name; menu = false }) }
        }
    }
    OutlinedTextField(extra, { extra = it.take(4000) }, label = { Text("Additional instructions") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
    Spacer(Modifier.height(12.dp))
    SectionLabel("Text to send")
    listOf("None", "Selection", "Chapter").forEach { mode ->
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            RadioButton(selected = contextMode == mode, onClick = { contextMode = mode })
            Text(mode, color = NoveluneColors.OnBackground)
        }
    }
    Text("${context.length} characters selected for sending (maximum 40,000). Select text in the editor before opening this panel.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
    Spacer(Modifier.height(10.dp))
    Button(enabled = !busy && key.isNotBlank() && model.isNotBlank() && (contextMode != "Selection" || selectedText.isNotBlank()) && context.length <= 40_000, onClick = {
        val requestInstruction = aiActions.getValue(action) + if (extra.isBlank()) "" else "\n\nAdditional instructions: $extra"
        val requestContext = context
        val requestEndpoint = endpoint
        val requestKey = key
        val requestModel = model
        busy = true
        error = ""
        response = ""
        scope.launch {
            try {
                response = AiClient.complete(requestEndpoint, requestKey, requestModel, requestInstruction, requestContext)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                error = e.message ?: "Check your request settings."
            } catch (e: IllegalStateException) {
                error = e.message ?: "The request failed."
            } catch (_: Exception) {
                error = "Could not complete the request. Check your connection, endpoint and model."
            } finally { busy = false }
        }
    }) { Text(if (busy) "Waiting for provider…" else "Send to provider") }
    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, style = NoveluneTypography.bodySmall)
    if (response.isNotBlank()) {
        Spacer(Modifier.height(12.dp))
        SectionLabel("Result — review before using")
        Text(response, color = NoveluneColors.OnBackground, style = NoveluneTypography.bodyMedium)
        OutlinedButton(onClick = { clipboard.setText(AnnotatedString(response)) }) { Text("Copy result") }
    }
}
