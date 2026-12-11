package com.zobaer53.zedmovies.ui.component

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect

/**
 * Efek kaca cair asli (refraksi) lewat shader AGSL, Android 13+ (API 33). Di bawah itu [effect] mengembalikan
 * null dan pemanggil memakai tampilan cadangan (blur + pembesaran biasa).
 *
 * Bentuk yang dihitung shader: kapsul (rounded rect dengan radius = setengah tinggi).
 * - Tengah kapsul dibesarkan ([magnify] < 1 = zoom), tepinya "dikompres" ([rimBend]) seperti lensa cembung /
 *   gelembung, jadi isi di belakang melengkung di tepi.
 * - Dispersi warna tipis di tepi ([aberration]) seperti kaca sungguhan.
 * - Garis pantulan tipis di tepi, lebih terang di pojok kiri-atas dan sedikit di kanan-bawah ([spec]).
 * Tanpa glow: tidak ada cahaya yang menyebar keluar bentuk.
 */
class GlassFx {
    private var shader: Any? = null

    val supported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /**
     * [w],[h] = ukuran layer (px). Kapsul berpusat di ([cx],[cy]) dengan setengah-lebar [hx], setengah-tinggi [hy].
     * [blur] > 0 menambah blur gaussian pada isi sebelum dibelokkan (dipakai pil bar).
     */
    fun effect(
        w: Float, h: Float, cx: Float, cy: Float, hx: Float, hy: Float,
        magnify: Float, rimBend: Float, aberration: Float, spec: Float, blur: Float = 0f
    ): ComposeRenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        return Impl.build(this, w, h, cx, cy, hx, hy, magnify, rimBend, aberration, spec, blur)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private object Impl {
        fun build(
            owner: GlassFx, w: Float, h: Float, cx: Float, cy: Float, hx: Float, hy: Float,
            magnify: Float, rimBend: Float, aberration: Float, spec: Float, blur: Float
        ): ComposeRenderEffect {
            val s = (owner.shader as? RuntimeShader) ?: RuntimeShader(Agsl).also { owner.shader = it }
            s.setFloatUniform("size", w, h)
            s.setFloatUniform("center", cx, cy)
            s.setFloatUniform("halfSize", hx, hy)
            s.setFloatUniform("magnify", magnify)
            s.setFloatUniform("rimBend", rimBend)
            s.setFloatUniform("aberration", aberration)
            s.setFloatUniform("spec", spec)
            var e = AndroidRenderEffect.createRuntimeShaderEffect(s, "content")
            if (blur > 0f) {
                e = AndroidRenderEffect.createChainEffect(
                    e,
                    AndroidRenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP)
                )
            }
            return e.asComposeRenderEffect()
        }
    }

    private companion object {
        const val Agsl = """
uniform shader content;
uniform float2 size;
uniform float2 center;
uniform float2 halfSize;
uniform float magnify;
uniform float rimBend;
uniform float aberration;
uniform float spec;

float capsuleSd(float2 q) {
    float r = min(halfSize.x, halfSize.y);
    float2 d = abs(q) - (halfSize - float2(r, r));
    return length(max(d, float2(0.0, 0.0))) + min(max(d.x, d.y), 0.0) - r;
}

half4 main(float2 p) {
    float2 q = p - center;
    float r = min(halfSize.x, halfSize.y);
    float sd = capsuleSd(q);
    float cover = clamp(0.5 - sd, 0.0, 1.0);
    if (cover <= 0.0) { return half4(0.0, 0.0, 0.0, 0.0); }

    // d = jarak ke tepi (px, ke dalam). Bezel = pita lebar di pinggir yang membelokkan cahaya.
    float d = max(-sd, 0.0);
    float bezel = r * 0.65;
    float t = clamp(1.0 - d / bezel, 0.0, 1.0);
    float prof = 1.0 - sqrt(max(1.0 - t * t, 0.0));

    // Arah keluar tegak lurus tepi.
    float2 g = float2(
        capsuleSd(q + float2(1.0, 0.0)) - capsuleSd(q - float2(1.0, 0.0)),
        capsuleSd(q + float2(0.0, 1.0)) - capsuleSd(q - float2(0.0, 1.0))
    );
    float2 n = normalize(g + float2(0.00001, 0.00001));

    // Di tepi, isi diambil dari lebih dalam (bisa melewati bezel = efek melipat kayak kaca tebal).
    float push = rimBend * bezel * prof;
    float ab = aberration * 5.0;
    float2 lo = float2(0.5, 0.5);
    float2 hi = size - float2(0.5, 0.5);
    float2 baseP = center + q * magnify;
    float2 uvR = clamp(baseP - n * push * (1.0 - ab), lo, hi);
    float2 uvG = clamp(baseP - n * push, lo, hi);
    float2 uvB = clamp(baseP - n * push * (1.0 + ab), lo, hi);
    half3 c = half3(content.eval(uvR).r, content.eval(uvG).g, content.eval(uvB).b);

    // Pantulan: garis tipis di tepi (terang kiri-atas, redup kanan-bawah) + pita lembut di dalam tepi.
    float la = pow(max(dot(n, normalize(float2(-0.5, -0.85))), 0.0), 1.5);
    float lb = pow(max(dot(n, normalize(float2(0.5, 0.85))), 0.0), 1.5);
    float line = 1.0 - smoothstep(0.0, 1.8, d);
    float band = (1.0 - smoothstep(0.0, bezel * 0.5, d)) * 0.07;
    float rimLight = (line * (0.14 + 0.75 * la + 0.40 * lb) + band * (0.3 + la + lb)) * spec;
    float tint = 0.04 * spec;
    c = clamp(c + half3(half(rimLight + tint)), half3(0.0), half3(1.0));
    return half4(c * half(cover), half(cover));
}
"""
    }
}
