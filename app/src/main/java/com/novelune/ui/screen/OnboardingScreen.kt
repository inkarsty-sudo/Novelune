package com.novelune.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.PillVariant
import com.novelune.ui.illustration.ExpressiveKind
import com.novelune.ui.illustration.HomeHeroScene
import com.novelune.ui.illustration.inkShape
import com.novelune.ui.theme.ExpressiveMotion
import com.novelune.ui.illustration.NibIllustration
import com.novelune.ui.illustration.WavyDivider
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * App onboarding — two steps:
 *  1) Welcome — Writer's Window scene floating on the desk background
 *  2) Pen name — fountain-pen nib draws a flourish as you type
 */
@Composable
fun OnboardingScreen(
    repository: NoveluneRepository,
    onFinish: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun finishWithPenName(penName: String?) {
        if (saving) return
        saving = true
        errorText = null
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (penName != null) repository.prefs.setPenName(penName)
                    repository.prefs.setOnboardingDone(true)
                }
                onFinish()
            } catch (_: Exception) {
                saving = false
                errorText = "Couldn't save that right now. Please try again."
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NoveluneColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 20.dp)
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally(androidx.compose.animation.core.tween(380, easing = ExpressiveMotion.EmphasizedDecelerate)) { it * 2 / 5 } +
                        fadeIn(androidx.compose.animation.core.tween(300, easing = ExpressiveMotion.EmphasizedDecelerate))) togetherWith
                        (slideOutHorizontally(androidx.compose.animation.core.tween(260, easing = ExpressiveMotion.EmphasizedAccelerate)) { -it / 4 } + fadeOut(androidx.compose.animation.core.tween(200)))
                } else {
                    (slideInHorizontally(androidx.compose.animation.core.tween(380, easing = ExpressiveMotion.EmphasizedDecelerate)) { -it * 2 / 5 } +
                        fadeIn(androidx.compose.animation.core.tween(300, easing = ExpressiveMotion.EmphasizedDecelerate))) togetherWith
                        (slideOutHorizontally(androidx.compose.animation.core.tween(260, easing = ExpressiveMotion.EmphasizedAccelerate)) { it / 4 } + fadeOut(androidx.compose.animation.core.tween(200)))
                }
            },
            label = "onboarding-step"
        ) { s ->
            if (s == 0) {
                WelcomeStep(onContinue = { step = 1 })
            } else {
                PenNameStep(
                    repository = repository,
                    saving = saving,
                    errorText = errorText,
                    onSkip = { finishWithPenName(null) },
                    onDone = { typedName -> finishWithPenName(typedName.trim()) }
                )
            }
        }
    }
}

@Composable
private fun WelcomeStep(onContinue: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
    ) {
        Row(
            modifier = Modifier.padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PillChip("Beta", onClick = null, selected = true)
        }

        Text(
            text = "Welcome to",
            style = NoveluneTypography.displayLarge.copy(lineHeight = 46.sp),
            color = NoveluneColors.OnBackground
        )
        Text(
            text = "Novelune",
            style = NoveluneTypography.displayLarge.copy(lineHeight = 52.sp, color = NoveluneColors.Primary),
            color = NoveluneColors.Primary
        )

        Text(
            text = "New moon, new story. Plan, write and keep your world consistent.",
            style = NoveluneTypography.bodyLarge,
            color = NoveluneColors.TextSecondary,
            modifier = Modifier.padding(top = 10.dp)
        )

        Spacer(Modifier.height(12.dp))

        HomeHeroScene(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val ribbon = listOf(
                Triple(ExpressiveKind.Cookie7, Color(0xFFE57BA8)),
                Triple(ExpressiveKind.Clover4, Color(0xFFA372F5)),
                Triple(ExpressiveKind.Sunny, Color(0xFFE88A47)),
                Triple(ExpressiveKind.Arch, Color(0xFF5B9FE0)),
                Triple(ExpressiveKind.SoftBurst, Color(0xFF35B5A8)),
                Triple(ExpressiveKind.Heart, Color(0xFFE06379))
            )
            ribbon.forEach { (kind, tint) ->
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(inkShape(kind))
                        .background(tint)
                )
            }
        }

        WavyDivider(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
            color = NoveluneColors.Primary,
            periods = 4.5f,
            amplitude = 0.5f
        )

        Text(
            text = "Your books, covers and notes stay on this device.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
        )

        PillButton(
            text = "Let's Write!",
            onClick = onContinue,
            height = 56.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 22.dp, bottom = 24.dp)
        )
    }
}

@Composable
private fun PenNameStep(
    repository: NoveluneRepository,
    saving: Boolean,
    errorText: String?,
    onSkip: () -> Unit,
    onDone: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val saved = repository.prefs.penName.first()
        if (saved.isNotEmpty() && name.isEmpty()) name = saved
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
    ) {
        Text(
            text = "Hey,",
            style = NoveluneTypography.displayMedium.copy(lineHeight = 38.sp),
            color = NoveluneColors.OnBackground
        )
        Text(
            text = "how should\nwe call you?",
            style = NoveluneTypography.displayMedium.copy(lineHeight = 40.sp),
            color = NoveluneColors.Primary
        )

        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 60) name = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Put your pen name", style = NoveluneTypography.bodyLarge, color = NoveluneColors.TextDim) },
            leadingIcon = {
                Icon(Icons.Rounded.Edit, contentDescription = null, tint = NoveluneColors.Primary)
            },
            singleLine = true,
            shape = RoundedCornerShape(percent = 50),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NoveluneColors.Primary,
                unfocusedBorderColor = NoveluneColors.Outline,
                focusedContainerColor = NoveluneColors.Surface,
                unfocusedContainerColor = NoveluneColors.Surface,
                cursorColor = NoveluneColors.Primary,
                focusedTextColor = NoveluneColors.OnSurface,
                unfocusedTextColor = NoveluneColors.OnSurface
            ),
            textStyle = TextStyle(fontWeight = FontWeight.Normal, fontSize = 17.sp)
        )

        NibIllustration(
            progress = (name.trim().length / 12f).coerceIn(0.15f, 1f),
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .padding(top = 12.dp)
        )

        Text(
            text = "You can always change this later.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
        )

        if (errorText != null) {
            Text(
                text = errorText,
                style = NoveluneTypography.bodyMedium,
                color = NoveluneColors.DangerContent,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 22.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PillButton(
                text = "Skip",
                onClick = onSkip,
                variant = PillVariant.Ghost,
                height = 52.dp,
                enabled = !saving
            )
            Spacer(Modifier.weight(1f))
            PillButton(
                text = if (name.isBlank()) "Continue" else "Done",
                onClick = { onDone(name) },
                height = 52.dp,
                enabled = !saving
            )
        }
    }
}
