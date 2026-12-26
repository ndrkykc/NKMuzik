package com.nkapps.nkmuzik.ui.settings
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.PhonelinkSetup
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.data.preferences.AppUsageMode
import com.nkapps.nkmuzik.ui.theme.DeepNightBlue
import com.nkapps.nkmuzik.ui.theme.MysticGoldMat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProSettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val dynamicColor by viewModel.dynamicColor.collectAsStateWithLifecycle()
    val usageMode by viewModel.usageMode.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val isProOnboardingCompleted by viewModel.isProOnboardingCompleted.collectAsStateWithLifecycle()
    val useBottomNavBar by viewModel.useBottomNavBar.collectAsStateWithLifecycle()
    val showTitleSheen by viewModel.showTitleSheen.collectAsStateWithLifecycle()
    val miniPlayerFullStyle by viewModel.miniPlayerFullStyle.collectAsStateWithLifecycle()
    val isOnlineHomeLayoutEnabled by viewModel.isOnlineHomeLayoutEnabled.collectAsStateWithLifecycle()
    val showSearchArtistHeroCard by viewModel.showSearchArtistHeroCard.collectAsStateWithLifecycle()

    var showProOnboardingDialog by remember { mutableStateOf(false) }

    val onSelectProMode = {
        if (!isProOnboardingCompleted) {
            showProOnboardingDialog = true
        } else {
            viewModel.setUsageMode(AppUsageMode.PRO)
        }
    }

    val isKolayAppMode = usageMode == AppUsageMode.KOLAY

    val cardBackgroundColor = Color.Transparent
    val cardIconTint = if (dynamicColor) {
        MaterialTheme.colorScheme.primary
    } else {
        MysticGoldMat
    }

    val switchColors = if (dynamicColor) {
        SwitchDefaults.colors()
    } else {
        SwitchDefaults.colors(
            checkedThumbColor = DeepNightBlue,
            checkedTrackColor = MysticGoldMat
        )
    }

    val settingTitleStyle = MaterialTheme.typography.titleMedium.copy(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.usage_mode_settings_title),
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.usage_mode_label),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )

            // 1. KOLAY MOD SEÇİM KARTI
            val isKolaySelected = usageMode == AppUsageMode.KOLAY
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (isKolaySelected) MaterialTheme.colorScheme.primaryContainer else cardBackgroundColor,
                border = BorderStroke(
                    width = if (isKolaySelected) 2.dp else 1.dp,
                    color = if (isKolaySelected) cardIconTint else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.setUsageMode(AppUsageMode.KOLAY) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isKolaySelected,
                        onClick = { viewModel.setUsageMode(AppUsageMode.KOLAY) },
                        colors = RadioButtonDefaults.colors(selectedColor = cardIconTint)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.usage_mode_kolay_default),
                            style = settingTitleStyle,
                            color = if (isKolaySelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.usage_mode_kolay_desc_full),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 2. PRO MOD SEÇİM KARTI
            val isProSelected = usageMode == AppUsageMode.PRO
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (isProSelected) MaterialTheme.colorScheme.primaryContainer else cardBackgroundColor,
                border = BorderStroke(
                    width = if (isProSelected) 2.dp else 1.dp,
                    color = if (isProSelected) cardIconTint else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectProMode() }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isProSelected,
                        onClick = { onSelectProMode() },
                        colors = RadioButtonDefaults.colors(selectedColor = cardIconTint)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.usage_mode_pro_label_full),
                            style = settingTitleStyle,
                            color = if (isProSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.usage_mode_pro_desc_full),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // PRO MOD SEÇENEKLERİ BAŞLIĞI
            if (!isKolayAppMode) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.pro_mode_custom_settings),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp)
                )

                // 0. ALT MENÜ DÜZENİ (BOTTOM NAVIGATION)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cardBackgroundColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setUseBottomNavBar(!useBottomNavBar) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ViewAgenda,
                                contentDescription = null,
                                tint = cardIconTint,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.bottom_nav_setting),
                                    style = settingTitleStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (useBottomNavBar) stringResource(R.string.bottom_nav_enabled_desc) else stringResource(R.string.bottom_nav_disabled_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = useBottomNavBar,
                            onCheckedChange = { isChecked ->
                                viewModel.setUseBottomNavBar(isChecked)
                            },
                            colors = switchColors
                        )
                    }
                }

                // 1. ÇEVRİM İÇİ ANA SAYFA DÜZENİ (ONLINE HOME DISCOVERY)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cardBackgroundColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val newTarget = !isOnlineHomeLayoutEnabled
                            viewModel.setOnlineHomeLayoutEnabled(newTarget)
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhonelinkSetup,
                                contentDescription = null,
                                tint = cardIconTint,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.online_home_setting),
                                    style = settingTitleStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isOnlineHomeLayoutEnabled) stringResource(R.string.online_home_enabled_desc)
                                           else stringResource(R.string.online_home_disabled_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = isOnlineHomeLayoutEnabled,
                            onCheckedChange = { isChecked ->
                                viewModel.setOnlineHomeLayoutEnabled(isChecked)
                            },
                            colors = switchColors
                        )
                    }
                }

                // 2. ARAMA SANATÇI ÖNERİ KARTI
                val isHeroCardEligible = useBottomNavBar
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cardBackgroundColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = isHeroCardEligible) {
                            viewModel.setShowSearchArtistHeroCard(!showSearchArtistHeroCard)
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = if (isHeroCardEligible) cardIconTint else cardIconTint.copy(alpha = 0.4f),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.pro_search_artist_card),
                                    style = settingTitleStyle,
                                    color = if (isHeroCardEligible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                                val subtitleStr = when {
                                    !isHeroCardEligible -> "Yalnızca Alt Menü Barı aktifken kullanılabilir."
                                    showSearchArtistHeroCard -> "Aramalarda en üstte HD sanatçı profil kartı gösterilir."
                                    else -> "Devre dışı bırakıldı (Gösterilmeyecek)."
                                }
                                Text(
                                    text = subtitleStr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isHeroCardEligible) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            }
                        }
                        Switch(
                            checked = showSearchArtistHeroCard && isHeroCardEligible,
                            enabled = isHeroCardEligible,
                            onCheckedChange = { isChecked ->
                                viewModel.setShowSearchArtistHeroCard(isChecked)
                            },
                            colors = switchColors
                        )
                    }
                }

                // 2. BAŞLIK GÖLGE GEÇİŞİ (TITLE SHEEN)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cardBackgroundColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setShowTitleSheen(!showTitleSheen) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Gradient,
                                contentDescription = null,
                                tint = cardIconTint,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.title_sheen_setting),
                                    style = settingTitleStyle
                                )
                                Text(
                                    text = if (showTitleSheen) stringResource(R.string.title_sheen_enabled) else stringResource(R.string.title_sheen_disabled),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = showTitleSheen,
                            onCheckedChange = { isChecked ->
                                viewModel.setShowTitleSheen(isChecked)
                            },
                            colors = switchColors
                        )
                    }
                }

                // 3. GELİŞMİŞ MİNİ OYNATICI GÖRÜNÜMÜ (MINI PLAYER FULL STYLE)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cardBackgroundColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setMiniPlayerFullStyle(!miniPlayerFullStyle) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ColorLens,
                                contentDescription = null,
                                tint = cardIconTint,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.mini_player_style_setting),
                                    style = settingTitleStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (miniPlayerFullStyle) stringResource(R.string.mini_player_style_enabled_desc) else stringResource(R.string.mini_player_style_disabled_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = miniPlayerFullStyle,
                            onCheckedChange = { isChecked ->
                                viewModel.setMiniPlayerFullStyle(isChecked)
                            },
                            colors = switchColors
                        )
                    }
                }

                // 4. ANA SAYFA İÇERİK YENİLEME SIKLIĞI (HOME REFRESH INTERVAL)
                val homeRefreshInterval by viewModel.homeRefreshInterval.collectAsStateWithLifecycle()
                var showRefreshDialog by remember { mutableStateOf(false) }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cardBackgroundColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showRefreshDialog = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = cardIconTint,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.home_refresh_interval_setting),
                                    style = settingTitleStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val isEnglish = com.nkapps.nkmuzik.utils.LanguageManager.getLanguage() == "en"
                                val intervalLabel = when (homeRefreshInterval) {
                                    com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval.HOURS_1 -> if (isEnglish) "1 Hour" else "1 Saat"
                                    com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval.HOURS_6 -> if (isEnglish) "6 Hours (Default)" else "6 Saat (Varsayılan)"
                                    com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval.HOURS_12 -> if (isEnglish) "12 Hours" else "12 Saat"
                                    com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval.DAYS_1 -> if (isEnglish) "1 Day" else "1 Gün"
                                    com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval.WEEKS_1 -> if (isEnglish) "1 Week" else "1 Hafta"
                                    com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval.MANUAL -> if (isEnglish) "Manual Only" else "Yalnızca El İle (Manuel)"
                                }
                                Text(
                                    text = intervalLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Seç",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (showRefreshDialog) {
                    val isEnglish = com.nkapps.nkmuzik.utils.LanguageManager.getLanguage() == "en"
                    AlertDialog(
                        onDismissRequest = { showRefreshDialog = false },
                        title = { Text(stringResource(R.string.select_home_refresh_interval)) },
                        text = {
                            Column {
                                com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval.entries.forEach { interval ->
                                    val intervalLabel = when (interval) {
                                        com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval.HOURS_1 -> if (isEnglish) "1 Hour" else "1 Saat"
                                        com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval.HOURS_6 -> if (isEnglish) "6 Hours (Default)" else "6 Saat (Varsayılan)"
                                        com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval.HOURS_12 -> if (isEnglish) "12 Hours" else "12 Saat"
                                        com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval.DAYS_1 -> if (isEnglish) "1 Day" else "1 Gün"
                                        com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval.WEEKS_1 -> if (isEnglish) "1 Week" else "1 Hafta"
                                        com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval.MANUAL -> if (isEnglish) "Manual Only" else "Yalnızca El İle (Manuel)"
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.setHomeRefreshInterval(interval)
                                                showRefreshDialog = false
                                            }
                                            .padding(vertical = 10.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = (homeRefreshInterval == interval),
                                            onClick = null,
                                            colors = RadioButtonDefaults.colors(selectedColor = MysticGoldMat)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = intervalLabel,
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }
                                }
                            }
                        },
                        confirmButton = {},
                        dismissButton = {
                            TextButton(onClick = { showRefreshDialog = false }) {
                                Text(stringResource(R.string.cancel))
                            }
                        }
                    )
                }
            }
        }
    }

    if (showProOnboardingDialog) {
        com.nkapps.nkmuzik.ui.home.components.ProOnboardingDialog(
            currentTheme = themeMode,
            onThemeChanged = { mode -> viewModel.setThemeMode(mode) },
            onModeSelected = { mode -> viewModel.setUsageMode(mode) },
            initialStep = 2,
            onComplete = { artists, genres, isOnlineLayoutEnabled ->
                viewModel.setUsageMode(AppUsageMode.PRO)
                viewModel.saveProPreferences(artists, genres, isOnlineLayoutEnabled)
                showProOnboardingDialog = false
            }
        )
    }
}
