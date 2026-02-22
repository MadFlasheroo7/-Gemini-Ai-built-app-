package com.example.aicustomtheme

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.hypot

sealed class AppBackground(val dominantColor: Color) {
    data class SolidColor(val color: Long) : AppBackground(Color(color))

    // For gradients, we use the start color as the dominant transition color
    data class Gradient(val startColor: Long, val endColor: Long) : AppBackground(Color(startColor))

    // For the shader, we pick a color that matches its general vibe to bleed out
    object ShaderCanvas : AppBackground(Color(0xFF00FFCC))
}

@Composable
fun RootBackground(
    background: AppBackground,
    content: @Composable () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when (background) {
            is AppBackground.SolidColor -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(background.color))
                )
            }

            is AppBackground.Gradient -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(background.startColor), Color(background.endColor))
                            )
                        )
                )
            }

            is AppBackground.ShaderCanvas -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val shader = remember {
                        RuntimeShader(
                            """
                            uniform float2 resolution;
                            half4 main(float2 fragCoord) {
                                float2 uv = fragCoord / resolution;
                                return half4(uv.x, uv.y, 0.5, 1.0);
                            }
                            """.trimIndent()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                shader.setFloatUniform("resolution", size.width, size.height)
                                drawRect(brush = androidx.compose.ui.graphics.ShaderBrush(shader))
                            }
                    )
                } else {
                    // Fallback for older devices
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.DarkGray)
                    )
                }
            }
        }

        // Main App Content sits on top of the background
        content()
    }
}

// The AGSL Water Ripple Shader
private const val RIPPLE_TRANSITION_SHADER = """
    uniform float2 resolution;
    uniform float progress;
    uniform float2 center;
    uniform shader image; // Automatically bound by createRuntimeShaderEffect

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / resolution;
        float2 centerUv = center / resolution;
        
        // Correct aspect ratio so the droplet remains a perfect circle
        float aspect = resolution.x / resolution.y;
        float2 aspectUv = float2(uv.x * aspect, uv.y);
        float2 aspectCenter = float2(centerUv.x * aspect, centerUv.y);
        
        float dist = distance(aspectUv, aspectCenter);
        
        // Max radius to cover the screen corners
        float maxRadius = length(float2(aspect, 1.0));
        float currentRadius = maxRadius * progress;
        
        // Anti-aliased mask edge to reveal the previous background underneath
        float edgeAlpha = 1.0 - smoothstep(currentRadius - 0.01, currentRadius, dist);
        if (edgeAlpha <= 0.0) return half4(0.0); 
        
        // Water Ripple Math (Sine wave combined with exponential decay)
        float edgeDist = currentRadius - dist;
        float ripple = sin(edgeDist * 50.0) * exp(-edgeDist * 8.0);
        float intensity = 0.12 * (1.0 - progress); // Wave calms down as it expands
        
        // Apply displacement to the pixels
        float2 dir = normalize(aspectUv - aspectCenter);
        float2 distortedFrag = fragCoord + (dir * ripple * intensity * resolution);
        
        // Fetch the distorted pixel from the Compose content
        half4 color = image.eval(distortedFrag);
        
        // Premultiply the alpha for clean edges
        return half4(color.rgb * edgeAlpha, color.a * edgeAlpha);
    }
"""

@Composable
fun AnimatedRootBackground(
    targetBackground: AppBackground,
    content: @Composable () -> Unit
) {
    // Track the old and new states
    var previousBackground by remember { mutableStateOf(targetBackground) }
    var currentBackground by remember { mutableStateOf(targetBackground) }

    // 0f = showing previous, 1f = showing current
    val transitionProgress = remember { Animatable(1f) }
    val isTiramisu = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
// Cache the shader instance so we don't recompile it on every recomposition
    val rippleShader = remember {
        if (isTiramisu) RuntimeShader(RIPPLE_TRANSITION_SHADER) else null
    }
    // Trigger the smart animation whenever the requested background changes
    LaunchedEffect(targetBackground) {
        if (targetBackground != currentBackground) {
            previousBackground = currentBackground
            currentBackground = targetBackground

            // Snap to 0 and animate to 1
            transitionProgress.snapTo(0f)
            transitionProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 9000,
                    easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f) // Smooth, organic liquid ease
                )
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Draw the OLD background at the very bottom
        if (transitionProgress.value < 1f) {
            StaticBackgroundRenderer(background = previousBackground)
        }

        // 2. Draw the NEW background on top, masked by an expanding circle that drags the OLD color
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isTiramisu) {
                        Modifier.graphicsLayer {
                            val progress = transitionProgress.value
                            if (progress in 0.001f..0.999f) {
                                rippleShader?.let { shader ->
                                    shader.setFloatUniform("resolution", size.width, size.height)
                                    shader.setFloatUniform("progress", progress)
                                    shader.setFloatUniform("center", size.width / 2f, size.height / 2f)

                                    // This pipes the entire Compose Box into the 'image' uniform
                                    renderEffect = android.graphics.RenderEffect.createRuntimeShaderEffect(
                                        shader, "image"
                                    ).asComposeRenderEffect()
                                    clip = true
                                }
                            }
                        }
                    } else {
                        // Fallback for API < 33 (Keeps our previous smooth clip path logic)
                        Modifier.drawWithCache {
                            val progress = transitionProgress.value
                            val centerX = size.width / 2f
                            val centerY = size.height / 2f
                            val maxRadius = hypot(centerX, centerY)
                            val currentRadius = maxRadius * progress

                            val clipPath = Path().apply {
                                addOval(
                                    Rect(
                                        left = centerX - currentRadius,
                                        top = centerY - currentRadius,
                                        right = centerX + currentRadius,
                                        bottom = centerY + currentRadius
                                    )
                                )
                            }

                            onDrawWithContent {
                                if (progress == 1f) {
                                    drawContent()
                                } else if (progress > 0f) {
                                    clipPath(clipPath) { this@onDrawWithContent.drawContent() }
                                    val bleedAlpha = 1f - progress
                                    drawCircle(
                                        color = previousBackground.dominantColor.copy(alpha = bleedAlpha),
                                        radius = currentRadius,
                                        center = center,
                                        style = Stroke(width = 150f * bleedAlpha)
                                    )
                                }
                            }
                        }
                    }
                )
//                .drawWithCache {
//                    val progress = transitionProgress.value
//
//                    val centerX = size.width / 2f
//                    val centerY = size.height / 2f
//
//                    // Calculate the maximum radius needed to cover the whole screen
//                    val maxRadius = hypot(centerX, centerY)
//                    val currentRadius = maxRadius * progress
//
//                    // 2. Use our calculated centerX and centerY for the Path
//                    val clipPath = Path().apply {
//                        addOval(
//                            Rect(
//                                left = centerX - currentRadius,
//                                top = centerY - currentRadius,
//                                right = centerX + currentRadius,
//                                bottom = centerY + currentRadius
//                            )
//                        )
//                    }
//
//                    onDrawWithContent {
//                        if (progress == 1f) {
//                            // Animation finished, just draw the new background normally
//                            drawContent()
//                        } else if (progress > 0f) {
//                            // Clip the new background so it only renders inside the expanding circle
//                            clipPath(clipPath) {
//                                this@onDrawWithContent.drawContent()
//                            }
//
//                            // The "Smart Morph": Draw a fading stroke at the expanding edge
//                            // using the DOMINANT COLOR of the previous background.
//                            // This creates the illusion that the old background is bleeding into the new one.
//                            val bleedAlpha = 1f - progress
//                            val bleedStrokeWidth = 150f * bleedAlpha // Thick edge that thins out
//
//                            drawCircle(
//                                color = previousBackground.dominantColor.copy(alpha = bleedAlpha),
//                                radius = currentRadius,
//                                center = center,
//                                style = Stroke(width = bleedStrokeWidth)
//                            )
//                        }
//                    }
//                }
        ) {
            StaticBackgroundRenderer(background = currentBackground)
        }

        // 3. Render the actual app content (buttons, text, etc.) above all backgrounds
        content()
    }
}

// Extracted the static rendering logic to keep the animation modifier clean
@Composable
private fun StaticBackgroundRenderer(background: AppBackground) {
    when (background) {
        is AppBackground.SolidColor -> {
            Box(modifier = Modifier
                .fillMaxSize()
                .background(Color(background.color)))
        }

        is AppBackground.Gradient -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(background.startColor), Color(background.endColor))
                        )
                    )
            )
        }

        is AppBackground.ShaderCanvas -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val shader = remember {
                    RuntimeShader(
                        """
                        uniform float2 resolution;
                        half4 main(float2 fragCoord) {
                            float2 uv = fragCoord / resolution;
                            // A simple plasma/wave effect to make the shader look dynamic
                            float c = sin(uv.x * 160.0) + cos(uv.y * 10.0);
                            return half4(uv.x, uv.y, c * 0.5 + 0.5, 1.0);
                        }
                        """.trimIndent()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            shader.setFloatUniform("resolution", size.width, size.height)
                            drawRect(brush = ShaderBrush(shader))
                        }
                )
            } else {
                Box(modifier = Modifier
                    .fillMaxSize()
                    .background(background.dominantColor))
            }
        }
    }
}