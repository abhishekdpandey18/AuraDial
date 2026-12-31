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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.core.domain.MediaFramingConfig
import com.example.core.domain.MediaScaleMode
import com.example.core.domain.VideoAudioMode
import com.example.core.ui.OneDialMotion
import kotlinx.coroutines.delay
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
    lowRamVideoFallback: com.example.core.domain.LowRamVideoFallbackMode = com.example.core.domain.LowRamVideoFallbackMode.AUTO,
    framing: MediaFramingConfig = MediaFramingConfig.DEFAULT,
    modifier: Modifier = Modifier
) {
    val fallbackFromVideo = when (lowRamVideoFallback) {
        com.example.core.domain.LowRamVideoFallbackMode.AUTO -> isLowRamDevice
        com.example.core.domain.LowRamVideoFallbackMode.ALWAYS -> true
        com.example.core.domain.LowRamVideoFallbackMode.OFF -> false
    }
    val effectiveBlur = if (isLowRamDevice || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) 0.dp else blurDp.dp
    val mediaExists = remember(mediaPath) { !mediaPath.isNullOrBlank() && File(mediaPath).exists() }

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

    val colorFilter = remember(framing.brightnessPercent, framing.contrastPercent, framing.saturationPercent) {
        buildFramingColorFilter(
            brightnessPercent = framing.brightnessPercent,
            contrastPercent = framing.contrastPercent,
            saturationPercent = framing.saturationPercent
        )
    }
    val contentScale = remember(framing.scaleMode) {
        computeImageContentScale(framing.scaleMode)
    }
    val transformModifier = Modifier.graphicsLayer {
        val zoom = framing.zoomScale()
        val flip = if (framing.mirror) -1f else 1f
        scaleX = zoom * flip
        scaleY = zoom
        rotationZ = framing.sanitizedRotation().toFloat()
        translationX = framing.normalizedPanX() * size.width * 0.45f
        translationY = framing.normalizedPanY() * size.height * 0.45f
    }

    Box(modifier = modifier.fillMaxSize().clipToBounds()) {
        when {
            backgroundType == CallBackgroundType.VIDEO && isVideo && mediaExists && !fallbackFromVideo -> {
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
                    CallVideoBackground(
                        videoPath = mediaPath.orEmpty(),
                        audioEnabled = videoAudioEnabled,
                        framing = framing,
                        onPrepared = { videoPrepared = true },
                        modifier = Modifier
                            .fillMaxSize()
                            .then(transformModifier)
                            .graphicsLayer { alpha = videoAlpha }
                            .then(if (effectiveBlur > 0.dp) Modifier.blur(effectiveBlur) else Modifier)
                    )
                }
                // Lightweight brightness tint overlay for SurfaceView video since VideoView skips Compose ColorFilter.
                val bright = framing.brightnessPercent
                if (bright != 0) {
                    val overlayColor = if (bright > 0) Color.White else Color.Black
                    val overlayAlpha = (kotlin.math.abs(bright) / 100f).coerceIn(0f, 0.5f)
                    Box(modifier = Modifier.fillMaxSize().background(overlayColor.copy(alpha = overlayAlpha)))
                }
            }
            (backgroundType == CallBackgroundType.IMAGE || (backgroundType == CallBackgroundType.VIDEO && mediaExists)) && mediaExists -> {
                val context = LocalContext.current
                val imageRequest = remember(mediaPath) {
                    ImageRequest.Builder(context)
                        .data(File(mediaPath.orEmpty()))
                        .crossfade(false)
                        .build()
                }
                // Fit mode renders a soft blurred backdrop behind letterboxed media for One UI polish.
                if (framing.scaleMode == MediaScaleMode.FIT) {
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (!isLowRamDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Modifier.blur(20.dp)
                                } else {
                                    Modifier
                                }
                            )
                    )
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
                }
                AsyncImage(
                    model = imageRequest,
                    contentDescription = null,
                    contentScale = contentScale,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(transformModifier)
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

fun computeImageContentScale(scaleMode: MediaScaleMode): ContentScale = when (scaleMode) {
    MediaScaleMode.FILL -> ContentScale.Crop
    MediaScaleMode.FIT -> ContentScale.Fit
    MediaScaleMode.ZOOM -> ContentScale.Crop
    MediaScaleMode.STRETCH -> ContentScale.FillBounds
}

fun computeVideoVolume(audioEnabled: Boolean, mode: VideoAudioMode): Float {
    if (!audioEnabled) return 0f
    return when (mode) {
        VideoAudioMode.MUTE -> 0f
        VideoAudioMode.SOFT -> 0.30f
        VideoAudioMode.FULL -> 1.0f
    }
}

/**
 * Pure ColorMatrix calculation combining saturation, contrast, and brightness adjustments.
 */
fun computeFramingColorMatrixValues(
    brightnessPercent: Int,
    contrastPercent: Int,
    saturationPercent: Int
): FloatArray? {
    val b = brightnessPercent.coerceIn(-50, 50)
    val c = contrastPercent.coerceIn(50, 150)
    val s = saturationPercent.coerceIn(0, 200)
    if (b == 0 && c == 100 && s == 100) return null

    val sat = s / 100f
    val contrast = c / 100f
    val brightnessOffset = (b / 100f) * 255f
    val contrastTranslate = (-0.5f * contrast + 0.5f) * 255f + brightnessOffset

    val invSat = 1f - sat
    val rLum = 0.213f * invSat
    val gLum = 0.715f * invSat
    val bLum = 0.072f * invSat

    return floatArrayOf(
        (rLum + sat) * contrast, gLum * contrast, bLum * contrast, 0f, contrastTranslate,
        rLum * contrast, (gLum + sat) * contrast, bLum * contrast, 0f, contrastTranslate,
        rLum * contrast, gLum * contrast, (bLum + sat) * contrast, 0f, contrastTranslate,
        0f, 0f, 0f, 1f, 0f
    )
}

fun buildFramingColorFilter(
    brightnessPercent: Int,
    contrastPercent: Int,
    saturationPercent: Int
): ColorFilter? {
    val values = computeFramingColorMatrixValues(brightnessPercent, contrastPercent, saturationPercent)
        ?: return null
    return ColorFilter.colorMatrix(ColorMatrix(values))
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
        drawRect(brush = ShaderBrush(shader))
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
 * Lightweight lifecycle-aware looping VideoView wrapper with framing, playback speed, audio mode,
 * and optional start/end loop trimming.
 */
@Composable
private fun CallVideoBackground(
    videoPath: String,
    audioEnabled: Boolean,
    framing: MediaFramingConfig,
    onPrepared: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var videoViewRef by remember(videoPath) { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember(videoPath) { mutableStateOf<MediaPlayer?>(null) }
    var isPrepared by remember(videoPath) { mutableStateOf(false) }
    var lastAppliedSpeed by remember(videoPath) { mutableStateOf<Float?>(null) }
    var durationMs by remember(videoPath) { mutableStateOf(0) }

    val startPct = framing.loopStartPercent.coerceIn(0, 90)
    val endPct = framing.loopEndPercent.coerceIn(startPct + 5, 100)
    val needsLoopTrim = startPct > 0 || endPct < 100

    LaunchedEffect(videoPath, durationMs, startPct, endPct, needsLoopTrim) {
        if (!needsLoopTrim || durationMs <= 0) return@LaunchedEffect
        val startMs = (durationMs * startPct) / 100
        val endMs = (durationMs * endPct) / 100
        if (startMs >= endMs) return@LaunchedEffect
        while (true) {
            delay(200L)
            val view = videoViewRef ?: continue
            runCatching {
                if (isPrepared && view.isPlaying && view.currentPosition >= endMs) {
                    view.seekTo(startMs)
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, videoPath) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> runCatching {
                    if (isPrepared) videoViewRef?.pause()
                }
                Lifecycle.Event.ON_RESUME -> runCatching {
                    if (isPrepared) videoViewRef?.start()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            isPrepared = false
            lastAppliedSpeed = null
            runCatching {
                videoViewRef?.stopPlayback()
                mediaPlayerRef = null
                videoViewRef = null
            }
        }
    }

    key(videoPath) {
        AndroidView(
            modifier = modifier,
            factory = { context ->
                VideoView(context).apply {
                    setVideoURI(Uri.fromFile(File(videoPath)))
                    setOnPreparedListener { mp ->
                        mediaPlayerRef = mp
                        isPrepared = true
                        durationMs = mp.duration.coerceAtLeast(0)
                        mp.isLooping = true
                        val speed = framing.playbackSpeed.coerceIn(0.5f, 1.5f)
                        applyVideoParams(
                            mp = mp,
                            audioEnabled = audioEnabled,
                            framing = framing,
                            updateSpeed = true,
                            preservePauseState = false
                        )
                        lastAppliedSpeed = speed
                        if (startPct > 0 && durationMs > 0) {
                            runCatching { mp.seekTo((durationMs * startPct) / 100) }
                        }
                        start()
                        onPrepared()
                    }
                    setOnErrorListener { _, _, _ ->
                        isPrepared = false
                        mediaPlayerRef = null
                        true
                    }
                    videoViewRef = this
                }
            },
            update = { view ->
                videoViewRef = view
                val mp = mediaPlayerRef
                if (isPrepared && mp != null) {
                    val targetSpeed = framing.playbackSpeed.coerceIn(0.5f, 1.5f)
                    val speedChanged = lastAppliedSpeed != targetSpeed
                    applyVideoParams(
                        mp = mp,
                        audioEnabled = audioEnabled,
                        framing = framing,
                        updateSpeed = speedChanged,
                        preservePauseState = true
                    )
                    if (speedChanged) {
                        lastAppliedSpeed = targetSpeed
                    }
                }
            }
        )
    }
}

private fun applyVideoParams(
    mp: MediaPlayer,
    audioEnabled: Boolean,
    framing: MediaFramingConfig,
    updateSpeed: Boolean,
    preservePauseState: Boolean
) {
    runCatching {
        val vol = computeVideoVolume(audioEnabled, framing.videoAudioMode)
        mp.setVolume(vol, vol)
        val scaling = when (framing.scaleMode) {
            MediaScaleMode.FIT -> MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT
            else -> MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
        }
        mp.setVideoScalingMode(scaling)
        if (updateSpeed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val wasPlaying = mp.isPlaying
            if (!preservePauseState || wasPlaying) {
                val speed = framing.playbackSpeed.coerceIn(0.5f, 1.5f)
                mp.playbackParams = mp.playbackParams.setSpeed(speed)
            }
        }
    }
}
