package com.taka.encfilereader.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import net.engawapg.lib.zoomable.ScrollGesturePropagation
import net.engawapg.lib.zoomable.rememberZoomState
import net.engawapg.lib.zoomable.zoomable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Content(
    manifestIndex: Int,
    fileIndex: Int,
    contentIndex: Int,
    imageData: ByteArray,
    onTap: () -> Unit
){
    if (imageData.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.padding(16.dp))
        }
    } else {
        val zoomState = rememberZoomState()
        val context = LocalContext.current
        val imageRequest = remember(imageData, manifestIndex, fileIndex, contentIndex) {
            ImageRequest.Builder(context)
                .data(imageData)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.DISABLED)
                .memoryCacheKey("content_${manifestIndex}_${fileIndex}_${contentIndex}")
                .crossfade(true)
                .build()
        }

        SubcomposeAsyncImage(
            model = imageRequest,
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .zoomable(
                    zoomState = zoomState,
                    enableOneFingerZoom = false,
                    scrollGesturePropagation = ScrollGesturePropagation.NotZoomed,
                    onDoubleTap = {}
                )
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onTap() }
                    )
                },
            contentScale = ContentScale.Fit,
            error = {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "エラー",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            },
            loading = {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                }
            }
        )
    }
}