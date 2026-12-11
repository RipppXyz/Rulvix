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

    float depth = clamp(-sd / r, 0.0, 1.0);
    float rim = pow(1.0 - depth, 2.5);
    float f = magnify + rimBend * rim;

    float2 lo = float2(0.5, 0.5);
    float2 hi = size - float2(0.5, 0.5);
    float2 uvR = clamp(center + q * f, lo, hi);
    float2 uvG = clamp(center + q * (f + aberration * rim), lo, hi);
    float2 uvB = clamp(center + q * (f + 2.0 * aberration * rim), lo, hi);
    half3 c = half3(content.eval(uvR).r, content.eval(uvG).g, content.eval(uvB).b);

    float2 g = float2(
        capsuleSd(q + float2(1.0, 0.0)) - capsuleSd(q - float2(1.0, 0.0)),
        capsuleSd(q + float2(0.0, 1.0)) - capsuleSd(q - float2(0.0, 1.0))
    );
    float2 n = normalize(g + float2(0.00001, 0.00001));
    float la = pow(max(dot(n, normalize(float2(-0.55, -0.83))), 0.0), 2.0);
    float lb = pow(max(dot(n, normalize(float2(0.55, 0.83))), 0.0), 2.0);
    float line = 1.0 - smoothstep(0.0, 1.6, -sd);
    float rimLight = line * (0.10 + 0.55 * la + 0.30 * lb) * spec;
    float body = rim * 0.05 * spec;
    c = clamp(c + half3(rimLight + body), half3(0.0), half3(1.0));
    return half4(c * half(cover), half(cover));
}
"""
    }
}
