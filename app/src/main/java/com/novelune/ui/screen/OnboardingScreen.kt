package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import com.novelune.R
import com.novelune.data.repository.NoveluneRepository
import com.novelune.ui.components.PillChip
import com.novelune.ui.illustration.WavyDivider
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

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
        if (step == 0) {
            WelcomeStep(
                repository = repository,
                onContinue = { step = 1 }
            )
        } else {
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
            modifier = Modifier.padding(top = 64.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PillChip("Beta", onClick = null, selected = true)
            PillChip("EN", onClick = { onLanguage("en") }, selected = currentLang.value == "en")
            PillChip("FR", onClick = { onLanguage("fr") }, selected = currentLang.value == "fr")
        }

        Text(
            text = "Welcome to",
            style = NoveluneTypography.displayLarge.copy(lineHeight = 48.sp),
            color = NoveluneColors.OnBackground
        )
        Text(
            text = "Novelune",
            style = NoveluneTypography.displayLarge.copy(lineHeight = 54.sp, color = NoveluneColors.Primary),
            color = NoveluneColors.Primary
        )

        Text(
            text = "New moon, new story. Plan, write and keep your world consistent.",
            style = NoveluneTypography.bodyLarge,
            color = NoveluneColors.TextSecondary,
            modifier = Modifier.padding(top = 10.dp)
        )

        Spacer(Modifier.weight(1f))

        Image(
            painter = painterResource(R.drawable.ic_onboard_writer),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
        )

        WavyDivider(
            modifier = Modifier.fillMaxWidth().height(24.dp),
            color = NoveluneColors.Primary,
            periods = 4.5f,
            amplitude = 0.5f
        )

        Text(
            text = "Let's turn your ideas into stories.",
            style = NoveluneTypography.bodyLarge.copy(color = NoveluneColors.OnBackground),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 22.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 36.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Let's Write!",
                style = NoveluneTypography.titleMedium.copy(color = NoveluneColors.Primary),
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(NoveluneColors.Primary)
                    .clickable(onClickLabel = "Continue") { onContinue() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = "Continue", tint = NoveluneColors.OnPrimary)
            }
        }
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
        modifier = Modifier.fillMaxSize()
    ) {
        Spacer(Modifier.height(64.dp))

        Text(
            text = "Hey,",
            style = NoveluneTypography.displayMedium.copy(lineHeight = 36.sp),
            color = NoveluneColors.OnBackground
        )
        Text(
            text = "how should\nwe call you?",
            style = NoveluneTypography.displayMedium.copy(lineHeight = 38.sp),
            color = NoveluneColors.Primary
        )

        Spacer(Modifier.height(24.dp))

        var name by remember { mutableStateOf("") }
        var saved by remember { mutableStateOf(false) }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it; saved = false },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Put your pen name", style = NoveluneTypography.bodyLarge, color = NoveluneColors.TextDim) },
            leadingIcon = {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = NoveluneColors.Primary)
                }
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
            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = NoveluneTypography.labelLarge.fontFamily, fontSize = 17.sp)
        )

        Spacer(Modifier.height(22.dp))

        Image(
            painter = painterResource(R.drawable.ic_onboard_notes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
        )

        Text(
            text = "You can always change this later.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )

        Spacer(Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Skip",
                style = NoveluneTypography.labelLarge,
                color = NoveluneColors.Primary,
                modifier = Modifier
                    .clickable(onClickLabel = "Skip") {
                        coroutineScope.launch { repository.prefs.setPenName("") }
                        onSkip()
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            )
            Spacer(Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(NoveluneColors.Primary)
                    .clickable(onClickLabel = "Continue") {
                        if (!saved && name.isNotBlank()) {
                            saved = true
                            coroutineScope.launch { repository.prefs.setPenName(name.trim()) }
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
    }
}
