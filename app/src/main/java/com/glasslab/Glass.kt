package com.glasslab

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/** 根布局的尺寸与在窗口中的位置：玻璃内部复制背景时用来对齐 */
class RootInfo {
    var size by mutableStateOf(IntSize.Zero)
    var pos by mutableStateOf(Offset.Zero)
}

val LocalRootInfo = compositionLocalOf { RootInfo() }

/**
 * 给一层内容挂上玻璃采样效果：
 * - lens=true：AGSL 折射着色器（SDF 法线 + 边缘衰减，可色散）
 * - blur>0：前置高斯模糊
 * API < 33 时降级为纯模糊 / 无效果。
 */
@Composable
fun Modifier.lensEffect(params: GlassParams, radius: Dp, lens: Boolean, blur: Boolean): Modifier {
    val shader = remember { runCatching { RuntimeShader(GLASS_SHADER) }.getOrNull() }
    return graphicsLayer {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@graphicsLayer
        clip = true
        val br = params.blurPx(density)
        if (Build.VERSION.SDK_INT >= 33 && shader != null && lens) {
            val minSide = minOf(w, h)
            val r = radius.toPx().coerceAtMost(minSide / 2f)
            shader.setFloatUniform("csize", w, h)
            shader.setFloatUniform("radius", r)
            shader.setFloatUniform("refraction", params.refractionPx(minSide))
            shader.setFloatUniform("band", params.bandPx(minSide))
            shader.setFloatUniform("centerAmt", params.centerAmount())
            shader.setFloatUniform("dispersion", if (params.dispersion) 1f else 0f)
            val lensFx = RenderEffect.createRuntimeShaderEffect(shader, "content")
            renderEffect = (if (blur && br > 0.1f) {
                RenderEffect.createChainEffect(
                    lensFx,
                    RenderEffect.createBlurEffect(br, br, Shader.TileMode.CLAMP)
                )
            } else lensFx).asComposeRenderEffect()
        } else if (Build.VERSION.SDK_INT >= 31 && blur) {
            renderEffect = if (br > 0.1f) {
                RenderEffect.createBlurEffect(br, br, Shader.TileMode.CLAMP).asComposeRenderEffect()
            } else null
        }
    }
}

/** 引擎对参数的折算（只影响观感，不改用户值） */
private fun effectiveParams(engine: Engine, p: GlassParams): GlassParams = when (engine) {
    Engine.Hyper -> p.copy(blur = (p.blur * 1.6f).toInt().coerceAtMost(100))
    Engine.Soft -> p.copy(blur = (p.blur * 0.45f).toInt(), opacity = (p.opacity * 0.85f).toInt())
    Engine.BlurOnly -> p.copy(refraction = 0)
    Engine.Solid -> p
    Engine.Liquid -> p
}

/**
 * 液态玻璃容器。
 * 结构：折射背景副本 → 染色 → 镜面高光 → 白色边缘环 → 内容（可选一起折射）。
 */
@Composable
fun GlassBox(
    modifier: Modifier = Modifier,
    radius: Dp = 999.dp,
    state: GlassLabState,
    surface: Surface,
    specShift: Float = 0f,
    paramsOverride: GlassParams? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val root = LocalRootInfo.current
    val engine = state.engine
    val raw = paramsOverride ?: state.params(surface)
    val p = effectiveParams(engine, raw)
    var pos by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val shape = RoundedCornerShape(radius)

    Box(
        modifier
            .onGloballyPositioned {
                pos = it.positionInRoot()
                size = it.size
            }
            .clip(shape)
    ) {
        // 0) 纯色引擎：不采样背景
        if (engine == Engine.Solid) {
            Box(
                Modifier.matchParentSize().background(
                    Color(0xFFF4F6FA).copy(alpha = (0.72f + 0.28f * p.opacity / 100f).coerceAtMost(1f))
                )
            )
        } else {
            // 1) 背景副本（折射 / 模糊）
            Box(
                Modifier.matchParentSize().lensEffect(p, radius, lens = engine != Engine.BlurOnly, blur = true)
            ) {
                Canvas(Modifier.matchParentSize()) {
                    translate(root.pos.x - pos.x, root.pos.y - pos.y) {
                        drawScene(root.size.width.toFloat(), root.size.height.toFloat())
                    }
                }
            }

            // 2) 染色
            val topAlpha = when (engine) {
                Engine.Hyper -> (p.opacity / 100f * 0.48f).coerceAtMost(0.8f)
                Engine.Soft -> (p.opacity / 100f * 0.40f).coerceAtMost(0.8f)
                else -> p.tintTop()
            }
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = topAlpha),
                            Color.White.copy(alpha = p.tintBottom())
                        )
                    )
                )
            )

            // 3) 镜面高光
            if (size.width > 0 && size.height > 0) {
                val spec = when (engine) {
                    Engine.Soft -> p.specAlpha() * 1.3f
                    else -> p.specAlpha()
                }
                Box(
                    Modifier.matchParentSize().background(
                        Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = spec.coerceAtMost(1f)), Color.Transparent),
                            center = Offset(size.width * (0.28f + specShift), size.height * 0.12f),
                            radius = size.width * 0.62f
                        )
                    )
                )
            }

            // 4) 边缘环
            Box(
                Modifier.matchParentSize().border(
                    width = 1.5.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = p.rimAlpha()),
                            Color.White.copy(alpha = p.rimAlpha() * 0.55f)
                        )
                    ),
                    shape = shape
                )
            )
        }

        // 5) 内容：开「内容一起折射」时同一套着色器也作用在图标/文字层
        if (raw.refractContent && engine != Engine.Solid) {
            Box(Modifier.matchParentSize().lensEffect(p, radius, lens = engine != Engine.BlurOnly, blur = false), content = content)
        } else {
            Box(Modifier.matchParentSize(), content = content)
        }
    }
}

/** 简单圆角描边工具（悬浮条选中胶囊等） */
fun DrawScope.drawPill(bounds: Size, color: Color, inset: Float = 2f) {
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset),
        size = Size(bounds.width - inset * 2, bounds.height - inset * 2),
        cornerRadius = CornerRadius((bounds.height - inset * 2) / 2f),
        style = Stroke(width = 0f)
    )
}
