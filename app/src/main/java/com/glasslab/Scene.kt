package com.glasslab

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas

/**
 * 演示用背景：天空 / 云 / 远山 / 草地 / 黑色竖幅文字 / 人物剪影 / 棋盘格。
 * 全屏与每个玻璃控件的「背景副本」都调用它，所以坐标必须按根尺寸归一化。
 */
fun DrawScope.drawScene(w: Float, h: Float) {
    if (w <= 0f || h <= 0f) return

    // 天空
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF4F9BE8), Color(0xFF8FC4F2), Color(0xFFB9DBF7)),
            startY = 0f, endY = h * 0.66f
        ),
        topLeft = Offset.Zero,
        size = Size(w, h * 0.66f)
    )

    // 太阳光晕
    val sun = Offset(w * 0.78f, h * 0.16f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF6C9).copy(alpha = 0.9f), Color.Transparent),
            center = sun, radius = w * 0.30f
        ),
        radius = w * 0.30f, center = sun
    )

    // 云
    drawOval(Color.White.copy(alpha = 0.55f), Offset(w * 0.08f, h * 0.17f), Size(w * 0.28f, h * 0.05f))
    drawOval(Color.White.copy(alpha = 0.55f), Offset(w * 0.18f, h * 0.145f), Size(w * 0.18f, h * 0.05f))
    drawOval(Color.White.copy(alpha = 0.55f), Offset(w * 0.56f, h * 0.27f), Size(w * 0.32f, h * 0.05f))

    // 远山
    val hills = Path().apply {
        moveTo(0f, h * 0.57f)
        lineTo(w * 0.19f, h * 0.50f)
        lineTo(w * 0.37f, h * 0.56f)
        lineTo(w * 0.58f, h * 0.49f)
        lineTo(w * 0.78f, h * 0.55f)
        lineTo(w, h * 0.50f)
        lineTo(w, h * 0.66f)
        lineTo(0f, h * 0.66f)
        close()
    }
    drawPath(hills, Color(0xFF6F9A5A).copy(alpha = 0.55f))

    // 草地
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF9CC24A), Color(0xFF7DA83A), Color(0xFF3F6A22)),
            startY = h * 0.63f, endY = h
        ),
        topLeft = Offset(0f, h * 0.63f),
        size = Size(w, h * 0.37f)
    )

    // 草地横纹（折射下会明显弯曲）
    val stripePaint = Paint().apply {
        color = android.graphics.Color.argb(89, 47, 90, 26)
        strokeWidth = w * 0.006f
        isAntiAlias = true
    }
    val step = h * 0.035f
    var y = h * 0.68f
    while (y < h) {
        drawContext.canvas.nativeCanvas.drawLine(0f, y, w, y, stripePaint)
        y += step
    }
    // 草地竖向亮线
    val linePaint = Paint().apply {
        color = android.graphics.Color.argb(128, 201, 224, 138)
        strokeWidth = w * 0.004f
        isAntiAlias = true
    }
    listOf(0.13f to 0.10f, 0.33f to 0.36f, 0.58f to 0.55f, 0.80f to 0.84f).forEach { (tx, bx) ->
        drawContext.canvas.nativeCanvas.drawLine(w * tx, h * 0.63f, w * bx, h, linePaint)
    }

    // 黑色竖幅
    drawRect(Color(0xFF141414), Offset(w * 0.667f, 0f), Size(w * 0.167f, h * 0.72f))
    drawRoundRect(
        color = Color(0xFF141414).copy(alpha = 0.85f),
        topLeft = Offset(w * 0.678f, h * 0.74f),
        size = Size(w * 0.144f, h * 0.075f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.016f)
    )

    // 竖幅文字（顺时针 90°）
    val titlePaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = w * 0.075f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
    }
    rotate(90f, pivot = Offset(w * 0.72f, h * 0.06f)) {
        drawContext.canvas.nativeCanvas.drawText("Ke+SOUND", w * 0.72f, h * 0.06f, titlePaint)
    }
    val subPaint = Paint().apply {
        color = android.graphics.Color.rgb(143, 208, 255)
        textSize = w * 0.032f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
    }
    rotate(90f, pivot = Offset(w * 0.72f, h * 0.34f)) {
        drawContext.canvas.nativeCanvas.drawText("NOBODY'S FOOL BUT MYSELF", w * 0.72f, h * 0.34f, subPaint)
    }
    val zhPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = w * 0.038f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
    }
    "傻瓜就是我".forEachIndexed { i, ch ->
        drawContext.canvas.nativeCanvas.drawText(ch.toString(), w * 0.69f, h * 0.21f + i * w * 0.045f, zhPaint)
    }

    // 人物剪影
    val fig = Color(0xFF3C5F28).copy(alpha = 0.85f)
    drawOval(fig, Offset(w * 0.40f, h * 0.52f), Size(w * 0.10f, h * 0.16f))
    drawCircle(fig, radius = w * 0.038f, center = Offset(w * 0.45f, h * 0.50f))
    drawOval(fig, Offset(w * 0.78f, h * 0.525f), Size(w * 0.10f, h * 0.16f))
    drawCircle(fig, radius = w * 0.037f, center = Offset(w * 0.83f, h * 0.505f))

    // 棋盘格（看折射是否真的弯）
    val cell = w * 0.040f
    val white = Color.White.copy(alpha = 0.85f)
    val dark = Color(0xFF1C1C1C).copy(alpha = 0.85f)
    val ox = w * 0.045f
    val oy = h * 0.72f
    for (r in 0 until 3) {
        for (c in 0 until 8) {
            val color = if ((r + c) % 2 == 0) white else dark
            drawRect(color, Offset(ox + c * cell, oy + r * cell), Size(cell, cell))
        }
    }
}
