package com.edity.app.editor.draw

/** Every pass of the picture. All maths runs on encoded sRGB values, as the website's canvas does (EDITOR_FORMAT 2.1) */
internal object Shaders {
    /**
     * rect: x, y, w, h in the quad's own space. m, o.xy: its turn, scale and place in output px. o.z the view's scale, o.w px added around it.
     * v: the view's offset, the size of the target. im, io: output px back into the clip's space. uv: the part of the texture shown.
     */
    const val VERTEX = """#version 300 es
    precision highp float;
    uniform vec4 rect, m, o, v, im, io, uv;
    uniform float flip;
    out vec2 vUv; out vec2 vUnit; out vec2 vLocal; out vec2 vOut;
    void main() {
        vec2 c = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1));
        vec2 p = mix(rect.xy - o.ww, rect.xy + rect.zw + o.ww, c);
        vec2 q = vec2(m.x * p.x + m.z * p.y, m.y * p.x + m.w * p.y) + o.xy;
        vec2 px = (q + v.xy) * o.z;
        gl_Position = vec4(px.x / v.z * 2.0 - 1.0, (px.y / v.w * 2.0 - 1.0) * flip, 0.0, 1.0);
        vUnit = (p - rect.xy) / rect.zw;
        vUv = uv.xy + vUnit * uv.zw;
        vOut = q;
        vLocal = vec2(im.x * q.x + im.z * q.y, im.y * q.x + im.w * q.y) + io.xy;
    }"""

    private const val HEAD = """#version 300 es
    precision highp float;
    precision highp int;
    in vec2 vUv; in vec2 vUnit; in vec2 vLocal; in vec2 vOut;
    out vec4 result;
    """

    /** reveal: the part of the clip shown, w < 0 = all. box: edges to soften. px: output px per unit; kind 0 none 1 box 2 round 3 circle 4 cut-out; radius */
    private const val SHAPE = """
    uniform vec4 reveal, box, px, colour, opt;
    uniform sampler2D cut;
    float inBox(vec2 p, vec4 b, vec2 s) {
        vec2 d = min(p - b.xy, b.xy + b.zw - p) * s + 0.5;
        return clamp(d.x, 0.0, 1.0) * clamp(d.y, 0.0, 1.0);
    }
    float inRound(vec2 p, vec4 b, float r, vec2 s) {
        vec2 h = b.zw * 0.5;
        vec2 q = abs(p - b.xy - h) - h + r;
        float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
        return clamp(0.5 - d * min(s.x, s.y), 0.0, 1.0);
    }
    float coverage(vec2 p) {
        float a = reveal.z < 0.0 ? 1.0 : inBox(p, reveal, px.xy);
        int kind = int(px.z + 0.5);
        if (kind == 1) a *= inBox(p, box, px.xy);
        else if (kind == 2) a *= inRound(p, box, px.w, px.xy);
        else if (kind == 3) a *= clamp(0.5 + (px.w - length(p - box.xy - box.zw * 0.5)) * min(px.x, px.y), 0.0, 1.0);
        else if (kind == 4) {
            vec2 at = (p - box.xy) / box.zw;
            a *= (at.x < 0.0 || at.y < 0.0 || at.x > 1.0 || at.y > 1.0) ? 0.0 : texture(cut, at).a;
        }
        return a;
    }
    """

    const val SOLID = HEAD + SHAPE + """
    void main() { result = colour * coverage(vLocal) * opt.x; }"""

    /** opt: alpha; brightness; 1 = take only the texture's see-through part and fill it with colour */
    const val LAYER = HEAD + SHAPE + """
    uniform sampler2D tex;
    void main() {
        vec4 c = texture(tex, vUv);
        if (opt.z > 0.5) c = colour * c.a;
        else if (opt.y != 1.0) c.rgb = min(c.rgb * opt.y, vec3(c.a));
        result = c * coverage(vLocal) * opt.x;
    }"""

    private const val SOFT_LIGHT = """
    vec3 softLight(vec3 b, vec3 s) {
        vec3 d = mix(sqrt(b), ((16.0 * b - 12.0) * b + 4.0) * b, vec3(lessThanEqual(b, vec3(0.25))));
        return mix(b + (2.0 * s - 1.0) * (d - b), b - (1.0 - 2.0 * s) * b * (1.0 - b), vec3(lessThanEqual(s, vec3(0.5))));
    }
    """

    /** the picture itself with its colours, green screen and mask: EDITOR_FORMAT 2.10, in that order */
    const val PICTURE = HEAD + SHAPE + SOFT_LIGHT + """
    uniform sampler2D tex, curve;
    uniform vec4 uvm, uvo, crop, size, basic, tone, detail, flags, key, keyOpt, mask, maskOpt;
    uniform vec4 hsl[6];
    const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);
    const vec3 CB = vec3(-0.168736, -0.331264, 0.5);
    const vec3 CR = vec3(0.5, -0.418688, -0.081312);

    vec3 rgb2hsl(vec3 c) {
        float mx = max(c.r, max(c.g, c.b)), mn = min(c.r, min(c.g, c.b));
        float l = (mx + mn) * 0.5, d = mx - mn, h = 0.0, s = 0.0;
        if (d > 0.00001) {
            s = d / (1.0 - abs(2.0 * l - 1.0) + 0.00001);
            if (mx == c.r) h = mod((c.g - c.b) / d, 6.0);
            else if (mx == c.g) h = (c.b - c.r) / d + 2.0;
            else h = (c.r - c.g) / d + 4.0;
            h /= 6.0;
        }
        return vec3(h, clamp(s, 0.0, 1.0), l);
    }
    vec3 hsl2rgb(vec3 q) {
        vec3 k = mod(vec3(0.0, 8.0, 4.0) + q.x * 12.0, 12.0);
        float a = q.y * min(q.z, 1.0 - q.z);
        return q.z - a * clamp(min(k - 3.0, 9.0 - k), -1.0, 1.0);
    }
    vec4 source(vec2 shown) {
        vec2 uv = vec2(uvm.x * shown.x + uvm.z * shown.y, uvm.y * shown.x + uvm.w * shown.y) + uvo.xy;
        vec4 c = texture(tex, uv);
        return vec4(c.a > 0.0001 ? clamp(c.rgb / c.a, 0.0, 1.0) : c.rgb, c.a);
    }
    vec4 graded(vec2 v) {
        vec2 uv = crop.xy + v * crop.zw;
        vec4 src = source(uv);
        vec3 c = src.rgb;
        float alpha = src.a;
        if (detail.z > 0.0) {
            vec3 n = source(uv + vec2(0.0, -size.w)).rgb + source(uv + vec2(0.0, size.w)).rgb + source(uv + vec2(-size.z, 0.0)).rgb + source(uv + vec2(size.z, 0.0)).rgb;
            c = clamp(c + (4.0 * c - n) * detail.z, 0.0, 1.0);
        }
        if (keyOpt.x > 0.5) {
            float d = distance(vec2(dot(c, CB), dot(c, CR)), vec2(dot(key.rgb, CB), dot(key.rgb, CR)));
            float keep = smoothstep(keyOpt.y, keyOpt.y + keyOpt.z, d);
            float close = 1.0 - smoothstep(keyOpt.y, keyOpt.y + keyOpt.z + 0.2, d);
            c = mix(c, vec3(dot(c, LUMA)), close * keyOpt.w);
            alpha *= keep;
        }
        c = clamp(c * basic.x, 0.0, 1.0);
        c = clamp((c - 0.5) * basic.y + 0.5, 0.0, 1.0);
        c = clamp(mix(vec3(dot(c, vec3(0.213, 0.715, 0.072))), c, basic.z), 0.0, 1.0);
        if (basic.w != 0.0) {
            float cs = cos(basic.w), sn = sin(basic.w);
            c = clamp(vec3(
                dot(c, vec3(0.213 + cs * 0.787 - sn * 0.213, 0.715 - cs * 0.715 - sn * 0.715, 0.072 - cs * 0.072 + sn * 0.928)),
                dot(c, vec3(0.213 - cs * 0.213 + sn * 0.143, 0.715 + cs * 0.285 + sn * 0.140, 0.072 - cs * 0.072 - sn * 0.283)),
                dot(c, vec3(0.213 - cs * 0.213 - sn * 0.787, 0.715 - cs * 0.715 + sn * 0.715, 0.072 + cs * 0.928 + sn * 0.072))), 0.0, 1.0);
        }
        if (tone.x != 0.0) c = mix(c, softLight(c, tone.x > 0.0 ? vec3(1.0, 0.541, 0.165) : vec3(0.165, 0.482, 1.0)), min(0.9, abs(tone.x) * 0.9));
        if (tone.y != 0.0) c = mix(c, softLight(c, tone.y > 0.0 ? vec3(1.0, 0.310, 0.847) : vec3(0.247, 0.839, 0.420)), min(0.8, abs(tone.y) * 0.8));
        if (detail.x != 0.0 || detail.y != 0.0) {
            float l = dot(c, LUMA);
            c = clamp(c + detail.y * 0.3 * (1.0 - l) * (1.0 - l) + detail.x * 0.3 * l * l, 0.0, 1.0);
        }
        if (flags.y > 0.5) {
            vec3 h = rgb2hsl(c), adj = vec3(0.0);
            for (int i = 0; i < 6; i++) {
                float dh = abs(h.x - float(i) / 6.0);
                dh = min(dh, 1.0 - dh);
                adj += hsl[i].xyz * max(0.0, 1.0 - dh * 6.0);
            }
            float amt = smoothstep(0.04, 0.2, h.y);
            h.x = fract(h.x + adj.x * amt / 12.0);
            h.y = clamp(h.y * (1.0 + adj.y * amt), 0.0, 1.0);
            h.z = clamp(h.z + adj.z * amt * 0.3 * (1.0 - abs(2.0 * h.z - 1.0) * 0.5), 0.0, 1.0);
            c = hsl2rgb(h);
        }
        if (flags.x > 0.5) {
            vec3 at = (c * 255.0 + 0.5) / 256.0;
            c = vec3(texture(curve, vec2(at.r, 0.5)).r, texture(curve, vec2(at.g, 0.5)).r, texture(curve, vec2(at.b, 0.5)).r);
        }
        if (tone.z > 0.0) c = 1.0 - (1.0 - c) * (1.0 - tone.z);
        if (tone.w > 0.0) {
            float r0 = min(size.x, size.y) * 0.25, r1 = max(size.x, size.y) * 0.75;
            c *= 1.0 - clamp((length((v - 0.5) * size.xy) - r0) / (r1 - r0), 0.0, 1.0) * min(0.9, tone.w);
        }
        if (detail.w > 0.0) {
            vec2 cell = floor(v * size.xy / max(1.0, min(size.x, size.y) / 540.0));
            float n = fract(sin(dot(cell + flags.z, vec2(12.9898, 78.233))) * 43758.5453) - 0.5;
            c = clamp(c + n * detail.w * 0.28, 0.0, 1.0);
        }
        if (maskOpt.x > 0.5) {
            vec2 q = (v - mask.xy) / max(mask.zw * 0.5, vec2(0.0005));
            float d = maskOpt.x > 1.5 ? length(q) : max(abs(q.x), abs(q.y));
            float k = 1.0 - smoothstep(1.0 - max(0.002, maskOpt.y), 1.0, d);
            alpha *= maskOpt.z > 0.5 ? 1.0 - k : k;
        }
        return vec4(c * alpha, alpha);
    }
    void main() {
        vec2 v = clamp(vUnit, 0.0, 1.0);
        if (uvo.z > 0.5) v.x = 1.0 - v.x;
        if (uvo.w > 0.5) v.y = 1.0 - v.y;
        vec4 c = graded(v);
        if (opt.z > 0.5) c = colour * c.a;
        result = c * coverage(vLocal) * opt.x;
    }"""

    const val COPY = HEAD + """
    uniform sampler2D tex;
    void main() { result = texture(tex, vUv); }"""

    /** a decoded picture out of the codec; its own rows start at the bottom */
    const val OES = """#version 300 es
    #extension GL_OES_EGL_image_external_essl3 : require
    precision highp float;
    in vec2 vUv;
    out vec4 result;
    uniform samplerExternalOES tex;
    uniform mat4 matrix;
    void main() { result = vec4(texture(tex, (matrix * vec4(vUv.x, 1.0 - vUv.y, 0.0, 1.0)).xy).rgb, 1.0); }"""

    /** a: step across, step down, sigma, reach. Beyond the edges there is nothing: a blurred picture fades out there */
    const val BLUR = HEAD + """
    uniform sampler2D tex;
    uniform vec4 a;
    vec4 at(vec2 p) {
        vec2 s = vec2(textureSize(tex, 0));
        vec2 d = min(p, 1.0 - p) * s + 0.5;
        return texture(tex, p) * clamp(d.x, 0.0, 1.0) * clamp(d.y, 0.0, 1.0);
    }
    void main() {
        vec4 sum = at(vUv);
        float total = 1.0, k = -0.5 / (a.z * a.z);
        int reach = int(a.w);
        for (int i = 1; i <= reach; i += 2) {
            float w1 = exp(k * float(i * i)), w2 = exp(k * float((i + 1) * (i + 1)));
            float w = w1 + w2, d = float(i) + w2 / w;
            sum += (at(vUv + a.xy * d) + at(vUv - a.xy * d)) * w;
            total += 2.0 * w;
        }
        result = sum / total;
    }"""

    /** a: mode, alpha, brightness of the layer */
    const val BLEND = HEAD + SOFT_LIGHT + """
    uniform sampler2D tex, layer;
    uniform vec4 a;
    vec3 blended(int mode, vec3 b, vec3 s) {
        if (mode == 1) return b + s - b * s;
        if (mode == 2) return max(b, s);
        if (mode == 3) return b * s;
        if (mode == 4) return min(b, s);
        if (mode == 5) return mix(1.0 - 2.0 * (1.0 - b) * (1.0 - s), 2.0 * b * s, vec3(lessThanEqual(b, vec3(0.5))));
        if (mode == 6) return softLight(b, s);
        if (mode == 7) return mix(1.0 - 2.0 * (1.0 - b) * (1.0 - s), 2.0 * b * s, vec3(lessThanEqual(s, vec3(0.5))));
        if (mode == 8) return abs(b - s);
        return s;
    }
    void main() {
        vec3 b = texture(tex, vUv).rgb;
        vec4 l = texture(layer, vUv);
        vec3 s = l.a > 0.0001 ? clamp(l.rgb / l.a * a.z, 0.0, 1.0) : vec3(0.0);
        result = vec4(mix(b, blended(int(a.x + 0.5), b, s), l.a * a.y), 1.0);
    }"""

    /** a: inner and outer radius, strongest black. b.xy: size */
    const val EDGE = HEAD + """
    uniform vec4 a, b;
    void main() { result = vec4(0.0, 0.0, 0.0, clamp((length((vUv - 0.5) * b.xy) - a.x) / (a.y - a.x), 0.0, 1.0) * a.z); }"""

    const val GREY = HEAD + """
    uniform sampler2D tex;
    uniform vec4 a;
    void main() {
        vec3 c = texture(tex, vUv).rgb;
        float g = 1.0 - clamp(a.x, 0.0, 1.0);
        c = clamp(vec3(dot(c, vec3(0.2126 + 0.7874 * g, 0.7152 - 0.7152 * g, 0.0722 - 0.0722 * g)),
                       dot(c, vec3(0.2126 - 0.2126 * g, 0.7152 + 0.2848 * g, 0.0722 - 0.0722 * g)),
                       dot(c, vec3(0.2126 - 0.2126 * g, 0.7152 - 0.7152 * g, 0.0722 + 0.9278 * g))), 0.0, 1.0);
        result = vec4(clamp((c - 0.5) * 1.1 + 0.5, 0.0, 1.0), 1.0);
    }"""
}
