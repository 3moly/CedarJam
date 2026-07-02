package com.moly3.cedarjam.pages.page_training.ui.internal.games

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.func.navigationBarsPaddingCJ
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.pages.page_training.TrainingComponent
import com.moly3.cedarjam.pages.page_training.func.Exercise
import com.moly3.cedarjam.pages.page_training.func.builtInExercises
import com.moly3.cedarjam.pages.page_training.func.groupMidiNotes
import com.moly3.cedarjam.pages.page_training.func.pianoRangeFor
import com.moly3.cedarjam.pages.page_training.ui.internal.StaffView
import com.moly3.cedarjam.pages.page_training.ui.internal.clefFor
import com.moly3.cedarjam.pages.page_training.ui.internal.OnScreenPiano
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.coming_soon
import com.moly3.cedarjam.ui.exercise_source
import com.moly3.cedarjam.ui.generated_exercises
import com.moly3.cedarjam.ui.no_midi_files
import com.moly3.cedarjam.ui.replay
import com.moly3.cedarjam.ui.workspace_midi
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

private val MIDI_EXTS = setOf("mid", "midi")

@Composable
fun PlayAlongGame(component: TrainingComponent) {
    val theme = LocalAppTheme.current
    val exercises = remember { builtInExercises() }

    val midiFiles by produceState(initialValue = emptyList<FileTreeNode.File>(), component) {
        component.workspaceSession.allFiles.collect { ui ->
            value = ui.getOrNull()
                ?.filterIsInstance<FileTreeNode.File>()
                ?.filter { it.name.extension?.lowercase() in MIDI_EXTS }
                ?: emptyList()
        }
    }

    var sourceName by remember { mutableStateOf<String?>(null) }
    var groups by remember { mutableStateOf<List<Set<Int>>?>(null) }
    var index by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    fun pickExercise(ex: Exercise) {
        sourceName = ex.name; groups = ex.groups; index = 0; wrong = false
    }

    fun pickFile(node: FileTreeNode.File) {
        sourceName = node.name.name; groups = null; index = 0; wrong = false
        scope.launch {
            val parsed = withContext(io) {
                groupMidiNotes(component.utilsService.readMidi(component.filesRepository.getNodeBytes(node)))
            }
            groups = parsed
        }
    }

    // Advance through the piece: held notes must match the current group exactly.
    LaunchedEffect(sourceName, index, groups) {
        val target = groups?.getOrNull(index) ?: return@LaunchedEffect
        wrong = false
        val held = mutableSetOf<Int>()
        component.inputEvents.collect { e ->
            if (e.isOn) {
                held.add(e.note)
                when {
                    held == target -> index++
                    held.any { it !in target } -> { wrong = true; held.clear() }
                }
            } else {
                held.remove(e.note)
            }
        }
    }

    if (sourceName == null) {
        SourcePicker(exercises, midiFiles, ::pickExercise, ::pickFile)
        return
    }

    val currentGroups = groups
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Chip(text = "←", selected = false, onClick = { sourceName = null; groups = null })
            CJText(text = sourceName ?: "", fontSize = 14.sp, color = theme.colors.primaryFont)
            Spacer(Modifier.weight(1f))
            if (currentGroups != null) {
                CJText(
                    text = "${index.coerceAtMost(currentGroups.size)} / ${currentGroups.size}",
                    fontSize = 13.sp,
                    color = theme.colors.secondaryFont,
                )
            }
            Chip(text = "💡", selected = hint, onClick = { hint = !hint })
        }

        when {
            currentGroups == null -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                CJText(text = stringResource(Res.string.coming_soon), color = theme.colors.secondaryFont)
            }

            index >= currentGroups.size -> Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Chip(text = "✓  ${stringResource(Res.string.replay)}", selected = true, onClick = { index = 0 })
            }

            else -> {
                val current = currentGroups[index]
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (wrong) Color(0xFFC62828).copy(alpha = 0.10f) else Color.Transparent),
                ) {
                    StaffView(
                        notes = current.sorted(),
                        clef = clefFor(current.sorted()),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                val (pianoLow, pianoOctaves) = remember(currentGroups) {
                    val all = currentGroups.flatten()
                    if (all.isEmpty()) 48 to 2 else pianoRangeFor(all.min(), all.max())
                }
                OnScreenPiano(
                    modifier = Modifier.fillMaxWidth().height(150.dp).navigationBarsPaddingCJ(),
                    lowNote = pianoLow,
                    octaves = pianoOctaves,
                    highlightNotes = if (hint) current else emptySet(),
                    onNote = component::onPianoNote,
                )
            }
        }
    }
}

@Composable
private fun SourcePicker(
    exercises: List<Exercise>,
    midiFiles: List<FileTreeNode.File>,
    onExercise: (Exercise) -> Unit,
    onFile: (FileTreeNode.File) -> Unit,
) {
    val theme = LocalAppTheme.current
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).navigationBarsPaddingCJ(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CJText(
            text = stringResource(Res.string.exercise_source),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = theme.colors.primaryFont,
        )

        CJText(text = stringResource(Res.string.generated_exercises), fontSize = 12.sp, color = theme.colors.secondaryFont)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            exercises.forEach { ex -> Chip(text = ex.name, selected = false, onClick = { onExercise(ex) }) }
        }

        CJText(text = stringResource(Res.string.workspace_midi), fontSize = 12.sp, color = theme.colors.secondaryFont)
        if (midiFiles.isEmpty()) {
            CJText(text = stringResource(Res.string.no_midi_files), fontSize = 12.sp, color = theme.colors.secondaryFont)
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                midiFiles.forEach { f -> Chip(text = f.name.name, selected = false, onClick = { onFile(f) }) }
            }
        }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    val background = if (selected) theme.primaryColor else theme.colors.backgroundPrimary
    val textColor = if (selected) Color.White else theme.colors.primaryFont
    CJText(
        text = text,
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        color = textColor,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}
