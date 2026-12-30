package com.glasslab

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

/** 材质参数：100 = 默认值，0 = 关掉该效果 */
data class GlassParams(
    val blur: Int = 0,            // 0..100 模糊度
    val opacity: Int = 81,        // 0..100 背景不透明度
    val refraction: Int = 133,    // 0..200 折射强度
    val thickness: Int = 120,     // 0..200 玻璃厚度（折射带宽）
    val highlight: Int = 100,     // 0..200 边缘高光
    val dispersion: Boolean = false,
    val refractContent: Boolean = false,
) {
    fun centerAmount(): Float = 0.10f + 0.25f * refraction / 200f
    fun refractionPx(minSide: Float): Float = minSide * (refraction / 100f) * 0.52f
    fun bandPx(minSide: Float): Float = minSide * (0.16f + 0.24f * thickness / 200f)
    fun blurPx(density: Float): Float = blur * 0.22f * density
    fun tintTop(): Float = opacity / 100f * 0.30f
    fun tintBottom(): Float = opacity / 100f * 0.10f
    fun rimAlpha(): Float = (0.85f * highlight / 100f).coerceAtMost(1f)
    fun specAlpha(): Float = (0.42f * highlight / 100f).coerceAtMost(1f)

    fun translucencyPosition(): Int =
        (((blur / 100f + opacity / 100f) / 2f) * 100f).roundToInt().coerceIn(0, 100)

    fun withTranslucency(pos: Int): GlassParams {
        val t = (pos / 50f) * 0.5f
        return copy(
            blur = (blur * t).roundToInt().coerceIn(0, 100),
            opacity = (opacity * (0.35f + 0.65f * t)).roundToInt().coerceIn(0, 100),
        )
    }
}

/** 皮肤：只改配色 / 圆角 / 字体观感，与引擎解耦 */
enum class Skin(val title: String, val accent: Long, val radius: Int) {
    ColorOS("ColorOS 凝光", 0xFF0A59F7L, 26),
    HyperOS("HyperOS", 0xFFFF6900L, 20),
    Ios("iOS 26", 0xFF007AFFL, 22),
    Nothing("Nothing", 0xFFD71921L, 16),
    Material("Material You", 0xFF6750A4L, 28);

    val accentColor: Color get() = Color(accent)
}

/** 材质引擎：玻璃用哪种渲染方式 */
enum class Engine(val title: String) {
    Liquid("Liquid Glass"),
    Hyper("Hyper Glass"),
    Soft("柔光玻璃"),
    BlurOnly("纯模糊"),
    Solid("纯色"),
}

/** 材质表面：每处玻璃可独立覆盖参数 */
enum class Surface(val title: String) {
    Global("全局"),
    NavBar("底栏"),
    Mini("迷你条"),
    Search("搜索按钮"),
    TopBar("顶栏"),
    Card("卡片"),
    Floating("悬浮条"),
    Menu("菜单"),
    Dialog("对话框"),
}

val LocalSkin = compositionLocalOf { Skin.ColorOS }

class GlassLabState {
    var skin by mutableStateOf(Skin.ColorOS)
    var engine by mutableStateOf(Engine.Liquid)
    var target by mutableStateOf(Surface.Global)
    var advanced by mutableStateOf(false)
    var global by mutableStateOf(GlassParams())
    private val overrides = mutableStateMapOf<Surface, GlassParams>()

    fun params(s: Surface): GlassParams =
        if (s == Surface.Global) global else overrides[s] ?: global

    fun current(): GlassParams = params(target)

    fun set(p: GlassParams) {
        if (target == Surface.Global) global = p else overrides[target] = p
    }

    fun resetTarget() {
        if (target == Surface.Global) global = GlassParams() else overrides.remove(target)
    }

    fun isOverridden(s: Surface): Boolean = s != Surface.Global && overrides.containsKey(s)
}
