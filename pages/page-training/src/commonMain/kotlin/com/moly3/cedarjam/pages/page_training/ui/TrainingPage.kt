package com.moly3.cedarjam.pages.page_training.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.func.navigationBarsPaddingCJ
import com.moly3.cedarjam.core.ui.func.wstatusBarsPaddingCJ
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.pages.page_training.TrainingComponent
import com.moly3.cedarjam.pages.page_training.TrainingGame
import com.moly3.cedarjam.pages.page_training.TrainingState
import com.moly3.cedarjam.pages.page_training.ui.internal.games.EarTrainingGame
import com.moly3.cedarjam.pages.page_training.ui.internal.games.EchoGame
import com.moly3.cedarjam.pages.page_training.ui.internal.games.PlayAlongGame
import com.moly3.cedarjam.pages.page_training.ui.internal.games.SightReadingGame
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.ear_training
import com.moly3.cedarjam.ui.ear_training_desc
import com.moly3.cedarjam.ui.midi_device
import com.moly3.cedarjam.ui.no_midi_device
import com.moly3.cedarjam.ui.play_along
import com.moly3.cedarjam.ui.play_along_desc
import com.moly3.cedarjam.ui.play_what_you_hear
import com.moly3.cedarjam.ui.play_what_you_hear_desc
import com.moly3.cedarjam.ui.practice
import com.moly3.cedarjam.ui.refresh_devices
import com.moly3.cedarjam.ui.sight_reading
import com.moly3.cedarjam.ui.sight_reading_desc
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun TrainingPage(component: TrainingComponent) {
    val state by component.state.collectAsState()
    val theme = LocalAppTheme.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.colors.backgroundSecondary)
            .wstatusBarsPaddingCJ(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                if (state.selectedGame != null) {
                    CJText(
                        text = "←",
                        fontSize = 22.sp,
                        color = theme.colors.primaryFont,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { component.onSelectGame(null) }
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                    )
                }
                CJText(
                    text = stringResource(state.selectedGame?.titleRes() ?: Res.string.practice),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            DevicePicker(state, component)
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (val game = state.selectedGame) {
                null -> GameMenu(onSelect = component::onSelectGame)
                TrainingGame.SightReading -> SightReadingGame(component)
                TrainingGame.PlayAlong -> PlayAlongGame(component)
                TrainingGame.EarTraining -> EarTrainingGame(component)
                TrainingGame.Echo -> EchoGame(component)
            }
        }
    }
}

@Composable
private fun DevicePicker(state: TrainingState, component: TrainingComponent) {
    val theme = LocalAppTheme.current
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        CJText(
            text = stringResource(Res.string.midi_device),
            fontSize = 12.sp,
            color = theme.colors.secondaryFont,
        )
        if (state.devices.isEmpty()) {
            CJText(
                text = stringResource(Res.string.no_midi_device),
                fontSize = 12.sp,
                color = theme.colors.secondaryFont,
            )
        } else {
            state.devices.forEach { device ->
                Chip(
                    text = device.name,
                    selected = state.selectedDeviceId == device.id,
                    onClick = { component.onSelectDevice(device.id) },
                )
            }
        }
        Chip(
            text = stringResource(Res.string.refresh_devices),
            selected = false,
            onClick = { component.onRefreshDevices() },
        )
    }
}

@Composable
private fun GameMenu(onSelect: (TrainingGame) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 240.dp),
        modifier = Modifier.fillMaxSize().navigationBarsPaddingCJ(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items = TrainingGame.entries.toList(), key = { it.name }) { game ->
            GameCard(game = game, onClick = { onSelect(game) })
        }
    }
}

@Composable
private fun GameCard(game: TrainingGame, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(theme.colors.backgroundPrimary)
            .clickable { onClick() }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CJText(
            text = stringResource(game.titleRes()),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = theme.colors.primaryFont,
        )
        CJText(
            text = stringResource(game.descRes()),
            fontSize = 13.sp,
            color = theme.colors.secondaryFont,
        )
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
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

private fun TrainingGame.titleRes(): StringResource = when (this) {
    TrainingGame.SightReading -> Res.string.sight_reading
    TrainingGame.PlayAlong -> Res.string.play_along
    TrainingGame.EarTraining -> Res.string.ear_training
    TrainingGame.Echo -> Res.string.play_what_you_hear
}

private fun TrainingGame.descRes(): StringResource = when (this) {
    TrainingGame.SightReading -> Res.string.sight_reading_desc
    TrainingGame.PlayAlong -> Res.string.play_along_desc
    TrainingGame.EarTraining -> Res.string.ear_training_desc
    TrainingGame.Echo -> Res.string.play_what_you_hear_desc
}
