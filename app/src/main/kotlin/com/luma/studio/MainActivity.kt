package com.luma.studio

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luma.studio.di.AppGraph
import com.luma.studio.ui.screens.EditorScreen
import com.luma.studio.ui.screens.ImportScreen
import com.luma.studio.ui.theme.LumaTheme
import com.luma.studio.viewmodel.EditorViewModel

/**
 * Single-activity Compose host.
 *
 * Uses the Android Photo Picker (no READ_EXTERNAL_STORAGE needed on Android 13+)
 * and only asks for legacy storage permission on Android 9 and below, where
 * writing to the public Pictures directory requires it.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: EditorViewModel by viewModels { AppGraph.editorViewModelFactory() }
    private lateinit var pickPhoto: ActivityResultLauncher<PickVisualMediaRequest>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestLegacyStoragePermissionIfNeeded()

        // Android Photo Picker: scoped, no broad gallery permission required.
        pickPhoto = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) viewModel.import(uri)
        }

        setContent {
            LumaTheme {
                Box(Modifier.fillMaxSize().systemBarsPadding()) {
                    LumaApp(viewModel = viewModel, onPickPhoto = ::launchPicker)
                }
            }
        }
    }

    private fun launchPicker() {
        pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    private fun requestLegacyStoragePermissionIfNeeded() {
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) return
        val permission = Manifest.permission.WRITE_EXTERNAL_STORAGE
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) return
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* export reports errors */ }
            .launch(permission)
    }
}

@Composable
private fun LumaApp(viewModel: EditorViewModel, onPickPhoto: () -> Unit) {
    val state by viewModel.ui.collectAsStateWithLifecycle()

    if (state.hasPhoto) {
        EditorScreen(viewModel = viewModel, onPickPhoto = onPickPhoto)
    } else {
        ImportScreen(onPickPhoto = onPickPhoto, isImporting = state.isImporting)
    }
}
