package com.nkapps.nkmuzik.ui.permission
import androidx.lifecycle.compose.collectAsStateWithLifecycle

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
                text = androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.permission_request_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column {
                Text(
                    text = androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.permission_request_intro),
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
                        text = androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.permission_media_desc),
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
                            text = androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.permission_notifications_desc),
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
                Text(androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.permission_grant), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.later))
            }
        }
    )
}

@Composable
fun PermissionHandler(
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    onPermissionsGranted: () -> Unit = {},
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val isFirstLaunchModeSelected by settingsViewModel.isFirstLaunchModeSelected.collectAsStateWithLifecycle()
    val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()

    var hasCoreAudioPermission by remember { mutableStateOf(hasAudioPermissionGranted(context)) }
    var showPermissionDialog by remember { mutableStateOf(false) }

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

    if (isFirstLaunchModeSelected == false) {
        com.nkapps.nkmuzik.ui.home.components.ProOnboardingDialog(
            currentTheme = themeMode,
            onThemeChanged = { mode ->
                settingsViewModel.setThemeMode(mode)
            },
            onModeSelected = { mode ->
                settingsViewModel.setFirstLaunchModeSelected(mode)
            },
            onComplete = { artists, genres, isOnlineLayoutEnabled ->
                settingsViewModel.saveProPreferences(artists, genres, isOnlineLayoutEnabled)
                if (!hasCoreAudioPermission) {
                    showPermissionDialog = true
                } else {
                    onPermissionsGranted()
                }
            }
        )
    } else if (isFirstLaunchModeSelected == true) {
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
        } else if (hasCoreAudioPermission) {
            content()
        }
    }
}