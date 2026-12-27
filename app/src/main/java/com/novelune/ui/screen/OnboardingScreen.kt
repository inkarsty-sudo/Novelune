package com.novelune.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import com.novelune.R
import com.novelune.data.repository.NoveluneRepository
import com.novelune.ui.components.AuroraBackdrop
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.StaggeredReveal
import com.novelune.ui.illustration.WavyDivider
import com.novelune.ui.illustration.HomeHeroScene
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

/**
 * Onboarding — two steps:
 * 1) Welcome (beta chip, hero illustration, wavy divider, CTA)
 * 2) Pen name (pill field, Skip, circular next)
 *
 * Both steps scroll on small screens so no button can go off-screen.
 */
@Composable
fun OnboardingScreen(
    repository: NoveluneRepository,
    onFinish: () -> Unit
) {
    var step by remember { mutableStateOf(0) }
    val coroutineScope = remember { CoroutineScope(Dispatchers.IO + kotlinx.coroutines.SupervisorJob()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NoveluneColors.Background)
    ) {
        AuroraBackdrop(
            modifier = Modifier
                .fillMaxWidth()
                .height(620.dp)
                .align(Alignment.TopCenter),
            strength = 0.20f
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp)
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (slideInHorizontally(MotionTokens.enter()) { full -> full / 3 } +
                        fadeIn(MotionTokens.enter()))
                        .togetherWith(
                            slideOutHorizontally(MotionTokens.exit()) { full -> -full / 4 } +
                                fadeOut(MotionTokens.exit())
                        )
                },
                label = "onboarding-step"
            ) { current ->
                if (current == 0) {
                    WelcomeStep(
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
    }
}

@Composable
private fun WelcomeStep(
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        StaggeredReveal(index = 0) {
        Row(
            modifier = Modifier.padding(bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PillChip("Beta", onClick = null, selected = true)
        }
        }

        StaggeredReveal(index = 1) {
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
        }

        StaggeredReveal(index = 2) {
        Text(
            text = "New moon, new story. Plan, write and keep your world consistent.",
            style = NoveluneTypography.bodyLarge,
            color = NoveluneColors.TextSecondary,
            modifier = Modifier.padding(top = 10.dp)
        )
        }

        Spacer(Modifier.height(16.dp))

        StaggeredReveal(index = 3) {
        HomeHeroScene(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        )
        }

        StaggeredReveal(index = 4) {
        WavyDivider(
            modifier = Modifier.fillMaxWidth().height(22.dp),
            color = NoveluneColors.Primary,
            periods = 4.5f,
            amplitude = 0.5f
        )
        }

        StaggeredReveal(index = 5) {
        Text(
            text = "Let's turn your ideas into stories.",
            style = NoveluneTypography.bodyLarge.copy(color = NoveluneColors.OnBackground),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )
        }

        StaggeredReveal(index = 6) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 28.dp),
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
}

@Composable
private fun PenNameStep(
    repository: NoveluneRepository,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    onSkip: () -> Unit,
    onDone: () -> Unit
) {
    var name by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 32.dp)
    ) {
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

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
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
            textStyle = TextStyle(fontFamily = NoveluneTypography.labelLarge.fontFamily, fontSize = 17.sp)
        )

        Image(
            painter = painterResource(R.drawable.ic_onboard_notes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .padding(top = 12.dp)
        )

        Text(
            text = "You can always change this later.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 28.dp),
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
                        coroutineScope.launch { repository.prefs.setPenName(name.trim()) }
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
