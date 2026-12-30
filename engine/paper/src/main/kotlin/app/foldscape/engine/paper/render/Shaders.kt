package app.foldscape.engine.paper.render

import app.foldscape.engine.paper.Ink

/**
 * GLSL ES 1.00 sources.
 *
 * One rule shapes all of them: whatever can be computed per vertex or on the CPU is, because the
 * fragment stage runs about a million times per frame on a modest phone.
 */
internal object Shaders {
    /** Shared by every sheet of paper, moving or not. */
    val PAPER_VERTEX =
        """
        attribute highp vec2 aPosition;
        attribute highp vec2 aUv;
        attribute highp vec2 aGrain;
        attribute vec4 aMaterial;
        attribute vec4 aEffects;
        uniform highp vec4 uView;
        uniform highp vec4 uWind;
        uniform vec4 uInk[${Ink.COUNT}];
        uniform vec4 uHaze;
        uniform vec2 uStyle;
        varying highp vec2 vUv;
        varying highp vec2 vGrain;
        varying mediump vec3 vInk;
        varying mediump vec3 vDetail;
        varying mediump vec3 vBlend;

        void main() {
            highp vec2 p = aPosition;
            p.x += aEffects.x * uWind.y * (sin(uWind.x + p.x * 9.0) + 0.4 * sin(uWind.x * 2.0 + p.x * 17.0));
            p.y += aMaterial.w * 0.0000784 * sin(uWind.z + p.x * uWind.w);
            gl_Position = vec4((p + uView.xy) * uView.zw - 1.0, 0.0, 1.0);
            vUv = aUv;
            vGrain = aGrain;

            float paper = 1.0 - aMaterial.z;
            float haze = min(1.0, aEffects.y + uHaze.a) * paper;
            vInk = mix(uInk[int(aMaterial.x + 0.5)].rgb, uHaze.rgb, haze);
            vDetail = mix(uInk[int(aMaterial.y + 0.5)].rgb, uHaze.rgb, haze);
            vBlend = vec3(aEffects.z * uStyle.x * (1.0 - haze * 0.6), aEffects.w * uStyle.y, paper);
        }
        """.trimIndent()

    /**
     * Assembles paper from the atlas channels, which are described in `CutoutBaker`.
     *
     * Output is premultiplied. `vBlend.z` is 0 for lamps: their alpha stays 0, so the regular
     * blend function adds them, and lights need neither a second pass nor a state change.
     */
    val PAPER_FRAGMENT =
        """
        precision mediump float;
        uniform sampler2D uAtlas;
        uniform sampler2D uGrain;
        uniform float uGrainStrength;
        varying highp vec2 vUv;
        varying highp vec2 vGrain;
        varying mediump vec3 vInk;
        varying mediump vec3 vDetail;
        varying mediump vec3 vBlend;

        void main() {
            vec4 texel = texture2D(uAtlas, vUv);
            float fibre = (texture2D(uGrain, vGrain).r - 0.5) * uGrainStrength;
            float light = 1.0 + 1.7 * (texel.g - 0.5 * texel.a) + fibre;
            vec3 color = (vInk * (texel.a - texel.r) + vDetail * texel.r) * light * vBlend.y;
            float shadow = texel.b * (1.0 - texel.a) * vBlend.x * vBlend.y;
            gl_FragColor = vec4(color, texel.a * vBlend.y * vBlend.z + shadow);
        }
        """.trimIndent()

    val SKY_VERTEX =
        """
        attribute highp vec2 aPosition;
        uniform highp vec2 uAspect;
        varying highp vec2 vPosition;

        void main() {
            vPosition = vec2(aPosition.x * uAspect.x, mix(uAspect.y, 1.0, aPosition.y));
            gl_Position = vec4(aPosition.x * 2.0 - 1.0, vPosition.y * 2.0 - 1.0, 0.0, 1.0);
        }
        """.trimIndent()

    /** A gradient under concentric paper rings that spread from the sun or the moon. */
    val SKY_FRAGMENT =
        """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif
        uniform vec3 uTop;
        uniform vec3 uMiddle;
        uniform vec3 uLow;
        uniform vec3 uHalo;
        uniform vec4 uOrb;
        uniform sampler2D uGrain;
        uniform vec2 uGrainStyle;
        varying highp vec2 vPosition;

        void main() {
            float h = clamp((vPosition.y - 0.42) / 0.58, 0.0, 1.0);
            vec3 color = h < 0.45 ? mix(uLow, uMiddle, h / 0.45) : mix(uMiddle, uTop, (h - 0.45) / 0.55);

            vec2 away = vPosition - uOrb.xy;
            float d = length(away) + 0.007 * sin(vPosition.x * 13.0 + vPosition.y * 5.0)
                    + 0.005 * sin(vPosition.y * 19.0 - vPosition.x * 7.0);
            float ring = max(0.0, (d - 0.075) / 0.115);
            float index = floor(ring);
            float inside = ring - index;
            float level = exp(-0.62 * index) * uOrb.z;
            float under = smoothstep(0.0, uOrb.w, inside);
            float outer = exp(-0.62 * max(0.0, index - 1.0)) * uOrb.z;
            color = mix(color, uHalo, mix(outer, level, under));
            color *= 1.0 - 0.09 * under * exp(-inside * 7.0) * min(1.0, outer * 1.6);

            color *= 1.0 + (texture2D(uGrain, vPosition * uGrainStyle.x).r - 0.5) * uGrainStyle.y;
            gl_FragColor = vec4(color, 1.0);
        }
        """.trimIndent()

    /**
     * Rain, snow, leaves and petals.
     *
     * Position is a pure function of time and a per-particle seed, so a downpour costs the CPU a
     * handful of uniforms and no buffer uploads.
     */
    val FALL_VERTEX =
        """
        attribute highp vec4 aSeed;
        attribute highp vec2 aCorner;
        uniform highp vec4 uFall;
        uniform highp vec4 uShape;
        uniform highp vec4 uMotion;
        uniform highp vec4 uRegion;
        uniform vec4 uColor;
        varying highp vec2 vUv;
        varying highp vec2 vGrain;
        varying mediump vec3 vInk;
        varying mediump vec3 vDetail;
        varying mediump vec3 vBlend;

        void main() {
            float progress = fract(aSeed.y + uFall.x * aSeed.z);
            float turn = 6.2831853 * aSeed.w;
            float size = 0.65 + 0.7 * aSeed.w;
            vec2 corner = aCorner * uShape.xy * size;
            corner.x *= mix(1.0, cos(turn * 3.0 + progress * uMotion.y * 0.7), uMotion.z);
            float angle = uShape.z + uMotion.w * turn + progress * uMotion.y;
            float s = sin(angle);
            float c = cos(angle);
            vec2 center = vec2(
                (aSeed.x * 1.5 - 0.25) * uFall.y + uFall.z * (0.5 - progress)
                    + uMotion.x * sin(turn + progress * 12.566371),
                1.12 - 1.24 * progress);
            vec2 p = center + vec2(corner.x * c - corner.y * s, corner.x * s + corner.y * c);
            gl_Position = vec4(p.x * 2.0 / uFall.y - 1.0, p.y * 2.0 - 1.0, 0.0, 1.0);
            vUv = mix(uRegion.xy, uRegion.zw, aCorner * vec2(0.5, -0.5) + 0.5);
            vGrain = vUv;
            vInk = uColor.rgb;
            vDetail = uColor.rgb;
            vBlend = vec3(0.35, uColor.a, 1.0);
        }
        """.trimIndent()

    /**
     * Rings on water and road, or glints of sunlight.
     *
     * Each piece appears, plays its short life and moves on to another place. `uMotion.z` chooses
     * between a ring that grows and fades, and a glint that flares once and dies.
     */
    val SURFACE_VERTEX =
        """
        attribute highp vec4 aSeed;
        attribute highp vec2 aCorner;
        uniform highp vec4 uFall;
        uniform highp vec4 uShape;
        uniform highp vec4 uMotion;
        uniform highp vec4 uRegion;
        uniform vec4 uColor;
        varying highp vec2 vUv;
        varying highp vec2 vGrain;
        varying mediump vec3 vInk;
        varying mediump vec3 vDetail;
        varying mediump vec3 vBlend;

        void main() {
            float life = aSeed.y + uFall.x * aSeed.z;
            float turn = floor(life);
            float age = life - turn;
            float across = fract(aSeed.x + turn * 0.618034);
            float down = fract(aSeed.w * 7.31 + turn * 0.377);
            float grow = mix(0.2 + 0.9 * age, 0.5 + aSeed.w, uMotion.z);
            float ring = (1.0 - age) * (1.0 - age);
            float flare = sin(3.14159 * age);
            flare *= flare;
            // Nearer pieces, lower in the band, are larger.
            vec2 size = uShape.xy * grow * mix(1.0, 0.55, down);
            vec2 p = vec2(across * uFall.y, mix(uMotion.x, uMotion.y, down * 0.96)) + aCorner * size;
            gl_Position = vec4(p.x * 2.0 / uFall.y - 1.0, p.y * 2.0 - 1.0, 0.0, 1.0);
            vUv = mix(uRegion.xy, uRegion.zw, aCorner * vec2(0.5, -0.5) + 0.5);
            vGrain = vUv;
            vInk = uColor.rgb;
            vDetail = uColor.rgb;
            vBlend = vec3(0.0, uColor.a * mix(ring, flare * flare * flare, uMotion.z), 1.0);
        }
        """.trimIndent()

    val STAR_VERTEX =
        """
        attribute highp vec4 aSeed;
        attribute highp vec2 aCorner;
        uniform highp vec4 uFall;
        uniform highp vec4 uRegion;
        uniform vec4 uColor;
        varying highp vec2 vUv;
        varying highp vec2 vGrain;
        varying mediump vec3 vInk;
        varying mediump vec3 vDetail;
        varying mediump vec3 vBlend;

        void main() {
            float size = (0.0009 + 0.0017 * aSeed.w * aSeed.w * aSeed.w);
            vec2 p = vec2(aSeed.x * uFall.y, 0.46 + 0.56 * aSeed.y) + aCorner * size;
            gl_Position = vec4(p.x * 2.0 / uFall.y - 1.0, p.y * 2.0 - 1.0, 0.0, 1.0);
            vUv = mix(uRegion.xy, uRegion.zw, aCorner * vec2(0.5, -0.5) + 0.5);
            vGrain = vUv;
            vInk = uColor.rgb;
            vDetail = uColor.rgb;
            float twinkle = 0.62 + 0.38 * sin(uFall.x * floor(1.0 + aSeed.w * 3.0) + aSeed.y * 97.0);
            float fade = clamp((p.y - 0.46) * 5.0, 0.0, 1.0);
            vBlend = vec3(0.0, uColor.a * twinkle * fade, 1.0);
        }
        """.trimIndent()

    /**
     * One shell of a firework: the climbing spark, the glow of the burst, or the burst itself.
     *
     * Sparks leave the centre evenly over a sphere, which seen from the side is what makes a burst
     * look round and full instead of like a wheel. Each is a streak between where it is and where
     * it was a moment ago. Light is added to the sky, so the alpha stays 0.
     */
    val SPARK_VERTEX =
        """
        attribute highp vec4 aSeed;
        attribute highp vec2 aCorner;
        uniform highp vec4 uPlace;
        uniform highp vec4 uShape;
        uniform highp vec4 uMotion;
        uniform highp vec2 uSink;
        uniform highp vec4 uRegion;
        uniform vec4 uColor;
        varying highp vec2 vUv;
        varying highp vec2 vGrain;
        varying mediump vec3 vInk;
        varying mediump vec3 vDetail;
        varying mediump vec3 vBlend;

        void main() {
            vec2 p;
            float light;
            if (uMotion.w > 1.5) {
                p = uPlace.xy + aCorner * uShape.x;
                light = 1.0;
            } else if (uMotion.w > 0.5) {
                float back = aSeed.y * aSeed.y;
                float drift = (aSeed.w - 0.5) * 0.007 * back;
                p = vec2(uPlace.x + drift, uMotion.x - back * uMotion.z) + aCorner * uShape.y * (1.0 - 0.5 * back);
                light = (1.0 - back) * (1.0 - back);
            } else {
                float turn = 6.2831853 * aSeed.x + uPlace.w;
                float depth = aSeed.y * 2.0 - 1.0;
                vec2 way = vec2(cos(turn), sin(turn)) * sqrt(max(0.0, 1.0 - depth * depth)) * (0.86 + 0.14 * aSeed.w) * uShape.x;
                float weight = 0.75 + 0.5 * aSeed.w;
                vec2 head = way * uMotion.x - vec2(0.0, uSink.x * weight);
                vec2 tail = way * uMotion.y - vec2(0.0, uSink.y * weight);
                vec2 along = head - tail + vec2(0.0, 0.00001);
                vec2 axis = normalize(along);
                float front = aCorner.y * 0.5 + 0.5;
                p = uPlace.xy + mix(tail, head, front) + (axis * aCorner.y + vec2(axis.y, -axis.x) * aCorner.x) * uShape.y;
                // Sparks burn out one by one, and flicker before they do.
                float left = clamp(uShape.z * 2.2 - aSeed.w * 0.9, 0.0, 1.0);
                float flicker = 0.72 + 0.28 * sin(uMotion.z * (17.0 + 11.0 * aSeed.w) + aSeed.y * 40.0);
                light = left * mix(1.0, flicker, 1.0 - uShape.z) * mix(0.2, 2.4, front);
            }
            gl_Position = vec4(p.x * 2.0 / uPlace.z - 1.0, p.y * 2.0 - 1.0, 0.0, 1.0);
            vUv = mix(uRegion.xy, uRegion.zw, aCorner * vec2(0.5, -0.5) + 0.5);
            vGrain = vUv;
            vInk = uColor.rgb;
            vDetail = uColor.rgb;
            vBlend = vec3(0.0, uColor.a * light, 0.0);
        }
        """.trimIndent()

    /** Fireflies wander on small closed paths near the ground. They are dark most of the time. */
    val FIREFLY_VERTEX =
        """
        attribute highp vec4 aSeed;
        attribute highp vec2 aCorner;
        uniform highp vec4 uFall;
        uniform highp vec4 uShape;
        uniform highp vec4 uRegion;
        uniform vec4 uColor;
        varying highp vec2 vUv;
        varying highp vec2 vGrain;
        varying mediump vec3 vInk;
        varying mediump vec3 vDetail;
        varying mediump vec3 vBlend;

        void main() {
            float own = aSeed.y * 97.0;
            float near = 1.0 - aSeed.w;
            vec2 center = vec2(
                aSeed.x * uFall.y + 0.030 * sin(uFall.x + own) + 0.012 * sin(uFall.x * 2.0 + own * 3.0),
                0.10 + 0.27 * aSeed.w + 0.016 * sin(uFall.x * 2.0 + own * 1.7));
            vec2 p = center + aCorner * uShape.xy * (0.55 + 0.75 * near);
            gl_Position = vec4(p.x * 2.0 / uFall.y - 1.0, p.y * 2.0 - 1.0, 0.0, 1.0);
            vUv = mix(uRegion.xy, uRegion.zw, aCorner * vec2(0.5, -0.5) + 0.5);
            vGrain = vUv;
            vInk = uColor.rgb;
            vDetail = uColor.rgb;
            float beat = max(0.0, sin(uFall.x * floor(2.0 + aSeed.w * 3.0) + own * 5.0));
            vBlend = vec3(0.0, uColor.a * beat * beat, 0.0);
        }
        """.trimIndent()

    /** Attribute order defines locations. */
    val PAPER_ATTRIBUTES = listOf("aPosition", "aUv", "aGrain", "aMaterial", "aEffects")
    val SKY_ATTRIBUTES = listOf("aPosition")
    val PARTICLE_ATTRIBUTES = listOf("aSeed", "aCorner")
}
