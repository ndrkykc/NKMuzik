package com.nkapps.nkmuzik.ui.equalizer
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.player.AudioFxState
import com.nkapps.nkmuzik.ui.settings.SettingsViewModel
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    onBack: () -> Unit = {}
) {
    val fxState by viewModel.audioFxState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.equalizer_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.statusBarsPadding(),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
            ) {
                EqualizerContent(
                    fxState = fxState,
                    onToggleEqualizer = { viewModel.toggleEqualizer(it) },
                    onSelectPreset = { viewModel.selectPreset(it) },
                    onBandLevelChange = { bandIndex, levelMilliBel ->
                        viewModel.setBandLevel(bandIndex, levelMilliBel)
                    },
                    onToggleBassBoost = { viewModel.toggleBassBoost(it) },
                    onBassBoostStrengthChange = { viewModel.setBassBoostStrength(it) }
                )
            }
        }
    }
}

@Composable
fun EqualizerContent(
    fxState: AudioFxState,
    onToggleEqualizer: (Boolean) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onBandLevelChange: (Short, Short) -> Unit,
    onToggleBassBoost: (Boolean) -> Unit,
    onBassBoostStrengthChange: (Short) -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Equalizer Toggle Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(stringResource(R.string.graphic_equalizer), style = MaterialTheme.typography.titleMedium)
                        if (fxState.isEqualizerEnabled) {
                            Text(
                                stringResource(R.string.setting_enabled),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Switch(
                        checked = fxState.isEqualizerEnabled,
                        onCheckedChange = onToggleEqualizer
                    )
                }

                if (fxState.isEqualizerEnabled) {
                    Spacer(modifier = Modifier.height(16.dp))

                    // Preset Selector Chips
                    Text(stringResource(R.string.presets_label), style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(fxState.presetNames) { index, name ->
                            val localizedPresetName = when (name.lowercase()) {
                                "normal", "flat" -> stringResource(R.string.preset_flat)
                                "pop" -> stringResource(R.string.preset_pop)
                                "rock" -> stringResource(R.string.preset_rock)
                                "jazz", "caz" -> stringResource(R.string.preset_jazz)
                                "klasik", "classical" -> stringResource(R.string.preset_classical)
                                "bas güçlendirme", "bass boost" -> stringResource(R.string.bass_boost)
                                else -> name
                            }
                            FilterChip(
                                selected = fxState.selectedPresetIndex == index,
                                onClick = { onSelectPreset(index) },
                                label = { Text(localizedPresetName) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Frequency Band Sliders (Yatay Yan Yana Sıralı Ekolayzer Bantları)
                    Text(stringResource(R.string.frequency_bands), style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (fxState.bands.size <= 5) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                fxState.bands.forEach { band ->
                                    VerticalBandFaderItem(
                                        label = band.centerFreqFormatted,
                                        currentLevelMilliBel = band.currentLevelMilliBel,
                                        minMilliBel = band.minLevelMilliBel,
                                        maxMilliBel = band.maxLevelMilliBel,
                                        onValueChange = { newMilliBel ->
                                            onBandLevelChange(band.index, newMilliBel)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                itemsIndexed(fxState.bands) { _, band ->
                                    VerticalBandFaderItem(
                                        label = band.centerFreqFormatted,
                                        currentLevelMilliBel = band.currentLevelMilliBel,
                                        minMilliBel = band.minLevelMilliBel,
                                        maxMilliBel = band.maxLevelMilliBel,
                                        onValueChange = { newMilliBel ->
                                            onBandLevelChange(band.index, newMilliBel)
                                        },
                                        modifier = Modifier.width(60.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bass Boost Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(stringResource(R.string.bass_boost_full), style = MaterialTheme.typography.titleMedium)
                        if (fxState.isBassBoostEnabled) {
                            Text(
                                stringResource(R.string.setting_enabled),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Switch(
                        checked = fxState.isBassBoostEnabled,
                        onCheckedChange = onToggleBassBoost
                    )
                }

                if (fxState.isBassBoostEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val percent = (fxState.bassBoostStrength.toFloat() / 1000f * 100f).roundToInt()
                    Text(stringResource(R.string.equalizer_level_percent, percent), style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = fxState.bassBoostStrength.toFloat(),
                        onValueChange = { newValue ->
                            onBassBoostStrengthChange(newValue.roundToInt().toShort())
                        },
                        valueRange = 0f..1000f
                    )
                }
            }
        }
    }
}

@Composable
fun VerticalBandFaderItem(
    label: String,
    currentLevelMilliBel: Short,
    minMilliBel: Short,
    maxMilliBel: Short,
    onValueChange: (Short) -> Unit,
    modifier: Modifier = Modifier
) {
    val levelDb = currentLevelMilliBel / 100f
    val formattedDb = String.format(Locale.getDefault(), "%+.1f dB", levelDb)

    Column(
        modifier = modifier
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Top: dB Level Value
        Text(
            text = formattedDb,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            ),
            color = if (currentLevelMilliBel != 0.toShort()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )

        // Middle: Vertical Slider Column
        Box(
            modifier = Modifier
                .height(170.dp)
                .width(38.dp),
            contentAlignment = Alignment.Center
        ) {
            Slider(
                value = currentLevelMilliBel.toFloat(),
                onValueChange = { onValueChange(it.roundToInt().toShort()) },
                valueRange = minMilliBel.toFloat()..maxMilliBel.toFloat(),
                modifier = Modifier
                    .requiredWidth(160.dp)
                    .graphicsLayer {
                        rotationZ = -90f
                    }
            )
        }

        // Bottom: Frequency Label
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}
