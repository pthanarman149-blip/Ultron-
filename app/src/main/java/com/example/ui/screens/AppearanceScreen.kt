package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AccentPalette
import com.example.model.BackgroundStyle
import com.example.model.CardLook
import com.example.model.CentrepieceStyle
import com.example.model.FontLook
import com.example.model.ThemePreset
import com.example.model.UltronAppearanceConfig
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceScreen(
    config: UltronAppearanceConfig,
    onSelectThemePreset: (ThemePreset) -> Unit,
    onSelectAccent: (AccentPalette) -> Unit,
    onSelectFontLook: (FontLook) -> Unit,
    onSelectCardLook: (CardLook) -> Unit,
    onSelectCentrepiece: (CentrepieceStyle) -> Unit,
    onSelectBackground: (BackgroundStyle) -> Unit,
    onChangeCornerRadius: (Int) -> Unit,
    onChangeGlow: (Float) -> Unit,
    onResetDefaults: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Customize",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    IconButton(
                        onClick = onDone,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Close customize")
                    }
                }
                Text(
                    text = "Changes apply live. You can also just tell Ultron — \"make the screen amber\", or \"switch to Iron Man mode\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Theme Presets
            item {
                Text("Theme", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = config.themePreset == preset,
                            onClick = { onSelectThemePreset(preset) },
                            label = { Text(preset.label) },
                            modifier = Modifier.testTag("theme_preset_${preset.id}")
                        )
                    }
                }
            }

            // Colour Swatches
            item {
                Text("Colours", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AccentPalette.entries.forEach { palette ->
                        val selected = config.accent == palette
                        val swatchColor = Color(palette.colorLong)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .then(
                                    if (selected) {
                                        Modifier.border(3.dp, Color.White, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("color_swatch_${palette.id}")
                                .clickable { onSelectAccent(palette) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "${palette.label} selected",
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Look Options (Font, Cards, Centrepiece)
            item {
                Text("Look", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))

                LookRow(
                    label = "Font",
                    options = FontLook.entries.map { it.label to (config.fontLook == it) },
                    onSelect = { idx -> onSelectFontLook(FontLook.entries[idx]) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                LookRow(
                    label = "Cards",
                    options = CardLook.entries.map { it.label to (config.cardLook == it) },
                    onSelect = { idx -> onSelectCardLook(CardLook.entries[idx]) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                LookRow(
                    label = "Centrepiece",
                    options = CentrepieceStyle.entries.map { it.label to (config.centrepiece == it) },
                    onSelect = { idx -> onSelectCentrepiece(CentrepieceStyle.entries[idx]) }
                )
            }

            // Sliders (Corners & Glow)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Corners", style = MaterialTheme.typography.bodyMedium)
                    Text("${config.cornerRadiusDp}dp", style = MaterialTheme.typography.labelMedium)
                }
                Slider(
                    value = config.cornerRadiusDp.toFloat(),
                    onValueChange = { onChangeCornerRadius(it.roundToInt()) },
                    valueRange = 6f..26f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Glow", style = MaterialTheme.typography.bodyMedium)
                    Text("${(config.glowIntensity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                }
                Slider(
                    value = config.glowIntensity,
                    onValueChange = onChangeGlow,
                    valueRange = 0.1f..1f
                )
            }

            // Background Grid
            item {
                Text("Background", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                val rows = BackgroundStyle.entries.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { bg ->
                                val selected = config.background == bg
                                OutlinedCard(
                                    onClick = { onSelectBackground(bg) },
                                    colors = CardDefaults.outlinedCardColors(
                                        containerColor = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        }
                                    ),
                                    border = BorderStroke(
                                        if (selected) 1.5.dp else 1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = bg.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                            }
                            if (rowItems.size < 3) {
                                repeat(3 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Reset & Done Bar (Screenshot 3 & 4)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onResetDefaults,
                modifier = Modifier.weight(1f)
            ) {
                Text("Reset to defaults")
            }
            Button(
                onClick = onDone,
                modifier = Modifier.weight(1f)
            ) {
                Text("Done")
            }
        }
    }
}

@Composable
private fun LookRow(
    label: String,
    options: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { idx, (optLabel, selected) ->
                FilterChip(
                    selected = selected,
                    onClick = { onSelect(idx) },
                    label = { Text(optLabel) }
                )
            }
        }
    }
}
