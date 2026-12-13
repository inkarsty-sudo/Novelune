package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.illustration.WriterAtDesk
import com.novelune.ui.illustration.WavyDivider
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

/**
 * Onboarding — two steps:
 * 1) Welcome (beta + language chips, writer illustration, wavy divider, CTA)
 * 2) Pen name (pill field, Skip, circular next)
 */
@Composable
fun OnboardingScreen(
    repository: NoveluneRepository,
    onFinish: () -> Unit
) {
    var step by remember { mutableStateOf(0) }
    val coroutineScope = remember { kotlinx.coroutines.CoroutineScope(Dispatchers.IO + kotlinx.coroutines.SupervisorJob()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NoveluneColors.Background)
            .padding(horizontal = 28.dp)
    ) {
        AnimatedVisibility(
            modifier = Modifier.fillMaxSize(),
            visible = step == 0,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            WelcomeStep(
                repository = repository,
                onContinue = { step = 1 }
            )
        }
        AnimatedVisibility(
            modifier = Modifier.fillMaxSize(),
            visible = step == 1,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            PenNameStep(
                repository = repository,
                coroutineScope = coroutineScope,
                onSkip = {
                    coroutineScope.launch { repository.prefs.setOnboardingDone(true) }
                    onFinish()
                },
                onDone = {
                    coroutineScope.launch { repository.prefs.setOnboardingDone(true) }
                    onFinish()
                }
            )
        }
    }
}

@Composable
private fun WelcomeStep(
    repository: NoveluneRepository,
    onContinue: () -> Unit
) {
    val currentLang = remember { mutableStateOf("en") }
    val onLanguage: (String) -> Unit = { lang ->
        currentLang.value = lang
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch { repository.prefs.setLanguage(lang) }
    }
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
    Row(
        modifier = Modifier.padding(top = 56.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PillChip("Beta", onClick = null, selected = true)
        Spacer(Modifier.width(8.dp))
        PillChip("EN", onClick = { onLanguage("en") }, selected = currentLang.value == "en")
        Spacer(Modifier.width(6.dp))
        PillChip("FR", onClick = { onLanguage("fr") }, selected = currentLang.value == "fr")
    }

    Text(
        text = "Welcome to\nNovelune",
        style = NoveluneTypography.displayLarge.copy(lineHeight = 48.sp, letterSpacing = 0.sp),
        color = NoveluneColors.OnBackground,
        modifier = Modifier.padding(top = 12.dp)
    )

    Text(
        text = "New moon, new story.\nPlan, write and keep your world consistent.",
        style = NoveluneTypography.bodyLarge,
        color = NoveluneColors.TextSecondary,
        modifier = Modifier.padding(top = 12.dp)
    )

    Spacer(Modifier.weight(1f))

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        WriterAtDesk(modifier = Modifier.fillMaxWidth().height(250.dp))
        Spacer(Modifier.height(4.dp))
        WavyDivider(
            modifier = Modifier.fillMaxWidth().height(24.dp),
            color = NoveluneColors.IllTeal3,
            periods = 3.5f,
            amplitude = 0.55f
        )
    }

    Spacer(Modifier.height(20.dp))

    PillButton(
        text = "Let's write!",
        onClick = onContinue,
        modifier = Modifier.fillMaxWidth(),
        height = 56.dp,
        leadingIcon = { Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = NoveluneColors.OnPrimary) }
    )
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun PenNameStep(
    repository: NoveluneRepository,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    onSkip: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(64.dp))

        Text(
            text = "Hey, how should\nwe call you?",
            style = NoveluneTypography.displayMedium,
            color = NoveluneColors.OnBackground,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        Spacer(Modifier.height(28.dp))

        var name by remember { mutableStateOf("") }
        var saved by remember { mutableStateOf(false) }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it; saved = false },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Luna", style = NoveluneTypography.bodyLarge, color = NoveluneColors.TextDim) },
            leadingIcon = {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = NoveluneColors.Primary
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(100.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NoveluneColors.Primary,
                unfocusedBorderColor = NoveluneColors.Outline,
                focusedContainerColor = NoveluneColors.Surface,
                unfocusedContainerColor = NoveluneColors.Surface,
                cursorColor = NoveluneColors.Primary,
                focusedTextColor = NoveluneColors.OnBackground,
                unfocusedTextColor = NoveluneColors.OnBackground
            ),
            textStyle = TextStyle(fontFamily = NoveluneTypography.labelLarge.fontFamily, fontSize = 17.sp)
        )

        Spacer(Modifier.height(28.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Skip",
                style = NoveluneTypography.labelLarge,
                color = NoveluneColors.TextSecondary,
                modifier = Modifier
                    .clickable(onClickLabel = "Skip") {
                        coroutineScope.launch { repository.prefs.setPenName("") }
                        onSkip()
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            )
            Spacer(Modifier.weight(1f))

            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(NoveluneColors.Primary, androidx.compose.foundation.shape.CircleShape)
                    .clickable(onClickLabel = "Continue") {
                        if (!saved && name.isNotBlank()) {
                            saved = true
                            coroutineScope.launch { repository.prefs.setPenName(name) }
                        }
                        onDone()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.KeyboardArrowRight,
                    contentDescription = "Continue",
                    tint = NoveluneColors.OnPrimary
                )
            }
        }

        Spacer(Modifier.weight(1f))
    }
}