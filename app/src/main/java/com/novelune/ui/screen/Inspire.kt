package com.novelune.ui.screen

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.PillVariant
import com.novelune.ui.theme.FontFamilyLiterata
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import kotlin.random.Random

private val PROMPTS = listOf(
    "Open on a sound before you show what made it.",
    "Have the character lie — and be believed.",
    "Write the scene from the wrong person's point of view.",
    "Start mid-argument. Explain later.",
    "Give the hero exactly what they asked for — and make it wrong.",
    "A door that was locked yesterday is open today.",
    "Let the villain be right about one thing.",
    "Skip the meeting. Write the walk home after it.",
    "Someone keeps a promise they don't remember making.",
    "The map is wrong, and the guide knows it.",
    "Put the reunion on the wrong platform.",
    "Write the phone call the other person receives.",
    "A keepsake changes hands three times in one scene.",
    "Have the quietest person in the room interrupt.",
    "The weather turns exactly when the secret comes out.",
    "Say the hard thing through a list of small chores.",
    "Make the safe place feel unsafe for one paragraph.",
    "A countdown the reader can see but the cast cannot.",
    "Somebody rehearses a speech — and never delivers it.",
    "The job goes fine. The aftermath doesn't.",
    "Let the monster knock first.",
    "Write a forgiveness that isn't granted yet.",
    "Two characters compare notes and get it wrong together.",
    "The receipt proves something nobody wanted proven.",
    "Give the flashback a smell, not a face.",
    "A celebration with one empty chair.",
    "The ally arrives ten minutes early for once.",
    "Answer the question from three chapters ago — badly.",
    "Somebody hums the tune the whole plot hangs on.",
    "Write the flinch before the punch lands.",
    "The letter is read aloud, word by word, to the wrong person.",
    "End the scene on a decision nobody agrees to."
)

private val FIRST_NAMES = listOf(
    "Mara", "Elias", "Sable", "Iris", "Tomas", "Vera", "Noor", "Cassian",
    "Lyra", "Jonas", "Petra", "Emil", "Zora", "Rhys", "Anouk", "Dario",
    "Freya", "Leander", "Suki", "Bram", "Odette", "Kestrel", "Idris", "Wren"
)

private val SURNAMES = listOf(
    "Vale", "Thorne", "Kestrel", "Marsh", "Dunmore", "Fenn", "Ashby", "Quill",
    "Rooke", "Hale", "Corvin", "Blythe", "Harrow", "Voss", "Ellery", "Ferris",
    "Greaves", "Lark", "Mercer", "North", "Pell", "Sorrel", "Wick", "Yarrow"
)

private val TROPES = listOf(
    "The chosen one who was chosen wrong",
    "Enemies who are the only ones who write back",
    "A heist where the real score is an apology",
    "Found family, but the house is haunted",
    "The prophecy was a warning, misfiled",
    "Mentor dies mid-sentence — the lesson lands anyway",
    "Fake dating, real geopolitical consequences",
    "The sidekick knew the whole time",
    "Time loop, but everyone else remembers too",
    "A map that redraws itself out of spite",
    "The crown prince works the night shift",
    "Rivals share one umbrella and one secret",
    "The monster keeps the village's books",
    "One letter, seven recipients, zero honest people",
    "The sword has opinions and worse timing",
    "Bodyguard falls for the speech, not the speaker",
    "Small town, long memory, short tempers",
    "The clone wants the original's life — briefly",
    "A wedding nobody was invited to honestly",
    "The detective keeps solving the wrong case on purpose",
    "Magic has a union and filing requirements",
    "The prodigy comes home to teach the beginners",
    "Two narrators, one of them lying by omission",
    "The villain's résumé is genuinely impressive"
)

/** Inspire — writing prompts, character names and plot tropes, all bundled offline. */
@Composable
fun InspirePanel() {
    var mode by remember { mutableStateOf(0) }
    var seed by remember { mutableStateOf(Random.nextInt()) }

    val item = remember(mode, seed) {
        when (mode) {
            0 -> PROMPTS[Random.nextInt(PROMPTS.size)]
            1 -> "${FIRST_NAMES[Random.nextInt(FIRST_NAMES.size)]} ${SURNAMES[Random.nextInt(SURNAMES.size)]}"
            else -> TROPES[Random.nextInt(TROPES.size)]
        }
    }
    val label = when (mode) {
        0 -> "Writing prompt"
        1 -> "Character name"
        else -> "Trope & twist"
    }

    Column {
        Text(
            "A small spark for a stubborn page.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillChip(
                label = "Prompt",
                onClick = { mode = 0; seed = Random.nextInt() },
                selected = mode == 0,
                modifier = Modifier.weight(1f)
            )
            PillChip(
                label = "Name",
                onClick = { mode = 1; seed = Random.nextInt() },
                selected = mode == 1,
                modifier = Modifier.weight(1f)
            )
            PillChip(
                label = "Trope",
                onClick = { mode = 2; seed = Random.nextInt() },
                selected = mode == 2,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(16.dp))
        Crossfade(
            targetState = item,
            animationSpec = MotionTokens.enter(),
            label = "inspire"
        ) { current ->
            AppCard(
                modifier = Modifier.fillMaxWidth(),
                background = NoveluneColors.Surface
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = NoveluneColors.Primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = NoveluneTypography.labelLarge, color = NoveluneColors.Primary)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        current,
                        style = NoveluneTypography.headlineMedium.copy(
                            fontFamily = FontFamilyLiterata,
                            fontSize = 20.sp,
                            lineHeight = 30.sp
                        ),
                        color = NoveluneColors.OnSurface
                    )
                    Spacer(Modifier.height(20.dp))
                    PillButton(
                        text = "Shuffle",
                        onClick = { seed = Random.nextInt() },
                        variant = PillVariant.Outlined,
                        height = 46.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
