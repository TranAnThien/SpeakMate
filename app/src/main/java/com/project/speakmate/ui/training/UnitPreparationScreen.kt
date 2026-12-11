package com.project.speakmate.ui.training

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.domain.model.PronunciationPlaybackState
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.header.BackAppBar
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.components.text.CaptionText
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.components.text.HeadingText
import com.project.speakmate.ui.components.text.TitleText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography
import com.project.speakmate.ui.training.components.PreparationGrammarCard
import com.project.speakmate.ui.training.components.PreparationOverviewContent
import com.project.speakmate.ui.training.components.PreparationPatternCard
import com.project.speakmate.ui.training.components.PreparationTabs
import com.project.speakmate.ui.training.components.PreparationVocabularyCard
import com.project.speakmate.ui.training.state.PreparationSection
import com.project.speakmate.ui.training.state.UnitPreparationUiState

@Composable
fun UnitPreparationScreen(
    state: UnitPreparationUiState,
    onBack: () -> Unit,
    onSelectSection: (PreparationSection) -> Unit,
    onStartRoleplay: () -> Unit,
    onPlayText: (String) -> Unit,
    modifier: Modifier = Modifier,
    noticeContent: @Composable () -> Unit = {}
) {
    val idlePlayback = remember { PronunciationPlaybackState() }
    val sectionScrolls = PreparationSection.entries.map { rememberScrollState() }
    val activeScroll = sectionScrolls[state.section.ordinal]

    Column(modifier.fillMaxSize().background(DesignColor.Background)) {
        BackAppBar(stringResource(R.string.preparation_title), onBack)
        PreparationTabs(state.section, onSelectSection)

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    val scrollRange = activeScroll.maxValue
                    if (scrollRange > 0 && scrollRange != Int.MAX_VALUE) {
                        val trackHeight = (size.height - 24.dp.toPx()).coerceAtLeast(0f)
                        val contentHeight = (size.height + scrollRange - 36.dp.toPx()).coerceAtLeast(size.height)
                        if (contentHeight > 0f) {
                            val thumbHeight = (trackHeight * size.height / contentHeight).coerceAtMost(trackHeight)
                            val thumbTop =
                                12.dp.toPx() + (trackHeight - thumbHeight) * activeScroll.value.toFloat() / scrollRange
                            drawRoundRect(
                                color = DesignColor.ScrollIndicator,
                                topLeft = Offset(size.width - 7.dp.toPx(), thumbTop),
                                size = Size(3.dp.toPx(), thumbHeight),
                                cornerRadius = CornerRadius(2.dp.toPx())
                            )
                        }
                    }
                }
                .verticalScroll(activeScroll)
                .padding(horizontal = 24.dp)
                .padding(top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            val overviewEyebrow =
                if (state.targetLevel != null && state.goalNumber != null && state.unitNumber != null) {
                    stringResource(
                        R.string.preparation_overview_eyebrow,
                        state.targetLevel.name,
                        state.goalNumber,
                        state.unitNumber
                    )
                } else stringResource(R.string.preparation_unit_context)
            if (state.section != PreparationSection.OVERVIEW) {
                val tabHeadlineRes =
                    when (state.section) {
                        PreparationSection.VOCABULARY -> R.string.preparation_tab_vocabulary_headline
                        PreparationSection.GRAMMAR -> R.string.preparation_tab_grammar_headline
                        PreparationSection.SENTENCE_PATTERNS -> R.string.preparation_tab_patterns_headline
                        PreparationSection.OVERVIEW -> R.string.preparation_title
                    }
                val tabEyebrow =
                    state.unitNumber?.let { unitNumber ->
                        stringResource(R.string.preparation_tab_eyebrow, unitNumber)
                    } ?: overviewEyebrow
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CaptionText(
                        text = tabEyebrow,
                        style = DesignTypography.Label
                    )
                    HeadingText(
                        text = stringResource(tabHeadlineRes),
                        style = DesignTypography.PageTitle,
                        color = DesignColor.Text
                    )
                }
            }

            when (state.section) {
                PreparationSection.OVERVIEW ->
                    PreparationOverviewContent(
                        overview = state.overview,
                        eyebrow = overviewEyebrow,
                        unitTitle = state.title,
                        onSelectSection = onSelectSection
                    )
                PreparationSection.VOCABULARY -> {
                    if (state.vocabulary.isEmpty()) {
                        PreparationEmptySectionContent(
                            title = stringResource(R.string.preparation_empty_vocabulary_title),
                            description = stringResource(R.string.preparation_empty_vocabulary)
                        )
                    } else {
                        PreparationGuideCard(
                            title = stringResource(R.string.preparation_tab_vocabulary_guide_title),
                            description = stringResource(R.string.preparation_tab_vocabulary_guide_body)
                        )
                        state.vocabulary.forEach { word ->
                            key(word.id) {
                                val onPlay = remember(word.word, onPlayText) { { onPlayText(word.word) } }
                                val onExample =
                                    remember(word.example.sentence, onPlayText) {
                                        { onPlayText(word.example.sentence) }
                                    }
                                PreparationVocabularyCard(
                                    word = word,
                                    onPlayWord = onPlay,
                                    onPlayExample = onExample,
                                    playback =
                                        if (state.playback.text == word.word ||
                                            state.playback.text == word.example.sentence) {
                                            state.playback
                                        } else idlePlayback
                                )
                            }
                        }
                    }
                }
                PreparationSection.GRAMMAR -> {
                    if (state.grammar.isEmpty()) {
                        PreparationEmptySectionContent(
                            title = stringResource(R.string.preparation_empty_grammar_title),
                            description = stringResource(R.string.preparation_empty_grammar)
                        )
                    } else {
                        PreparationGuideCard(
                            title = stringResource(R.string.preparation_tab_grammar_guide_title),
                            description = stringResource(R.string.preparation_tab_grammar_guide_body)
                        )
                        state.grammar.forEachIndexed { index, grammar ->
                            key(grammar.id) {
                                PreparationGrammarCard(
                                    grammar = grammar,
                                    onPlayExample = onPlayText,
                                    playback =
                                        if (grammar.examples.any { it.sentence == state.playback.text }) {
                                            state.playback
                                        } else idlePlayback,
                                    index = index
                                )
                            }
                        }
                    }
                }
                PreparationSection.SENTENCE_PATTERNS -> {
                    if (state.sentencePatterns.isEmpty()) {
                        PreparationEmptySectionContent(
                            title = stringResource(R.string.preparation_empty_patterns_title),
                            description = stringResource(R.string.preparation_empty_patterns)
                        )
                    } else {
                        PreparationGuideCard(
                            title = stringResource(R.string.preparation_tab_patterns_guide_title),
                            description = stringResource(R.string.preparation_tab_patterns_guide_body)
                        )
                        state.sentencePatterns.forEachIndexed { index, pattern ->
                            key(pattern.id) {
                                val onPlay =
                                    remember(pattern.pattern, onPlayText) { { onPlayText(pattern.pattern) } }
                                PreparationPatternCard(
                                    pattern = pattern,
                                    onPlayPattern = onPlay,
                                    onPlayExample = onPlayText,
                                    playback =
                                        if (state.playback.text == pattern.pattern ||
                                            pattern.examples.any { it.sentence == state.playback.text }) {
                                            state.playback
                                        } else idlePlayback,
                                    index = index
                                )
                            }
                        }
                    }
                }
            }
        }
        noticeContent()
        HorizontalDivider(thickness = 1.dp, color = DesignColor.Border)
        Box(Modifier
            .fillMaxWidth()
            .background(DesignColor.Surface)
            .padding(horizontal = 24.dp, vertical = 16.dp)) {
            PrimaryButton(
                text =
                    stringResource(
                        if (state.isStarting) R.string.preparation_start_checking
                        else R.string.preparation_start_roleplay
                    ),
                onClick = onStartRoleplay,
                enabled = state.canStartRoleplay && !state.isStarting && !state.isLocked
            )
        }
    }
}

@Composable
private fun PreparationGuideCard(
    title: String,
    description: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = DesignColor.SurfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = DesignTypography.Body.copy(fontWeight = FontWeight.SemiBold),
                color = DesignColor.Text
            )
            DetailText(text = description, color = DesignColor.Muted)
        }
    }
}

@Composable
private fun PreparationEmptySectionContent(
    title: String,
    description: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AnimatedMascot(
            animation = MascotAnimation.EMPTY_STATE,
            modifier = Modifier.size(160.dp)
        )
        Spacer(Modifier.height(4.dp))
        TitleText(text = title, textAlign = TextAlign.Center)
        DetailText(text = description, textAlign = TextAlign.Center)
    }
}
