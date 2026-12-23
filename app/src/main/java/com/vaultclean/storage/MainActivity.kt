package com.vaultclean.storage

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.Coil
import coil.ImageLoader
import coil.decode.VideoFrameDecoder
import com.vaultclean.storage.ui.components.PermissionOnboardingScreen
import com.vaultclean.storage.ui.navigation.VaultCleanApp
import com.vaultclean.storage.ui.theme.VaultCleanTheme
import com.vaultclean.storage.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Configure Coil with VideoFrameDecoder for video thumbnails
        val imageLoader = ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .crossfade(true)
            .build()
        Coil.setImageLoader(imageLoader)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            var hasPermission by remember { mutableStateOf(hasMediaPermissions()) }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                hasPermission = hasMediaPermissions()
                if (hasPermission) {
                    viewModel.refreshAllMedia()
                }
            }

            val deleteIntentLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartIntentSenderForResult()
            ) { result ->
                viewModel.onDeletionResult(result.resultCode == Activity.RESULT_OK)
            }

            LaunchedEffect(hasPermission) {
                if (hasPermission) {
                    viewModel.refreshAllMedia()
                }
            }

            LaunchedEffect(Unit) {
                viewModel.pendingDeleteIntent.collect { pendingIntent ->
                    val request = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                    deleteIntentLauncher.launch(request)
                }
            }

            VaultCleanTheme(
                themeMode = settings.themeMode,
                accentTheme = settings.accentTheme
            ) {
                if (!hasPermission) {
                    PermissionOnboardingScreen(
                        onGrantMediaPermissions = {
                            permissionLauncher.launch(requiredMediaPermissions())
                        },
                        onOpenAllFilesAccess = { openAllFilesAccessSettings() }
                    )
                } else {
                    VaultCleanApp(
                        viewModel = viewModel,
                        onOpenAllFilesAccess = { openAllFilesAccessSettings() }
                    )
                }
            }
        }
    }

    private fun requiredMediaPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private fun hasMediaPermissions(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()) {
            return true
        }
        return requiredMediaPermissions().any { perm ->
            ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun openAllFilesAccessSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }.onFailure {
                startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
        }
    }
}
