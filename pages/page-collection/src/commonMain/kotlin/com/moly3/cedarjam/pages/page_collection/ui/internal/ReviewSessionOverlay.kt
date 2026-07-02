package com.moly3.cedarjam.pages.page_collection.ui.internal

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.service.ClozeParser
import com.moly3.cedarjam.core.domain.service.ClozeText
import com.moly3.cedarjam.core.domain.service.ReviewRating
import com.moly3.cedarjam.core.domain.service.ReviewScheduler
import com.moly3.cedarjam.core.domain.service.toCardState
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.func.navigationBarsPaddingCJ
import com.moly3.cedarjam.core.ui.func.pageControlsPadding
import com.moly3.cedarjam.core.ui.func.statusBarsPaddingCJ
import com.moly3.cedarjam.core.ui.service.TtsState
import com.moly3.cedarjam.core.ui.uikit.CJAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJButton
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.CJTextField
import com.moly3.cedarjam.core.ui.uikit.NeumorphicShape
import com.moly3.cedarjam.core.ui.uikit.RubyText
import com.moly3.cedarjam.core.ui.volumedBorderStroke
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.again
import com.moly3.cedarjam.ui.answer_is
import com.moly3.cedarjam.ui.check
import com.moly3.cedarjam.ui.correct
import com.moly3.cedarjam.ui.direction_forward
import com.moly3.cedarjam.ui.direction_mixed
import com.moly3.cedarjam.ui.direction_reverse
import com.moly3.cedarjam.ui.done
import com.moly3.cedarjam.ui.easy
import com.moly3.cedarjam.ui.good
import com.moly3.cedarjam.ui.hard
import com.moly3.cedarjam.ui.leech
import com.moly3.cedarjam.ui.mode_choice
import com.moly3.cedarjam.ui.mode_cloze
import com.moly3.cedarjam.ui.mode_flashcard
import com.moly3.cedarjam.ui.mode_needs_cloze
import com.moly3.cedarjam.ui.mode_needs_translation
import com.moly3.cedarjam.ui.mode_typing
import com.moly3.cedarjam.ui.nothing_due
import com.moly3.cedarjam.ui.review
import com.moly3.cedarjam.ui.reviewed_cards
import com.moly3.cedarjam.ui.tap_to_reveal
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private enum class ReviewMode { Flashcard, Choice, Typing, Cloze }

/** Which side of the card is shown as the prompt (L1 — reverse cards, session-local). */
private enum class ReviewDirection { Forward, Reverse, Mixed }

/** A card with >= this many lapses is flagged as a "leech" worth reformulating (L5). */
private const val LEECH_LAPSES = 4L

/** Below this width the layout switches to a single-column / wrapped-button phone layout. */
private val COMPACT_WIDTH = 480.dp

// Anki-style grade semantics — universal, intentionally theme-independent.
private val AgainColor = Color(0xFFC62828)
private val HardColor = Color(0xFFE08A00)
private val GoodColor = Color(0xFF2E7D32)
private val EasyColor = Color(0xFF1565C0)
private val CorrectColor = Color(0xFF2E7D32)
private val WrongColor = Color(0xFFC62828)

@Composable
private fun ReviewMode.label(): String = when (this) {
    ReviewMode.Flashcard -> stringResource(Res.string.mode_flashcard)
    ReviewMode.Choice -> stringResource(Res.string.mode_choice)
    ReviewMode.Typing -> stringResource(Res.string.mode_typing)
    ReviewMode.Cloze -> stringResource(Res.string.mode_cloze)
}

@Composable
private fun ReviewDirection.label(): String = when (this) {
    ReviewDirection.Forward -> stringResource(Res.string.direction_forward)
    ReviewDirection.Reverse -> stringResource(Res.string.direction_reverse)
    ReviewDirection.Mixed -> stringResource(Res.string.direction_mixed)
}

/** The resolved prompt/answer pair for a card under the current [ReviewDirection]. */
private data class CardFace(
    val prompt: String,
    val answer: String?,
    /** true = the answer is the `translation` field; false = it is the `name` field. */
    val answerIsTranslation: Boolean,
)

private fun CollectionRowDTO.faceFor(direction: ReviewDirection, index: Int): CardFace {
    val translation = translation?.takeIf { it.isNotBlank() }
    val forward = when (direction) {
        ReviewDirection.Forward -> true
        ReviewDirection.Reverse -> false
        ReviewDirection.Mixed -> index % 2 == 0
    }
    // Reverse needs a translation to act as the prompt; otherwise fall back to forward.
    return if (forward || translation == null) {
        CardFace(prompt = name, answer = translation, answerIsTranslation = true)
    } else {
        CardFace(prompt = translation, answer = name, answerIsTranslation = false)
    }
}

/** Compact human label for the next interval a grade would schedule (e.g. "3d", "2mo"). */
private fun formatInterval(days: Double): String = when {
    days < 1.0 -> "<1d"
    days < 30.0 -> "${days.roundToInt()}d"
    days < 365.0 -> "${(days / 30.0).roundToInt()}mo"
    else -> "${(days / 365.0).roundToInt()}y"
}

/**
 * Flashcard / quiz review overlay (E2.3 + E2.4, redesigned). Walks once through
 * [dueRows] in the chosen [ReviewMode] and [ReviewDirection]; every mode ends in the
 * same Again/Hard/Good/Easy grade, persisted via [onGrade]. The layout is responsive
 * (phone vs desktop) and session-local index/mode/direction state lives here.
 */
@Composable
internal fun ReviewSessionOverlay(
    dueRows: List<CollectionRowDTO>,
    onGrade: (CollectionRowDTO, ReviewRating) -> Unit,
    onClose: () -> Unit,
    language: String = "en",
) {
    val theme = LocalAppTheme.current
    var index by remember(dueRows) { mutableStateOf(0) }
    var mode by remember(dueRows) { mutableStateOf(ReviewMode.Flashcard) }
    var direction by remember(dueRows) { mutableStateOf(ReviewDirection.Forward) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            // Dim (not cover) the blurred table behind; swallow clicks so they don't fall through.
            .background(Color.Black.copy(alpha = 0.32f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {},
        contentAlignment = Alignment.Center,
    ) {
        val compact = maxWidth < COMPACT_WIDTH
        val active = dueRows.isNotEmpty() && index < dueRows.size

        // Which quiz modes the current card actually supports: Choice/Typing need an answer
        // (a translation in the current direction), Cloze needs a {{c1::…}} example. Pills for
        // unsupported modes are dimmed and the card explains what to add.
        val activeCard = dueRows.getOrNull(index)
        val availableModes: Set<ReviewMode> = remember(activeCard?.id, direction) {
            val face = activeCard?.faceFor(direction, index)
            val cloze = activeCard?.let { ClozeParser.parse(it.exampleSentence.orEmpty()) }
            buildSet {
                add(ReviewMode.Flashcard)
                if (face?.answer != null) {
                    add(ReviewMode.Choice)
                    add(ReviewMode.Typing)
                }
                if (cloze?.hasCloze == true) add(ReviewMode.Cloze)
            }
        }

        // Animate the floating panel in (fade + gentle scale) the first time it shows.
        val panelState = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(
            visibleState = panelState,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f, animationSpec = tween(240)),
            exit = fadeOut(tween(120)),
        ) {
            NeumorphicShape(
                modifier = Modifier
                    // Keep the floating card clear of the system bars (status bar at the
                    // top, navigation bar at the bottom) and of the bottom tab controls
                    // (← / → / panel toggle) that float above the page on compact. All
                    // three insets are no-ops on desktop, so only mobile is affected.
                    .statusBarsPaddingCJ()
                    .navigationBarsPaddingCJ()
                    .padding(bottom = pageControlsPadding())
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight * 0.94f)
                    .padding(horizontal = if (compact) 12.dp else 24.dp),
                isPressed = false,
                buttonShape = RoundedCornerShape(24.dp),
                content = { _ ->
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
//                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = if (compact) 16.dp else 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // Header: progress count + close.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CJText(
                                text = if (dueRows.isEmpty()) stringResource(Res.string.review)
                                else "${(index + 1).coerceAtMost(dueRows.size)} / ${dueRows.size}",
                                color = theme.colors.secondaryFont,
                                fontSize = 14.sp,
                            )
                            CJText(
                                text = "✕",
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onClose() }
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                color = theme.colors.secondaryFont,
                                fontSize = 18.sp,
                            )
                        }

                        if (active) {
                            ProgressBar(progress = index.toFloat() / dueRows.size, theme = theme)
                            ControlsBar(
                                mode = mode, onMode = { mode = it },
                                direction = direction, onDirection = { direction = it },
                                availableModes = availableModes,
                                theme = theme,
                            )
                        }

                        // Slide each card in/out as the index advances (back = slide right).
                        AnimatedContent(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            targetState = index,
                            transitionSpec = {
                                val forward = targetState >= initialState
                                val dir = if (forward) 1 else -1
                                (slideInHorizontally(tween(260)) { w -> dir * w / 3 } + fadeIn(
                                    tween(
                                        220
                                    )
                                ))
                                    .togetherWith(
                                        slideOutHorizontally(tween(260)) { w -> -dir * w / 3 } + fadeOut(
                                            tween(160)
                                        )
                                    )
                            },
                            label = "card",
                        ) { i ->
                            when {
                                dueRows.isEmpty() ->
                                    Finished(
                                        label = stringResource(Res.string.nothing_due),
                                        onClose = onClose
                                    )

                                i >= dueRows.size ->
                                    Finished(
                                        label = stringResource(
                                            Res.string.reviewed_cards,
                                            dueRows.size
                                        ), onClose = onClose
                                    )

                                else -> {
                                    val card = dueRows[i]
                                    val face =
                                        remember(card.id, direction) { card.faceFor(direction, i) }
                                    CardSection(
                                        card = card,
                                        face = face,
                                        mode = mode,
                                        dueRows = dueRows,
                                        compact = compact,
                                        theme = theme,
                                        language = language,
                                        onGrade = { rating ->
                                            onGrade(card, rating)
                                            index += 1
                                        },
                                    )
                                }
                            }
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun ProgressBar(progress: Float, theme: CJAppTheme) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(theme.colors.backgroundSecondary),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(theme.primaryColor),
        )
    }
}

/** Mode + direction pill selectors, each horizontally scrollable so they never clip on phones. */
@Composable
private fun ControlsBar(
    mode: ReviewMode,
    onMode: (ReviewMode) -> Unit,
    direction: ReviewDirection,
    onDirection: (ReviewDirection) -> Unit,
    availableModes: Set<ReviewMode>,
    theme: CJAppTheme,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PillRow {
            ReviewMode.entries.forEach { m ->
                SelectablePill(
                    text = m.label(),
                    selected = m == mode,
                    available = m in availableModes,
                    theme = theme,
                ) { onMode(m) }
            }
        }
        PillRow {
            ReviewDirection.entries.forEach { d ->
                SelectablePill(
                    text = d.label(),
                    selected = d == direction,
                    theme = theme
                ) { onDirection(d) }
            }
        }
    }
}

@Composable
private fun PillRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
private fun SelectablePill(
    text: String,
    selected: Boolean,
    theme: CJAppTheme,
    available: Boolean = true,
    onClick: () -> Unit
) {
    // Unavailable modes stay tappable (so the card can explain why) but read as dimmed.
    val alpha = if (available) 1f else 0.4f
    CJButton(
        text = text,
        backColor = (if (selected) theme.primaryColor else theme.colors.backgroundSecondary).copy(alpha = alpha),
        fontColor = (if (selected) Color.White else theme.colors.secondaryFont).copy(alpha = alpha),
        onClick = onClick,
    )
}

/**
 * The card surface plus mode-specific interaction. The prompt (and, once revealed, the
 * back) live inside the elevated card; quiz controls and the grade row sit below it.
 */
@Composable
private fun CardSection(
    card: CollectionRowDTO,
    face: CardFace,
    mode: ReviewMode,
    dueRows: List<CollectionRowDTO>,
    compact: Boolean,
    theme: CJAppTheme,
    language: String,
    onGrade: (ReviewRating) -> Unit,
) {
    // Cloze deletion (L2) is driven by the example sentence; fall back to flashcard if it has none.
    val cloze = remember(card.id) { ClozeParser.parse(card.exampleSentence.orEmpty()) }
    val effectiveMode = when (mode) {
        ReviewMode.Cloze -> if (cloze.hasCloze) ReviewMode.Cloze else ReviewMode.Flashcard
        ReviewMode.Choice, ReviewMode.Typing -> if (face.answer != null) mode else ReviewMode.Flashcard
        ReviewMode.Flashcard -> ReviewMode.Flashcard
    }
    val isLeech = (card.lapses ?: 0L) >= LEECH_LAPSES

    // Per-card interaction state — re-keyed on the card id + chosen face so it resets cleanly.
    var revealed by remember(card.id, face.prompt, mode) { mutableStateOf(false) }
    var picked by remember(card.id, face.prompt, mode) { mutableStateOf<String?>(null) }
    var typed by remember(card.id, face.prompt, mode) { mutableStateOf("") }
    var submitted by remember(card.id, face.prompt, mode) { mutableStateOf(false) }

    val choices = remember(card.id, face.prompt) {
        if (effectiveMode == ReviewMode.Choice && face.answer != null)
            buildChoices(card, face, dueRows) else emptyList()
    }

    // Everything below is one vertical subtree so it animates as a unit inside AnimatedContent.
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Card surface — takes the leftover height so the prompt can shrink to fit (no scroll).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = if (compact) 140.dp else 180.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(theme.colors.backgroundSecondary)
                .border(volumedBorderStroke, RoundedCornerShape(20.dp))
                .clickable(
                    enabled = (effectiveMode == ReviewMode.Flashcard || effectiveMode == ReviewMode.Cloze) && !revealed,
                ) { revealed = true }
                .padding(horizontal = 20.dp, vertical = if (compact) 24.dp else 32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (isLeech) LeechBadge(theme)
                val isCloze = effectiveMode == ReviewMode.Cloze
                // The prompt takes the remaining height and auto-shrinks (CJText autoSize) to
                // fit it, so long words/sentences never force the card to overflow.
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    CJText(
                        text = if (isCloze) cloze.question else face.prompt,
                        fontSize = if (isCloze) {
                            if (compact) 18.sp else 22.sp
                        } else {
                            if (compact) 26.sp else 32.sp
                        },
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                // Reveal the back with a fade + vertical expand.
                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(220)) + expandVertically(tween(240)),
                    exit = fadeOut(tween(120)) + shrinkVertically(tween(160)),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CardDivider(theme)
                        if (isCloze) ClozeBack(cloze, card, theme) else BackFace(
                            card,
                            face,
                            theme,
                            language
                        )
                    }
                }
                AnimatedVisibility(
                    visible = !revealed && (effectiveMode == ReviewMode.Flashcard || isCloze),
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    CJText(
                        text = stringResource(Res.string.tap_to_reveal),
                        color = theme.colors.secondaryFont,
                        fontSize = 13.sp,
                    )
                }
            }
        }

        // The selected mode isn't usable for this card (it silently fell back to Flashcard);
        // tell the user what to add instead of leaving the pill looking like it did nothing.
        if (mode != effectiveMode) {
            val hint = when (mode) {
                ReviewMode.Cloze -> stringResource(Res.string.mode_needs_cloze)
                ReviewMode.Choice, ReviewMode.Typing -> stringResource(Res.string.mode_needs_translation)
                ReviewMode.Flashcard -> null
            }
            if (hint != null) {
                CJText(
                    text = hint,
                    color = theme.colors.secondaryFont,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Mode-specific controls under the card.
        when (effectiveMode) {
            ReviewMode.Flashcard, ReviewMode.Cloze -> Unit // tapping the card reveals it

            ReviewMode.Choice -> {
                val answer = face.answer!!
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    choices.forEach { option ->
                        val color = when {
                            picked == null -> theme.colors.backgroundSecondary
                            option == answer -> CorrectColor
                            option == picked -> WrongColor
                            else -> theme.colors.backgroundSecondary
                        }
                        CJButton(
                            modifier = Modifier.fillMaxWidth(),
                            text = option,
                            backColor = color,
                            fontColor = if (picked != null && (option == answer || option == picked))
                                Color.White else theme.colors.primaryFont,
                        ) {
                            if (picked == null) {
                                picked = option
                                revealed = true
                            }
                        }
                    }
                }
            }

            ReviewMode.Typing -> {
                val answer = face.answer!!
                NeumorphicShape(
                    modifier = Modifier.fillMaxWidth(),
                    isPressed = true,
                    buttonShape = RoundedCornerShape(12.dp),
                    content = { _ ->
                        CJTextField(
                            modifier = Modifier.fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            value = typed,
                            onValueChange = { if (!submitted) typed = it },
                        )
                    },
                )
                if (!submitted) {
                    CJButton(text = stringResource(Res.string.check)) {
                        submitted = true
                        revealed = true
                    }
                } else {
                    val correct = typed.trim().equals(answer.trim(), ignoreCase = true)
                    CJText(
                        text = if (correct) stringResource(Res.string.correct)
                        else stringResource(Res.string.answer_is, answer),
                        color = if (correct) CorrectColor else WrongColor,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = revealed,
            enter = fadeIn(tween(220)) + expandVertically(tween(220)),
            exit = fadeOut(tween(120)),
        ) {
            GradeButtons(card = card, compact = compact, theme = theme, onGrade = onGrade)
        }
    } // end vertical subtree Column
}

@Composable
private fun LeechBadge(theme: CJAppTheme) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(WrongColor.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        CJText(text = "⚠", color = WrongColor, fontSize = 12.sp)
        CJText(text = stringResource(Res.string.leech), color = WrongColor, fontSize = 12.sp)
    }
}

@Composable
private fun CardDivider(theme: CJAppTheme) {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.4f)
            .height(1.dp)
            .background(theme.colors.divide),
    )
}

/** The revealed side of a cloze card: the filled sentence, plus the word + translation as context. */
@Composable
private fun ClozeBack(cloze: ClozeText, card: CollectionRowDTO, theme: CJAppTheme) {
    CJText(
        text = cloze.answer,
        fontSize = 20.sp,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    card.name.takeIf { it.isNotBlank() }?.let {
        CJText(
            text = it,
            fontSize = 15.sp,
            color = theme.colors.secondaryFont,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    card.translation?.takeIf { it.isNotBlank() }?.let {
        CJText(
            text = it,
            fontSize = 14.sp,
            color = theme.colors.secondaryFont,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * The "back" of the card. The `pronunciation` field is the reading of the *word*
 * ([CollectionRowDTO.name]), so it renders as furigana/pinyin ruby above the word
 * (L7) — prominently in Reverse (the word is the answer), or as a reading aid under
 * the meaning in Forward (the prompt word still showed plain, keeping the test honest).
 */
@Composable
private fun BackFace(card: CollectionRowDTO, face: CardFace, theme: CJAppTheme, language: String) {
    val reading = card.pronunciation?.takeIf { it.isNotBlank() }

    // 🔊 speak the word in the collection's language (L3).
    CJText(
        text = "🔊",
        modifier = Modifier.clickable { TtsState.speak(card.name, language) }.padding(4.dp),
        fontSize = 18.sp,
    )

    if (face.answerIsTranslation) {
        // Forward: the meaning is the headline; show the word + its reading below.
        face.answer?.takeIf { it.isNotBlank() }?.let {
            CJText(
                text = it,
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (reading != null) {
            RubyText(
                base = card.name,
                reading = reading,
                baseFontSize = 18.sp,
                baseColor = theme.colors.secondaryFont,
                rubyColor = theme.colors.secondaryFont,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        // Reverse: the word itself is the answer — show it big with its reading on top.
        if (reading != null) {
            RubyText(
                base = card.name,
                reading = reading,
                baseFontSize = 22.sp,
                baseFontWeight = FontWeight.Medium,
                rubyColor = theme.colors.secondaryFont,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            face.answer?.takeIf { it.isNotBlank() }?.let {
                CJText(
                    text = it,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    card.exampleSentence?.takeIf { it.isNotBlank() }?.let {
        CJText(
            text = it,
            fontSize = 14.sp,
            color = theme.colors.secondaryFont,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    // Grammatical metadata (L4): e.g. "der · noun".
    val meta = listOfNotNull(
        card.gender?.takeIf { it.isNotBlank() },
        card.partOfSpeech?.takeIf { it.isNotBlank() },
    ).joinToString("  ·  ")
    if (meta.isNotEmpty()) {
        CJText(
            text = meta,
            fontSize = 13.sp,
            color = theme.colors.secondaryFont,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Four graded buttons with a next-interval preview each; 1 row on desktop, 2×2 on phones. */
@Composable
private fun GradeButtons(
    card: CollectionRowDTO,
    compact: Boolean,
    theme: CJAppTheme,
    onGrade: (ReviewRating) -> Unit,
) {
    val previews = remember(card.id) {
        ReviewRating.entries.associateWith {
            // intervalDays is independent of `now`, so any value works for the preview.
            ReviewScheduler.schedule(card.toCardState(), it, 0L).intervalDays
        }
    }

    @Composable
    fun RowScope.grade(rating: ReviewRating, label: String, color: Color) {
        GradeButton(
            modifier = Modifier.weight(1f),
            label = label,
            preview = formatInterval(previews[rating] ?: 0.0),
            color = color,
            theme = theme,
        ) { onGrade(rating) }
    }

    if (compact) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                grade(ReviewRating.Again, stringResource(Res.string.again), AgainColor)
                grade(ReviewRating.Hard, stringResource(Res.string.hard), HardColor)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                grade(ReviewRating.Good, stringResource(Res.string.good), GoodColor)
                grade(ReviewRating.Easy, stringResource(Res.string.easy), EasyColor)
            }
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            grade(ReviewRating.Again, stringResource(Res.string.again), AgainColor)
            grade(ReviewRating.Hard, stringResource(Res.string.hard), HardColor)
            grade(ReviewRating.Good, stringResource(Res.string.good), GoodColor)
            grade(ReviewRating.Easy, stringResource(Res.string.easy), EasyColor)
        }
    }
}

@Composable
private fun GradeButton(
    modifier: Modifier,
    label: String,
    preview: String,
    color: Color,
    theme: CJAppTheme,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        CJButton(
            modifier = Modifier.fillMaxWidth(),
            text = label,
            backColor = color,
            fontColor = Color.White,
            onClick = onClick,
        )
        CJText(text = preview, fontSize = 11.sp, color = theme.colors.secondaryFont)
    }
}

@Composable
private fun Finished(label: String, onClose: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        CJText(text = label, fontSize = 24.sp, textAlign = TextAlign.Center)
        CJButton(text = stringResource(Res.string.done)) { onClose() }
    }
}

/** Correct answer plus up to three distinct distractors of the same kind, shuffled. */
private fun buildChoices(
    card: CollectionRowDTO,
    face: CardFace,
    dueRows: List<CollectionRowDTO>,
): List<String> {
    val answer = face.answer ?: return emptyList()
    val distractors = dueRows.asSequence()
        .filter { it.id != card.id }
        .mapNotNull { other ->
            (if (face.answerIsTranslation) other.translation else other.name)?.takeIf { it.isNotBlank() }
        }
        .filter { !it.equals(answer, ignoreCase = true) }
        .distinct()
        .shuffled()
        .take(3)
        .toList()
    return (distractors + answer).shuffled()
}
