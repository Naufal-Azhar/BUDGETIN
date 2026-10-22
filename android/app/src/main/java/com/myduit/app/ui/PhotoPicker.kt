package com.myduit.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable

/**
 * Photo picker using the system Photo Picker (no CAMERA permission needed).
 * Returns selected Uri via callback.
 */
@Composable
fun rememberPhotoPicker(onPicked: (android.net.Uri?) -> Unit) =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        onPicked(uri)
    }

/** Convenience: build an image-only request for PickVisualMedia. */
fun imageOnlyRequest(): PickVisualMediaRequest =
    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
