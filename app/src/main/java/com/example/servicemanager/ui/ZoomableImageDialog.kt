package com.example.servicemanager.ui

import android.view.WindowManager
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import coil.compose.AsyncImage

@Composable
fun ZoomableImageDialog(
    imageUris: List<String>,
    initialIndex: Int = 0,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { imageUris.size })
    val view = LocalView.current

    // Применяем настройки к окну диалога, чтобы сделать его действительно полноэкранным
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window
        window?.let {
            it.setFlags(
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            )
            it.navigationBarColor = android.graphics.Color.TRANSPARENT
            it.statusBarColor = android.graphics.Color.TRANSPARENT
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black
        ) {
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1
                ) { pageIndex ->
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val maxWidth = constraints.maxWidth.toFloat()
                        val maxHeight = constraints.maxHeight.toFloat()

                        var scale by remember { mutableFloatStateOf(1f) }
                        var offset by remember { mutableStateOf(Offset.Zero) }

                        LaunchedEffect(pagerState.currentPage) {
                            if (pagerState.currentPage != pageIndex) {
                                scale = 1f
                                offset = Offset.Zero
                            }
                        }

                        AsyncImage(
                            model = imageUris[pageIndex],
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            if (scale > 1f) {
                                                scale = 1f
                                                offset = Offset.Zero
                                            } else {
                                                scale = 3f
                                            }
                                        }
                                    )
                                }
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        do {
                                            val event = awaitPointerEvent()
                                            val zoomChange = event.calculateZoom()
                                            val panChange = event.calculatePan()

                                            val isMultiTouch = event.changes.size > 1
                                            val isZoomed = scale > 1.01f

                                            if (isMultiTouch || isZoomed) {
                                                if (isMultiTouch || (isZoomed && event.changes.size == 1)) {
                                                    event.changes.forEach { it.consume() }

                                                    val newScale = (scale * zoomChange).coerceIn(1f, 5f)

                                                    if (newScale > 1.01f) {
                                                        val extraWidth = (newScale - 1) * maxWidth
                                                        val extraHeight = (newScale - 1) * maxHeight
                                                        val maxX = extraWidth / 2
                                                        val maxY = extraHeight / 2

                                                        scale = newScale
                                                        offset = Offset(
                                                            x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                                            y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                                                        )
                                                    } else {
                                                        scale = 1f
                                                        offset = Offset.Zero
                                                    }
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })

                                        if (scale <= 1.01f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        }
                                    }
                                }
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offset.x
                                    translationY = offset.y
                                },
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                // Индикатор страниц - поднят на 120.dp
                if (imageUris.size > 1) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${imageUris.size}",
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 120.dp),
                        fontSize = 16.sp
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 40.dp, end = 20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}
