package com.nkapps.nkmuzik.ui.settings
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.ui.theme.DeepNightBlue
import com.nkapps.nkmuzik.ui.theme.MysticGoldMat
import com.nkapps.nkmuzik.ui.theme.ThemeMode

import androidx.compose.material.icons.rounded.Info

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNavigateToProSettings: () -> Unit,
    onNavigateToEqualizer: () -> Unit,
    onNavigateToAdvancedSettings: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToStats: () -> Unit = {}
) {
    val viewModel: SettingsViewModel = hiltViewModel()
    val context = LocalContext.current

    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val usageMode by viewModel.usageMode.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val isCoverDynamicColorEnabled by viewModel.isCoverDynamicColorEnabled.collectAsStateWithLifecycle()
    val dynamicColor by viewModel.dynamicColor.collectAsStateWithLifecycle()

    var showUsageModeDialog by remember { mutableStateOf(false) }
    var showSwitchToKolayConfirmDialog by remember { mutableStateOf(false) }
    var showVisualSettingsDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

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
                        text = stringResource(R.string.settings_title),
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
                .padding(horizontal = 16.dp, vertical = 2.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 0. KULLANIM ŞEKLİ VE PRO AYARLAR (TAM EKRAN)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = cardBackgroundColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToProSettings() }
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
                                text = stringResource(R.string.usage_mode_settings_title),
                                style = settingTitleStyle
                            )
                            val modeLabel = if (usageMode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.KOLAY) {
                                stringResource(R.string.usage_mode_kolay_label)
                            } else {
                                stringResource(R.string.usage_mode_pro_label)
                            }
                            Text(
                                text = modeLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = stringResource(R.string.usage_mode_settings_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. GELİŞMİŞ AYARLAR (ADVANCED SETTINGS)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = cardBackgroundColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToAdvancedSettings)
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
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = cardIconTint,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.advanced_settings_title),
                                style = settingTitleStyle
                            )
                            Text(
                                text = stringResource(R.string.advanced_settings_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = stringResource(R.string.advanced_settings_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3. DİL / LANGUAGE
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = cardBackgroundColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showLanguageDialog = true }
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
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = cardIconTint,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.language_setting),
                                style = settingTitleStyle
                            )
                            val languageLabel = if (language == "tr") {
                                stringResource(R.string.lang_turkish)
                            } else {
                                stringResource(R.string.lang_english)
                            }
                            Text(
                                text = languageLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = stringResource(R.string.select_language),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 4. EKOLAYZER (EQUALIZER)

            // 4. EKOLAYZER (EQUALIZER)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = cardBackgroundColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = {
                        viewModel.logFeatureUsed("equalizer")
                        onNavigateToEqualizer()
                    })
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Equalizer,
                            contentDescription = null,
                            tint = cardIconTint,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.equalizer),
                                style = settingTitleStyle
                            )
                            Text(
                                text = stringResource(R.string.equalizer_and_sound_effects),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = {
                        viewModel.logFeatureUsed("equalizer")
                        onNavigateToEqualizer()
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = stringResource(R.string.equalizer_open)
                        )
                    }
                }
            }

            // 4B. DİNLEME İSTATİSTİKLERİ (ÖZETİM)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = cardBackgroundColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToStats)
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
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = cardIconTint,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.stats_menu_title),
                                style = settingTitleStyle
                            )
                            Text(
                                text = stringResource(R.string.stats_menu_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = stringResource(R.string.stats_menu_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 5. HAKKINDA / ABOUT
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = cardBackgroundColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToAbout)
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
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = cardIconTint,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.about_title),
                                style = settingTitleStyle
                            )
                            Text(
                                text = stringResource(R.string.about_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = stringResource(R.string.about_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 64.dp), // Görünürlüğü artırmak için alt boşluk eklendi
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val infoColor = if (MaterialTheme.colorScheme.background == DeepNightBlue) {
                    Color(0xFF9E9E9E)
                } else {
                    MaterialTheme.colorScheme.onSurface // Her temada kesin görünen renk kullanıldı
                }

                Text(
                    text = "NK Müzik v${com.nkapps.nkmuzik.BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = infoColor.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Image(
                    painter = painterResource(R.drawable.ic_dev_signature),
                    contentDescription = "Geliştirici İmzası",
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(infoColor),
                    modifier = Modifier
                        .height(38.dp)
                        .clickable { showAboutDialog = true }
                )
            }
        }
    }

    if (showVisualSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showVisualSettingsDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.settings_visual_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Tema Seçimi
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showVisualSettingsDialog = false
                                showThemeDialog = true
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = cardIconTint,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.theme_setting),
                                    style = settingTitleStyle
                                )
                                val themeLabel = when (themeMode) {
                                    ThemeMode.NIGHT_BLUE -> stringResource(R.string.theme_night_blue)
                                    ThemeMode.DARK -> stringResource(R.string.theme_dark)
                                    ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                                    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                                }
                                Text(
                                    text = themeLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = stringResource(R.string.select_theme),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider()

                    // 2. Kapak Görseline Göre Dinamik Renkler
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.setCoverDynamicColorEnabled(!isCoverDynamicColorEnabled)
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = cardIconTint,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.dynamic_colors_cover),
                                    style = settingTitleStyle
                                )
                                Text(
                                    text = if (isCoverDynamicColorEnabled) stringResource(R.string.setting_enabled) else stringResource(R.string.setting_disabled),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = isCoverDynamicColorEnabled,
                            onCheckedChange = { isChecked ->
                                viewModel.setCoverDynamicColorEnabled(isChecked)
                            },
                            colors = switchColors
                        )
                    }

                    // 3. Material You Dinamik Renkler (Android 12+)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        HorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setDynamicColor(!dynamicColor)
                                },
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
                                        text = stringResource(R.string.dynamic_colors_material),
                                        style = settingTitleStyle
                                    )
                                    Text(
                                        text = if (dynamicColor) stringResource(R.string.setting_enabled) else stringResource(R.string.setting_disabled),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = dynamicColor,
                                onCheckedChange = { isChecked ->
                                    viewModel.setDynamicColor(isChecked)
                                },
                                colors = switchColors
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showVisualSettingsDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }



    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text(stringResource(R.string.select_theme)) },
            text = {
                Column {
                    val themes = listOf(
                        ThemeMode.NIGHT_BLUE to stringResource(R.string.theme_night_blue),
                        ThemeMode.DARK to stringResource(R.string.theme_dark),
                        ThemeMode.LIGHT to stringResource(R.string.theme_light),
                        ThemeMode.SYSTEM to stringResource(R.string.theme_system)
                    )
                    themes.forEach { (mode, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = (themeMode == mode),
                                    onClick = {
                                        viewModel.setThemeMode(mode)
                                        showThemeDialog = false
                                    },
                                    role = Role.RadioButton
                                )
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (themeMode == mode),
                                onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = MysticGoldMat)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(stringResource(R.string.select_language)) },
            text = {
                Column {
                    val languages = listOf("tr" to stringResource(R.string.lang_turkish), "en" to stringResource(R.string.lang_english))
                    languages.forEach { (code, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = (language == code),
                                    onClick = {
                                        viewModel.setLanguage(code)
                                        showLanguageDialog = false
                                    },
                                    role = Role.RadioButton
                                )
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (language == code),
                                onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = MysticGoldMat)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showAboutDialog) {
        val openPlayStoreDeveloperPage: () -> Unit = {
            val devUrl = "https://play.google.com/store/apps/dev?id=8720751548372835422"
            try {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse(devUrl)
                    setPackage("com.android.vending")
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                try {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        data = Uri.parse(devUrl)
                    }
                    context.startActivity(intent)
                } catch (_: Exception) {
                    Toast.makeText(context, "Play Store açılamadı", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val openGitHubDeveloperPage: () -> Unit = {
            val githubUrl = "https://github.com/ndrkykc?tab=projects"
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(githubUrl))
                context.startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(context, "GitHub açılamadı", Toast.LENGTH_SHORT).show()
            }
        }

        Dialog(
            onDismissRequest = { showAboutDialog = false },
            properties = DialogProperties(
                dismissOnBackPress = true,
                dismissOnClickOutside = true,
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            val density = LocalDensity.current
            val startOffsetYPx = remember(density) { with(density) { 210.dp.toPx() } }
            val backdropAlpha = remember { Animatable(0f) }
            val sigOffsetY = remember { Animatable(startOffsetYPx) }
            val sigScale = remember { Animatable(0.62f) }
            val sigAlpha = remember { Animatable(0f) }
            val glowScale = remember { Animatable(0.4f) }
            val glowAlpha = remember { Animatable(0f) }
            val cardScale = remember { Animatable(0.84f) }
            val cardAlpha = remember { Animatable(0f) }
            var introFinished by remember { mutableStateOf(false) }
            val animScope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                // Stage 1: Unhurried cinematic glide into exact screen center
                val stage1Backdrop = launch {
                    backdropAlpha.animateTo(0.88f, tween(580, easing = FastOutSlowInEasing))
                }
                val stage1Alpha = launch {
                    sigAlpha.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
                }
                val stage1Move = launch {
                    sigOffsetY.animateTo(0f, tween(650, easing = FastOutSlowInEasing))
                }
                val stage1Scale = launch {
                    sigScale.animateTo(1.65f, tween(650, easing = FastOutSlowInEasing))
                }
                val stage1GlowAlpha = launch {
                    glowAlpha.animateTo(0.48f, tween(650, easing = FastOutSlowInEasing))
                }
                val stage1GlowScale = launch {
                    glowScale.animateTo(1.25f, tween(650, easing = FastOutSlowInEasing))
                }
                stage1Backdrop.join()
                stage1Alpha.join()
                stage1Move.join()
                stage1Scale.join()
                stage1GlowAlpha.join()
                stage1GlowScale.join()

                // Dramatic beat in the center so the signature stands out
                delay(280L)

                // Stage 2: Full Netflix-style zoom-through (stays crisp until filling the screen)
                val zoomEasing = CubicBezierEasing(0.35f, 0f, 0.15f, 1f)
                val zoomScaleJob = launch {
                    sigScale.animateTo(9.0f, tween(850, easing = zoomEasing))
                }
                val zoomFadeJob = launch {
                    delay(360L)
                    sigAlpha.animateTo(0f, tween(490, easing = FastOutSlowInEasing))
                }
                val glowExpandJob = launch {
                    glowScale.animateTo(4.6f, tween(800, easing = zoomEasing))
                }
                val glowFadeJob = launch {
                    delay(300L)
                    glowAlpha.animateTo(0f, tween(500, easing = FastOutSlowInEasing))
                }

                // Stage 3: Card emerges smoothly right as the zoomed signature passes through
                delay(560L)
                val cardFadeJob = launch {
                    cardAlpha.animateTo(1f, tween(460, easing = FastOutSlowInEasing))
                }
                val cardSpringJob = launch {
                    cardScale.animateTo(
                        1f,
                        spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessLow)
                    )
                }

                zoomScaleJob.join()
                zoomFadeJob.join()
                glowExpandJob.join()
                glowFadeJob.join()
                cardFadeJob.join()
                cardSpringJob.join()
                introFinished = true
            }

            val glowTint = MaterialTheme.colorScheme.onSurface

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = backdropAlpha.value))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (!introFinished) {
                            introFinished = true
                            animScope.launch {
                                sigAlpha.snapTo(0f)
                                glowAlpha.snapTo(0f)
                                backdropAlpha.snapTo(0.84f)
                                cardAlpha.snapTo(1f)
                                cardScale.snapTo(1f)
                            }
                        } else {
                            showAboutDialog = false
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // Soft cinematic radial spotlight behind signature
                if (glowAlpha.value > 0.01f) {
                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .graphicsLayer {
                                scaleX = glowScale.value
                                scaleY = glowScale.value
                                alpha = glowAlpha.value
                            }
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        glowTint.copy(alpha = 0.35f),
                                        glowTint.copy(alpha = 0.12f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }

                // Animated signature centerpiece
                if (sigAlpha.value > 0.01f) {
                    Image(
                        painter = painterResource(R.drawable.ic_dev_signature),
                        contentDescription = "Geliştirici İmzası",
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.tint(Color.White),
                        modifier = Modifier
                            .height(54.dp)
                            .graphicsLayer {
                                translationY = sigOffsetY.value
                                scaleX = sigScale.value
                                scaleY = sigScale.value
                                alpha = sigAlpha.value
                            }
                    )
                }

                // Revealed content card
                if (cardAlpha.value > 0.01f) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 0.dp,
                        shadowElevation = 14.dp,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .padding(horizontal = 28.dp)
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = cardScale.value
                                scaleY = cardScale.value
                                alpha = cardAlpha.value
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { /* Keep clicks inside card from dismissing */ }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.settings_other_apps),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Surface(
                                onClick = openPlayStoreDeveloperPage,
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF000000),
                                border = BorderStroke(1.dp, Color(0xFF444444)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_google_play_logo),
                                        contentDescription = "Google Play",
                                        tint = Color.Unspecified,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "GET IT ON",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.sp),
                                            color = Color(0xFFCCCCCC)
                                        )
                                        Text(
                                            text = "Google Play",
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                onClick = openGitHubDeveloperPage,
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF000000),
                                border = BorderStroke(1.dp, Color(0xFF444444)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_github_logo),
                                        contentDescription = "GitHub",
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "VIEW ON",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.sp),
                                            color = Color(0xFFCCCCCC)
                                        )
                                        Text(
                                            text = "GitHub",
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            TextButton(
                                onClick = { showAboutDialog = false },
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Text(stringResource(R.string.close))
                            }
                        }
                    }
                }
            }
        }
    }
}
