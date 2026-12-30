package com.glasslab

/**
 * AGSL 折射着色器（运行时渲染效果）。
 *
 * 思路与网页 demo 的「位移图 + feDisplacementMap」一致：
 * - 以圆角矩形的 SDF 求内部深度；
 * - 法线 = SDF 梯度（指向外侧），位移采样方向取反（朝中心放大）；
 * - 位移量 = 中心微放大 + 边缘衰减项（越靠边越强），再乘折射强度；
 * - 色散：R/G/B 三个通道用 1.18 / 1.0 / 0.84 倍的位移分别采样后合成。
 */
const val GLASS_SHADER = """
uniform shader content;
uniform float2 csize;
uniform float radius;
uniform float refraction;
uniform float band;
uniform float centerAmt;
uniform float dispersion;

float sdRoundBox(float2 p, float2 halfSize, float r) {
    float2 q = abs(p) - halfSize + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

half4 main(float2 coord) {
    float2 halfSize = csize * 0.5;
    float2 p = coord - halfSize;
    float r = min(radius, min(halfSize.x, halfSize.y));
    float d0 = sdRoundBox(p, halfSize, r);
    float e = 1.0;
    float dx = sdRoundBox(p + float2(e, 0.0), halfSize, r) - sdRoundBox(p - float2(e, 0.0), halfSize, r);
    float dy = sdRoundBox(p + float2(0.0, e), halfSize, r) - sdRoundBox(p - float2(0.0, e), halfSize, r);
    float2 n = float2(dx, dy);
    float nl = length(n);
    n = nl > 0.0001 ? n / nl : float2(0.0);
    float depth = -d0;
    float edge = clamp(1.0 - depth / max(band, 1.0), 0.0, 1.0);
    float k = centerAmt + edge * edge;
    float2 off = -n * k * refraction;
    if (dispersion > 0.5) {
        half4 cr = content.eval(coord + off * 1.18);
        half4 cg = content.eval(coord + off);
        half4 cb = content.eval(coord + off * 0.84);
        return half4(cr.r, cg.g, cb.b, 1.0);
    }
    return content.eval(coord + off);
}
"""
