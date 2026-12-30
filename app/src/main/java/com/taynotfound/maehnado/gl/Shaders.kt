package com.taynotfound.maehnado.gl

object Shaders {
    private const val HEAD = "#version 300 es\nprecision highp float;\nprecision highp int;\nprecision highp sampler2DShadow;\n"

    private const val PLACE = """
layout(location=0) in vec3 aPos; layout(location=1) in vec3 aNor; layout(location=2) in vec4 aCol;
layout(location=3) in vec4 r0; layout(location=4) in vec4 r1; layout(location=5) in vec4 r2;
layout(location=6) in vec4 t1; layout(location=7) in vec4 t2; layout(location=8) in vec4 fxv;
vec3 place() {
  vec4 p = vec4(aPos, 1.0);
  vec3 w = vec3(dot(r0, p), dot(r1, p), dot(r2, p));
  float h = max(0.0, w.y - r1.w) / 100.0;      // Gummi: Auslenkung waechst mit der Hoehe
  w.xz += vec2(t1.w, t2.w) * h * h;
  return w;
}
"""

    const val MODEL_VS = HEAD + PLACE + """
uniform mat4 uVP; uniform mat4 uSun; uniform vec3 uWarp;
out vec3 vPos; out vec3 vNor; out vec4 vCol; out vec4 vSh; out vec4 vFx;
void main() {
  vec3 w = place();
  vec3 c0 = vec3(r0.x, r1.x, r2.x), c1 = vec3(r0.y, r1.y, r2.y), c2 = vec3(r0.z, r1.z, r2.z);
  vec3 n = aNor / max(vec3(dot(c0,c0), dot(c1,c1), dot(c2,c2)), vec3(1e-6));
  vNor = c0 * n.x + c1 * n.y + c2 * n.z;
  float k = aCol.a;
  vec3 col = aCol.rgb;
  if (k > 0.5 && k < 1.5) col *= t1.rgb; else if (k > 1.5 && k < 2.5) col *= t2.rgb;
  vCol = vec4(col, k > 2.5 ? 1.0 : 0.0);
  vPos = w; vFx = fxv;
  vSh = uSun * vec4(w + normalize(vNor + 1e-5) * 1.9, 1.0);
  vec4 g = uVP * vec4(w, 1.0);
  g.x += sin(g.y / max(g.w, 1.0) * 11.0 + uWarp.y * 6.0) * uWarp.x * g.w;   // Albtraum: das Bild wabert
  gl_Position = g;
}"""

    private const val LIGHT = """
uniform vec3 uEye; uniform vec3 uFog; uniform vec3 uSunCol; uniform vec3 uSky; uniform vec3 uGround; uniform float uFogFar; uniform float uShadowOn;
uniform sampler2DShadow uShadow;
uniform vec3 uSunDir;
float shade(vec4 s) {
  if (uShadowOn < 0.5) return 1.0;
  vec3 p = s.xyz * 0.5 + 0.5;
  if (p.x < 0.0 || p.x > 1.0 || p.y < 0.0 || p.y > 1.0 || p.z > 1.0) return 1.0;
  float e = 1.0 / 1536.0, a = 0.0;
  a += texture(uShadow, vec3(p.xy + vec2(-e, -e), p.z - 0.0012)); a += texture(uShadow, vec3(p.xy + vec2(e, -e), p.z - 0.0012));
  a += texture(uShadow, vec3(p.xy + vec2(-e, e), p.z - 0.0012)); a += texture(uShadow, vec3(p.xy + vec2(e, e), p.z - 0.0012));
  return a * 0.25;
}
vec3 lit(vec3 col, vec3 n, vec3 pos, float sh) {
  vec3 v = normalize(uEye - pos), L = normalize(uSunDir);
  float d = smoothstep(-0.08, 0.55, dot(n, L)) * sh;
  vec3 amb = mix(uGround, uSky, n.y * 0.5 + 0.5);
  float rim = pow(1.0 - max(0.0, dot(n, v)), 3.0) * (0.35 + 0.65 * max(0.0, n.y + 0.3));
  float spec = pow(max(0.0, dot(n, normalize(L + v))), 36.0) * 0.22 * sh;
  return col * (amb + uSunCol * d) + uSky * rim * 0.28 + uSunCol * spec;
}
vec3 fogged(vec3 c, vec3 pos) { float f = clamp((distance(uEye, pos) - uFogFar * 0.62) / (uFogFar * 0.75), 0.0, 1.0); return mix(c, uFog, f * f); }
"""

    const val MODEL_FS = HEAD + LIGHT + """
in vec3 vPos; in vec3 vNor; in vec4 vCol; in vec4 vSh; in vec4 vFx;
uniform float uAlpha;
out vec4 o;
void main() {
  vec3 n = normalize(vNor);
  vec3 col = mix(vCol.rgb, vec3(0.62, 0.86, 0.98), vFx.x * 0.72);
  vec3 c = vCol.a > 0.5 ? vCol.rgb * 1.15 : lit(col, n, vPos, shade(vSh));
  c = mix(c, vec3(1.0), vFx.y);
  c += vCol.rgb * vFx.z;
  c = fogged(c, vPos);
  o = vec4(c, uAlpha);
}"""

    const val DEPTH_VS = HEAD + PLACE + "uniform mat4 uVP;\nvoid main() { gl_Position = uVP * vec4(place(), 1.0); }"
    const val DEPTH_FS = HEAD + "void main() {}"

    /** aPos.x = Winkel, aPos.y = Hoehe 0..1. Muss zu Funnel in Scene.kt passen. */
    const val STORM_VS = HEAD + """
layout(location=0) in vec3 aPos;
uniform mat4 uVP; uniform vec3 uBase; uniform vec3 uLean; uniform float uR, uH, uT, uShell, uSpin;
out vec3 vPos; out vec3 vNor; out float vU; out float vA;
vec3 at(float a, float u) {
  float w = a + uT * uSpin;
  float rr = uR * (0.26 + 0.98 * pow(u, 1.25)) * uShell;
  rr *= 1.0 + 0.055 * sin(u * 34.0 - uT * 9.0 + a) + 0.05 * sin(a * 3.0 + u * 7.0 + uT * 5.0) * u;
  if (u > 0.93) rr *= 1.0 + (u - 0.93) * 1.6;
  vec2 c = vec2(sin(uT * 3.6 + u * 5.2), cos(uT * 3.1 + u * 4.4)) * uR * 0.16 * (0.25 + u) + uLean.xy * u * u * uR * 1.1;
  return uBase + vec3(cos(w) * rr + c.x, u * uH, sin(w) * rr + c.y);
}
void main() {
  float a = aPos.x, u = aPos.y;
  vec3 p = at(a, u);
  vec3 da = at(a + 0.05, u) - at(a - 0.05, u), du = at(a, min(1.0, u + 0.012)) - at(a, max(0.0, u - 0.012));
  vNor = normalize(cross(du, da)); vPos = p; vU = u; vA = a;
  gl_Position = uVP * vec4(p, 1.0);
}"""

    const val STORM_FS = HEAD + LIGHT + """
in vec3 vPos; in vec3 vNor; in float vU; in float vA;
uniform float uT, uRage, uCut;
out vec4 o;
float hash(vec2 p) { return fract(sin(dot(p, vec2(41.3, 289.1))) * 43758.5); }
float noise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1,0)), f.x), mix(hash(i + vec2(0,1)), hash(i + vec2(1,1)), f.x), f.y); }
void main() {
  // Winkel als Kreis, damit an der Naht nichts springt
  float k = vA / 6.2831853;
  float s = fract(vU * 7.0 + k * 2.0);
  vec2 q = vec2(cos(vA), sin(vA)) * 1.7;
  float grain = noise(q * 2.0 + vec2(vU * 13.0, vU * 5.0)) * 0.6 + noise(q * 5.0 + vU * 31.0) * 0.4;
  if (uCut > 0.0) { float e = abs(s - 0.5) * 2.0; if (e + grain * 0.7 < uCut || vU < 0.05) discard; }
  vec3 dark = mix(vec3(0.20, 0.30, 0.36), vec3(0.24, 0.09, 0.42), uRage), mid = mix(vec3(0.42, 0.56, 0.60), vec3(0.50, 0.23, 0.78), uRage), hi = mix(vec3(0.84, 0.91, 0.90), vec3(0.96, 0.74, 1.0), uRage);
  float band = s + grain * 0.45;
  vec3 col = mix(dark, mid, smoothstep(0.30, 0.42, band)); col = mix(col, hi, smoothstep(0.98, 1.08, band));
  col = mix(col, mid, (1.0 - vU) * 0.25);
  vec3 n = normalize(vNor), v = normalize(uEye - vPos);
  bool inside = dot(n, v) < 0.0;
  if (inside) { n = -n; col = mix(dark * 0.55, col * 0.6, smoothstep(0.75, 1.0, vU)); }
  vec3 c = lit(col, n, vPos, 1.0);
  if (uCut > 0.0) c = mix(c, hi, 0.35);
  c += vec3(0.6, 0.25, 0.95) * uRage * 0.16;
  o = vec4(fogged(c, vPos), 1.0);
}"""

    const val BACK_VS = HEAD + "layout(location=0) in vec3 aPos; out vec2 vP;\nvoid main() { vP = aPos.xy; gl_Position = vec4(aPos.xy, 0.999, 1.0); }"
    /** uMode 0: Himmel. 1: rotierende Strahlen ueber abgedunkelter Welt. */
    const val BACK_FS = HEAD + """
in vec2 vP; uniform vec3 uTop; uniform vec3 uMid; uniform vec3 uLow; uniform float uMode, uT, uAlpha, uAspect;
out vec4 o;
void main() {
  if (uMode < 0.5) {
    float y = vP.y * 0.5 + 0.5;
    vec3 c = y > 0.5 ? mix(uMid, uTop, smoothstep(0.5, 1.0, y)) : mix(uLow, uMid, smoothstep(0.0, 0.5, y));
    o = vec4(c, 1.0);
  } else {
    vec2 p = vec2(vP.x * uAspect, vP.y - 0.02);
    float a = atan(p.y, p.x) / 6.2831853 * 11.0 + uT * 0.12;
    float ray = smoothstep(0.46, 0.50, abs(fract(a) - 0.5) * 2.0);
    float g = 1.0 - smoothstep(0.0, 1.3, length(p));
    o = vec4(mix(uLow, uTop, ray) + uMid * g * 0.55, uAlpha);
  }
}"""
}
