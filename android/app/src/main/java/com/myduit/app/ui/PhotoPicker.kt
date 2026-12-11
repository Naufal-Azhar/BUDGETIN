package com.myduit.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.myduit.app.data.PhotoStore
import com.myduit.app.ui.components.IconBadge
import kotlinx.coroutines.CancellationException
import java.io.File

data class ImageSourcePicker(
    val openCamera: () -> Unit,
    val openGallery: () -> Unit
)

private data class CameraTarget(val uri: Uri, val file: File)

/**
 * Returns a picker that can either open the system Photo Picker or the
 * device camera. Camera output is exposed through a FileProvider cache URI so
 * it can be previewed and copied into app-private storage like gallery photos.
 */
@Composable
fun rememberImageSourcePicker(
    onPicked: (Uri?) -> Unit,
    onError: (String) -> Unit = {}
): ImageSourcePicker {
    val ctx = LocalContext.current
    val currentOnPicked by rememberUpdatedState(onPicked)
    val currentOnError by rememberUpdatedState(onError)
    var pendingCameraUri by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraFile by rememberSaveable { mutableStateOf<String?>(null) }
    var captured by remember { mutableStateOf<File?>(null) }

    DisposableEffect(Unit) {
        onDispose { captured?.delete() }
    }

    fun cleanupPendingCamera() {
        pendingCameraFile?.let { runCatching { File(it).delete() } }
        pendingCameraUri = null
        pendingCameraFile = null
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            captured?.delete()
            captured = null
        }
        currentOnPicked(uri)
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = pendingCameraUri?.let(Uri::parse)
        if (success && uri != null) {
            captured?.delete()
            captured = pendingCameraFile?.let(::File)
            currentOnPicked(uri)
        } else {
            cleanupPendingCamera()
            currentOnPicked(null)
        }
        pendingCameraUri = null
        pendingCameraFile = null
    }

    fun openGallery() {
        gallery.launch(imageOnlyRequest())
    }

    fun openCamera() {
        val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        if (ctx.packageManager.resolveActivity(cameraIntent, 0) == null) {
            currentOnError("Tidak ada aplikasi kamera di perangkat ini")
            return
        }
        val target = runCatching { createCameraTarget(ctx) }.getOrElse { e ->
            currentOnError(e.message ?: "Tidak bisa menyiapkan kamera")
            return
        }
        pendingCameraUri = target.uri.toString()
        pendingCameraFile = target.file.absolutePath
        runCatching { camera.launch(target.uri) }.onFailure { e ->
            cleanupPendingCamera()
            currentOnError(e.message ?: "Tidak bisa membuka kamera")
        }
    }

    return ImageSourcePicker(
        openCamera = { openCamera() },
        openGallery = { openGallery() }
    )
}

@Composable
internal fun storedPhotoModel(path: String?): ByteArray? {
    val ctx = LocalContext.current
    val photo by produceState<ByteArray?>(null, path, ctx) {
        value = null
        if (path != null) {
            try {
                value = PhotoStore.load(ctx, path)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The edit action stays available so a missing or damaged photo can be replaced.
            }
        }
    }
    return photo
}

private fun createCameraTarget(ctx: Context): CameraTarget {
    val dir = File(ctx.cacheDir, "camera")
    if (!dir.isDirectory && !dir.mkdirs()) {
        throw IllegalStateException("Tidak bisa membuat folder kamera")
    }
    val file = File.createTempFile("capture_", ".jpg", dir)
    val uri = FileProvider.getUriForFile(
        ctx,
        "${ctx.packageName}.fileprovider",
        file
    )
    return CameraTarget(uri, file)
}

/** Convenience: build an image-only request for PickVisualMedia. */
fun imageOnlyRequest(): PickVisualMediaRequest =
    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)

@Composable
fun ImageSourceDialog(
    title: String,
    onDismiss: () -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = Ink,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column {
                SourceOption(
                    icon = Icons.Filled.PhotoCamera,
                    title = "Kamera",
                    subtitle = "Ambil foto sekarang",
                    onClick = onCamera
                )
                Spacer(Modifier.height(Space.sm))
                SourceOption(
                    icon = Icons.Filled.PhotoLibrary,
                    title = "Galeri",
                    subtitle = "Pilih foto yang sudah ada",
                    onClick = onGallery
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = MaterialTheme.colorScheme.secondary)
            }
        }
    )
}

@Composable
private fun SourceOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(Space.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon, MaterialTheme.colorScheme.secondary, size = 42.dp)
        Spacer(Modifier.width(Space.md))
        Column {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = Ink,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Muted
            )
        }
        Spacer(Modifier.weight(1f))
    }
}
