package com.nkapps.nkmuzik.ui.permission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.nkapps.nkmuzik.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nkapps.nkmuzik.ui.settings.SettingsViewModel
import com.nkapps.nkmuzik.ui.theme.DeepNightBlue
import com.nkapps.nkmuzik.ui.theme.MysticGoldMat

fun getRequiredPermissions(): Array<String> {
    val permissions = mutableListOf<String>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        permissions.add(Manifest.permission.READ_MEDIA_AUDIO)
        permissions.add(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    }
    return permissions.toTypedArray()
}

fun hasAudioPermissionGranted(context: Context): Boolean {
    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    return context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
}

fun checkPermissionsGranted(context: Context): Boolean {
    val required = getRequiredPermissions()
    return required.all { permission ->
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    }
}

@Composable
fun PermissionRationaleDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = MysticGoldMat
            )
        },
        title = {
            Text(
                text = "İzin İsteği",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column {
                Text(
                    text = "NK Müzik uygulamasının sorunsuz çalışabilmesi için aşağıdaki izinlere ihtiyacı vardır:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LibraryMusic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Medya / Depolama: Cihazınızdaki ses dosyalarını taramak, kütüphanede göstermek, yönetmek için.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Bildirimler: Arka planda müzik çalarken kilit ekranı ve bildirim kontrollerini sunmak için.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MysticGoldMat,
                    contentColor = DeepNightBlue
                )
            ) {
                Text("İzin Ver", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Daha Sonra")
            }
        }
    )
}

@Composable
fun FirstLaunchModeSelectionDialog(
    onModeSelected: (com.nkapps.nkmuzik.data.preferences.AppUsageMode) -> Unit
) {
    var selectedMode by remember { mutableStateOf(com.nkapps.nkmuzik.data.preferences.AppUsageMode.KOLAY) }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = { onModeSelected(selectedMode) },
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                // Top Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = "1/1",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(32.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = stringResource(R.string.usage_mode_label),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Text(
                        text = "NK Müzik uygulamasını hangi görünüm modu ile kullanmak istersiniz?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp, bottom = 24.dp)
                    )

                    // Option 1: KOLAY KULLANIM (Varsayılan)
                    val isKolaySelected = selectedMode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.KOLAY
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isKolaySelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            width = if (isKolaySelected) 2.dp else 1.dp,
                            color = if (isKolaySelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedMode = com.nkapps.nkmuzik.data.preferences.AppUsageMode.KOLAY }
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isKolaySelected,
                                onClick = { selectedMode = com.nkapps.nkmuzik.data.preferences.AppUsageMode.KOLAY },
                                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.usage_mode_kolay_default),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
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

                    Spacer(modifier = Modifier.height(14.dp))

                    // Option 2: PROFESYONEL KULLANIM
                    val isProSelected = selectedMode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isProSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            width = if (isProSelected) 2.dp else 1.dp,
                            color = if (isProSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedMode = com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO }
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isProSelected,
                                onClick = { selectedMode = com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO },
                                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.usage_mode_pro_label_full),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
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
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Unified Pinned Bottom Action Button
                Button(
                    onClick = { onModeSelected(selectedMode) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "Devam Et",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
fun PermissionHandler(
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    onPermissionsGranted: () -> Unit = {},
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val isFirstLaunchModeSelected by settingsViewModel.isFirstLaunchModeSelected.collectAsState()
    val usageMode by settingsViewModel.usageMode.collectAsState()
    val themeMode by settingsViewModel.themeMode.collectAsState()
    val isProOnboardingCompleted by settingsViewModel.isProOnboardingCompleted.collectAsState()

    var hasCoreAudioPermission by remember { mutableStateOf(hasAudioPermissionGranted(context)) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var showProOnboarding by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val coreGranted = hasAudioPermissionGranted(context)
        hasCoreAudioPermission = coreGranted
        showPermissionDialog = false
        if (coreGranted) {
            onPermissionsGranted()
        }
    }

    when (isFirstLaunchModeSelected) {
        null -> {
            // DataStore henüz yükleniyor, diyaloğu flaşlatmadan bekle
        }
        false -> {
            FirstLaunchModeSelectionDialog(
                onModeSelected = { selectedMode ->
                    settingsViewModel.setFirstLaunchModeSelected(selectedMode)
                    if (selectedMode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO) {
                        showProOnboarding = true
                    } else {
                        if (!hasCoreAudioPermission) {
                            showPermissionDialog = true
                        } else {
                            onPermissionsGranted()
                        }
                    }
                }
            )
        }
        true -> {
            if (showProOnboarding) {
                com.nkapps.nkmuzik.ui.home.components.ProOnboardingDialog(
                    currentTheme = themeMode,
                    onThemeChanged = { mode ->
                        settingsViewModel.setThemeMode(mode)
                    },
                    initialStep = 1,
                    onComplete = { artists, genres, isOnlineLayoutEnabled ->
                        settingsViewModel.saveProPreferences(artists, genres, isOnlineLayoutEnabled)
                        showProOnboarding = false
                        if (!hasCoreAudioPermission) {
                            showPermissionDialog = true
                        } else {
                            onPermissionsGranted()
                        }
                    }
                )
            } else {
                LaunchedEffect(Unit) {
                    if (!hasCoreAudioPermission) {
                        kotlinx.coroutines.delay(1000)
                        showPermissionDialog = true
                    } else {
                        onPermissionsGranted()
                    }
                }

                if (showPermissionDialog && !hasCoreAudioPermission) {
                    PermissionRationaleDialog(
                        onConfirm = {
                            showPermissionDialog = false
                            permissionLauncher.launch(getRequiredPermissions())
                        },
                        onDismiss = {
                            showPermissionDialog = false
                            onPermissionsGranted()
                        }
                    )
                }

                if (!showPermissionDialog || hasCoreAudioPermission) {
                    content()
                }
            }
        }
    }
}