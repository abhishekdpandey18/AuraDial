package com.example.feature.incall

import android.graphics.RuntimeShader
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.widget.VideoView
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.domain.CallBackgroundType
import com.example.core.domain.DialerCustomizationState
import com.example.core.ui.OneDialMotion
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

private const val MESH_SHADER_AGSL = """
    uniform float2 iResolution;
    uniform float iTime;
    uniform float3 colorA;
    uniform float3 colorB;
    uniform float3 colorC;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(iResolution, float2(1.0));
        float2 p1 = float2(0.28 + 0.16 * sin(iTime * 0.7), 0.25 + 0.14 * cos(iTime * 0.55));
        float2 p2 = float2(0.72 + 0.15 * cos(iTime * 0.6), 0.62 + 0.18 * sin(iTime * 0.5));
        float2 p3 = float2(0.48 + 0.20 * sin(iTime * 0.45), 0.85 + 0.10 * cos(iTime * 0.65));

        float w1 = exp(-distance(uv, p1) * 2.7);
        float w2 = exp(-distance(uv, p2) * 2.5);
        float w3 = exp(-distance(uv, p3) * 2.9);

        float3 col = mix(colorC, colorA, clamp(w1, 0.0, 1.0));
        col = mix(col, colorB, clamp(w2, 0.0, 1.0));
        col = mix(col, colorA * 0.75 + colorB * 0.35, clamp(w3 * 0.7, 0.0, 1.0));
        return half4(col, 1.0);
    }
"""

@Composable
fun CallBackgroundRenderer(
    backgroundType: CallBackgroundType,
    mediaPath: String?,
    isVideo: Boolean,
    videoAudioEnabled: Boolean,
    gradientPresetIndex: Int,
    dimPercent: Int,
    blurDp: Int,
    vignettePercent: Int = 25,
    autoContrastGuard: Boolean = true,
    isLowRamDevice: Boolean,
    modifier: Modifier = Modifier
) {
    val effectiveBlur = if (isLowRamDevice || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) 0.dp else blurDp.dp
    val mediaExists = remember(mediaPath) { !mediaPath.isNullOrBlank() && File(mediaPath).exists() }

    // Dynamic Contrast Guard: lift scrim dimness automatically to ensure >= 4.5:1 text legibility
    val palette = DialerCustomizationState.BUILT_IN_GRADIENTS
        .getOrElse(gradientPresetIndex) { DialerCustomizationState.BUILT_IN_GRADIENTS.first() }
    val safeDimPercent = remember(backgroundType, dimPercent, autoContrastGuard, palette) {
        computeSafeDimPercent(
            backgroundType = backgroundType,
            requestedDim = dimPercent,
            autoContrastGuard = autoContrastGuard,
            paletteLuminance = maxOf(
                Color(palette[0]).luminance(),
                Color(palette[1]).luminance(),
                Color(palette[2]).luminance()
            )
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            backgroundType == CallBackgroundType.VIDEO && isVideo && mediaExists && !isLowRamDevice -> {
                // Frame-1 static fallback renders instantly while VideoView mounts and prepares post-frame.
                var attachVideo by remember(mediaPath) { mutableStateOf(false) }
                var videoPrepared by remember(mediaPath) { mutableStateOf(false) }
                LaunchedEffect(mediaPath) {
                    withFrameNanos { }
                    attachVideo = true
                }
                val videoAlpha by animateFloatAsState(
                    targetValue = if (videoPrepared) 1f else 0f,
                    animationSpec = OneDialMotion.videoFadeTween(),
                    label = "video_fade_in"
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(palette[0]), Color(palette[2]), Color(0xFF000000))
                            )
                        )
                )
                if (attachVideo) {
                    key(mediaPath) {
                        CallVideoBackground(
                            videoPath = mediaPath.orEmpty(),
                            audioEnabled = videoAudioEnabled,
                            onPrepared = { videoPrepared = true },
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = videoAlpha }
                                .then(if (effectiveBlur > 0.dp) Modifier.blur(effectiveBlur) else Modifier)
                        )
                    }
                }
            }
            (backgroundType == CallBackgroundType.IMAGE || backgroundType == CallBackgroundType.VIDEO) && !isVideo && mediaExists -> {
                val context = LocalContext.current
                AsyncImage(
                    model = remember(mediaPath) {
                        ImageRequest.Builder(context)
                            .data(File(mediaPath.orEmpty()))
                            .crossfade(false)
                            .build()
                    },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (effectiveBlur > 0.dp) Modifier.blur(effectiveBlur) else Modifier)
                )
            }
            backgroundType == CallBackgroundType.DEFAULT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF101318), Color(0xFF07080B), Color(0xFF000000))
                            )
                        )
                )
            }
            else -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !isLowRamDevice) {
                    AgslMeshCallBackground(
                        palette = palette,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    CanvasMeshCallBackground(
                        palette = palette,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Adjustable dim scrim (reinforced by Dynamic Contrast Guard)
        val dimAlpha = (safeDimPercent.coerceIn(0, 80) / 100f)
        if (dimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha))
            )
        }

        // Adjustable radial vignette edge falloff
        val vignetteAlpha = (vignettePercent.coerceIn(0, 80) / 100f)
        if (vignetteAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val radius = size.maxDimension * 0.72f
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Transparent,
                                    Color.Black.copy(alpha = vignetteAlpha)
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.42f),
                                radius = radius.coerceAtLeast(1f)
                            )
                        )
                    }
            )
        }
    }
}

/**
 * Computes a minimum safe dim percentage so foreground white text achieves >= 4.5:1 contrast.
 */
fun computeSafeDimPercent(
    backgroundType: CallBackgroundType,
    requestedDim: Int,
    autoContrastGuard: Boolean,
    paletteLuminance: Float
): Int {
    val clamped = requestedDim.coerceIn(0, 80)
    if (!autoContrastGuard) return clamped
    val minSafe = when (backgroundType) {
        CallBackgroundType.IMAGE, CallBackgroundType.VIDEO -> 34
        CallBackgroundType.GRADIENT -> if (paletteLuminance > 0.22f) 42 else 22
        CallBackgroundType.DEFAULT -> 0
    }
    return maxOf(clamped, minSafe)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AgslMeshCallBackground(
    palette: List<Long>,
    modifier: Modifier = Modifier
) {
    val shader = remember { RuntimeShader(MESH_SHADER_AGSL) }
    val brush = remember(shader) { ShaderBrush(shader) }
    val c0 = Color(palette[0])
    val c1 = Color(palette[1])
    val c2 = Color(palette[2])

    val transition = rememberInfiniteTransition(label = "agsl_mesh")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f * 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "agsl_time"
    )

    Canvas(modifier = modifier) {
        shader.setFloatUniform("iResolution", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
        shader.setFloatUniform("iTime", time)
        shader.setFloatUniform("colorA", c0.red, c0.green, c0.blue)
        shader.setFloatUniform("colorB", c1.red, c1.green, c1.blue)
        shader.setFloatUniform("colorC", c2.red, c2.green, c2.blue)
        drawRect(brush = brush)
    }
}

@Composable
private fun CanvasMeshCallBackground(
    palette: List<Long>,
    modifier: Modifier = Modifier
) {
    val c0 = Color(palette[0])
    val c1 = Color(palette[1])
    val c2 = Color(palette[2])

    val transition = rememberInfiniteTransition(label = "call_gradient_fallback")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gradient_phase"
    )

    Canvas(modifier = modifier) {
        drawRect(color = c2)
        val r = size.maxDimension * 0.65f
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(c0.copy(alpha = 0.92f), Color.Transparent),
                center = Offset(
                    x = size.width * (0.30f + 0.16f * sin(phase)),
                    y = size.height * (0.28f + 0.12f * cos(phase))
                ),
                radius = r
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(c1.copy(alpha = 0.85f), Color.Transparent),
                center = Offset(
                    x = size.width * (0.72f + 0.14f * cos(phase)),
                    y = size.height * (0.64f + 0.14f * sin(phase))
                ),
                radius = r
            )
        )
    }
}

/**
 * Lightweight lifecycle-aware looping VideoView wrapper.
 * Pauses cleanly on ON_PAUSE and stops/releases playback on dispose.
 */
@Composable
private fun CallVideoBackground(
    videoPath: String,
    audioEnabled: Boolean,
    onPrepared: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> runCatching { videoViewRef?.pause() }
                Lifecycle.Event.ON_RESUME -> runCatching { videoViewRef?.start() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                videoViewRef?.stopPlayback()
                mediaPlayerRef = null
                videoViewRef = null
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            VideoView(context).apply {
                setVideoURI(Uri.fromFile(File(videoPath)))
                setOnPreparedListener { mp ->
                    mediaPlayerRef = mp
                    mp.isLooping = true
                    val volume = if (audioEnabled) 1f else 0f
                    mp.setVolume(volume, volume)
                    mp.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                    start()
                    onPrepared()
                }
                setOnErrorListener { _, _, _ -> true }
                videoViewRef = this
            }
        },
        update = { view ->
            videoViewRef = view
            runCatching {
                val vol = if (audioEnabled) 1f else 0f
                mediaPlayerRef?.setVolume(vol, vol)
            }
        }
    )
}
