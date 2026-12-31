package com.taynotfound.maehnado.gl

import com.taynotfound.maehnado.Era
import com.taynotfound.maehnado.Theme
import com.taynotfound.maehnado.gl.Builder.Companion.LIGHT
import com.taynotfound.maehnado.gl.Builder.Companion.OWN
import com.taynotfound.maehnado.gl.Builder.Companion.TINT1
import com.taynotfound.maehnado.gl.Builder.Companion.TINT2
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Alle 3D-Modelle, komplett im Code gebaut. Massstab wie in der Simulation (Haus 60 breit, Mensch 25 hoch),
 * y zeigt nach oben, z zum Betrachter. Figuren schauen Richtung +z.
 */
enum class Model(val make: Builder.() -> Unit) {
    // ---------------------------------------------------------------- Bausteine
    CUBE({ soft(0f, 0f, 0f, .5f, .5f, .5f, .08f, W, TINT1) }),
    PUFF({ ball(0f, 0f, 0f, 1f, 1f, 1f, W, TINT1, 12, 8) }),
    ICE_CUBE({ soft(0f, 17f, 0f, 11f, 18f, 10f, 3f, 0xBFE9FA.c) }),
    PUDDLE({ cyl(0f, 0f, 1f, 1f, 0f, .7f, W, TINT1, 22); cyl(.82f, .5f, .3f, .3f, 0f, .7f, W, TINT1, 12); cyl(-.9f, -.42f, .22f, .22f, 0f, .7f, W, TINT1, 12) }),
    RUBBLE({
        box(-.5f, 0f, -.5f, .5f, .02f, .5f, 0x6E6460.c)
        for (k in 0 until 17) { val x = sin(k * 2.4f) * .42f; val z = cos(k * 1.7f) * .4f; at(x, .04f, z) { m.ry(k * 1.3f); m.rx(k * .4f); val s = .05f + k % 4 * .018f; box(-s, -s * .7f, -s * .7f, s, s * .8f, s * .7f, if (k % 3 == 0) 0x9A9298.c else W, if (k % 3 == 0) OWN else TINT1) } }
    }),

    // ---------------------------------------------------------------- Menschen
    PERSON({ person(SKIN) }),
    /** Einwohner: Rumpf mit Hemd und Hose, Kopf mit Haut und Haar, dazu Bein und Arm. Kleidung: gl/Folk.kt */
    BODY({ soft(0f, 13f, 0f, 4.6f, 5.4f, 3.2f, 2.4f, W, TINT1); soft(0f, 8.2f, 0f, 4.2f, 1.6f, 3f, 1.4f, W, TINT2) }),
    HEAD({ head(W, TINT1) }),
    TROUSER({ soft(0f, -3.6f, 0f, 1.6f, 4f, 1.6f, 1.2f, W, TINT1); soft(0f, -7.2f, .9f, 1.8f, 1f, 2.7f, .9f, DARK) }),
    SLEEVE({ soft(0f, -3f, 0f, 1.4f, 3.8f, 1.4f, 1.1f, W, TINT1); ball(0f, -7.2f, 0f, 1.6f, 1.6f, 1.6f, W, TINT2, 7, 5) }),
    DEVIL({
        person(0xD8402E.c)
        for (s in SIDES) tube(floatArrayOf(s * 3f, 27f, 0f, 1.3f, s * 4.8f, 31f, 0f, 1f, s * 4f, 34f, .6f, .3f), 0x3A2430.c, seg = 6)
        tube(floatArrayOf(0f, 8f, -3f, .7f, 1f, 6f, -8f, .6f, 0f, 12f, -11f, .5f), 0xD8402E.c, seg = 5); at(0f, 12f, -11f) { cyl(0f, 0f, 2f, 0f, 0f, 3.6f, 0x3A2430.c, seg = 6) }
    }),
    GLASS_BOWL({ ball(0f, 23.4f, 0f, 9f, 9f, 9f, 0xDDF3FB.c, seg = 14, rings = 9) }),
    BACKPACK({ soft(0f, 14f, -4.6f, 4f, 5f, 2.2f, 1.2f, 0xF4F7F8.c); at(0f, 16.8f, 0f) { m.rx(1.57f); torus(5.6f, 1f, 0xC9D2D6.c, seg = 14, side = 5) } }),
    CHEF({ cyl(0f, 0f, 5f, 5.2f, 27f, 31f, 0xFFFFFF.c, seg = 12); for (k in 0..4) ball(cos(k * 1.257f) * 3.4f, 33f, sin(k * 1.257f) * 3.4f, 3.6f, 3.2f, 3.6f, 0xFFFFFF.c, seg = 8, rings = 5) }),
    COP({ cyl(0f, 0f, 5.6f, 6.6f, 26.4f, 30.4f, 0x24406E.c, seg = 14); soft(0f, 26.8f, 5.6f, 4f, .5f, 2.6f, .4f, DARK); ball(0f, 28.6f, 6.2f, 1.2f, 1.4f, .5f, 0xFFC91F.c, seg = 7, rings = 5); soft(0f, 21.4f, 5.6f, 3f, .8f, .7f, .6f, 0x5A3A24.c) }),
    BANDAGE({ for (k in 0..4) at(0f, 9f + k * 4.6f, 0f) { m.rx(1.57f); m.ry(.12f * (k % 3 - 1)); torus(if (k > 2) 5.6f else 4.4f, .95f, 0xF3EAD2.c, seg = 14, side = 5) }; tube(floatArrayOf(4f, 26f, -3f, .8f, 9f, 24f, -6f, .7f, 13f, 27f, -8f, .4f), 0xF3EAD2.c, seg = 5) }),
    CROWN({ cyl(0f, 0f, 4.6f, 5f, 27f, 30f, 0xFFC91F.c, seg = 12); for (k in 0..5) at(cos(k * 1.047f) * 4.6f, 29.6f, sin(k * 1.047f) * 4.6f) { cyl(0f, 0f, 1.3f, 0f, 0f, 4f, 0xFFC91F.c, seg = 5); ball(0f, 4.2f, 0f, .8f, .8f, .8f, 0xE8455A.c, seg = 5, rings = 4) } }),
    /** Mit Rollator, Dutt und Handtasche. */
    OMA({
        cyl(0f, 0f, 6.6f, 4f, 1.6f, 17f, 0x7E5AA8.c, seg = 14); for (k in 0..6) ball(cos(k * .9f) * 5.6f, 5f + k % 3 * 3.4f, sin(k * .9f) * 5.2f, 1f, 1f, .8f, 0xF6C9E0.c, seg = 5, rings = 4)
        ball(0f, 22f, 1f, 5.2f, 5.4f, 5f, SKIN, seg = 14, rings = 9); ball(0f, 24.4f, -.6f, 5.7f, 4.2f, 5.2f, 0xDCDCE4.c, seg = 12, rings = 7); ball(0f, 29.4f, -1.4f, 2.9f, 2.7f, 2.9f, 0xDCDCE4.c, seg = 9, rings = 6)
        for (s in SIDES) { at(s * 2.1f, 22.4f, 6f) { torus(1.7f, .35f, 0xFFC91F.c, seg = 10, side = 4) }; ball(s * 2.1f, 22.4f, 5.6f, .8f, 1f, .5f, DARK, seg = 6, rings = 4); at(s * 2.1f, 24.8f, 5.6f) { m.rz(s * .4f); soft(0f, 0f, 0f, 1.8f, .45f, .5f, .3f, 0x9A9298.c) }; soft(s * 2.4f, .8f, 1.4f, 1.8f, .9f, 3f, .8f, DARK) }
        soft(0f, 19f, 5.4f, 1.6f, .45f, .5f, .3f, 0xC2303E.c)
        for (s in SIDES) { tube(floatArrayOf(s * 6f, 0f, 14f, .6f, s * 6f, 11f, 10f, .6f), 0xC9D2D6.c, seg = 5); tube(floatArrayOf(s * 6f, 0f, 6f, .6f, s * 6f, 11f, 10f, .6f), 0xC9D2D6.c, seg = 5); for (z in floatArrayOf(6f, 14f)) at(s * 6f, 1.4f, z) { m.ry(1.57f); torus(1.1f, .6f, DARK, seg = 8, side = 4) } }
        soft(0f, 7f, 10.4f, 5.4f, 2.4f, 2.6f, .8f, 0x9A6A3C.c); tube(floatArrayOf(-4f, 15f, 1f, 1.3f, -6f, 11.4f, 9.6f, 1.2f), 0x7E5AA8.c, seg = 6)
    }),
    HANDBAG({ tube(floatArrayOf(0f, 0f, 0f, 1.4f, 0f, 7f, 0f, 1.2f), 0x7E5AA8.c, seg = 6); at(0f, 13f, 0f) { soft(0f, 0f, 0f, 4.6f, 3.6f, 2f, 1f, 0xC2303E.c); box(-1.4f, 1f, 2f, 1.4f, 2.4f, 2.6f, 0xFFC91F.c); at(0f, -4.6f, 0f) { torus(2f, .5f, 0xC2303E.c, seg = 10, side = 4) } } }),
    COW({
        soft(0f, 16f, 0f, 8f, 7f, 13f, 5f, 0xFFFFFF.c); for (k in 0..5) ball(sin(k * 2.4f) * 6.4f, 17f + cos(k * 1.7f) * 4.6f, -9f + k * 3.7f, 3.4f, 3f, 3.6f, DARK, seg = 8, rings = 6)
        for (x in SIDES) for (z in floatArrayOf(-8.6f, 8.6f)) { soft(x * 4.6f, 5.4f, z, 1.9f, 5.4f, 1.9f, 1.2f, 0xFFFFFF.c); soft(x * 4.6f, 1.2f, z, 2.1f, 1.2f, 2.3f, .6f, DARK) }
        ball(0f, 9.6f, -5f, 3.6f, 2.8f, 3.6f, 0xF7A6B4.c, seg = 9, rings = 6); for (x in SIDES) for (z in floatArrayOf(-6.4f, -3.6f)) cyl(x * 1.5f, z, .5f, .7f, 5.6f, 8f, 0xF08A9C.c, seg = 5)
        soft(0f, 23f, 15.4f, 5f, 5f, 5.4f, 3f, 0xFFFFFF.c); soft(0f, 20.6f, 20.4f, 4.6f, 3.2f, 2.8f, 2f, 0xF7A6B4.c)
        for (x in SIDES) { ball(x * 1.8f, 21.4f, 23f, .8f, 1f, .4f, 0x8E4A58.c, seg = 6, rings = 4); ball(x * 3.4f, 25.6f, 19.6f, 1.8f, 2.2f, 1.2f, 0xFFFFFF.c, seg = 8, rings = 6); ball(x * 3.2f, 25.4f, 20.6f, .9f, 1.2f, .5f, DARK, seg = 6, rings = 4); tube(floatArrayOf(x * 3f, 27f, 14f, 1.2f, x * 5.4f, 30f, 14f, .9f, x * 5f, 32.6f, 14.6f, .3f), 0xE8DCC0.c, seg = 6); at(x * 6.6f, 25f, 13.6f) { m.rz(x * .3f); ball(0f, 0f, 0f, 3.2f, 1.5f, 1.6f, DARK, seg = 8, rings = 5) } }
        tube(floatArrayOf(0f, 21f, -12.6f, .8f, 0f, 24f, -16f, .6f, 1f, 14f, -17.4f, .5f), 0xFFFFFF.c, seg = 5); ball(1f, 13f, -17.4f, 1.4f, 2f, 1.4f, DARK, seg = 6, rings = 4)
        at(0f, 15.4f, 18.6f) { torus(1.4f, .5f, 0x7A4526.c, seg = 8, side = 4); cyl(0f, 0f, 2.6f, 1.4f, -5f, -.8f, 0xFFC91F.c, seg = 9) }
    }),
    TICKET({ box(-6f, -8f, -.4f, 6f, 8f, .4f, 0xFFF6D8.c); for (z in SIDES) { box(-4.6f, 4f, z * .3f - .3f, 4.6f, 6.4f, z * .3f + .3f, 0xD8222A.c); for (k in 0..3) box(-4.6f, 2f - k * 2.4f, z * .3f - .3f, if (k == 3) 0f else 4.6f, 3f - k * 2.4f, z * .3f + .3f, DARK) } }),
    CORAL({ for (k in 0..4) { val a = k * 1.257f; tube(floatArrayOf(0f, 0f, 0f, 2.8f, cos(a) * 5f, 12f, sin(a) * 5f, 2.2f, cos(a) * 9f, 24f + k % 3 * 5f, sin(a) * 8f, 1.6f), W, TINT1, 7); ball(cos(a) * 9f, 25f + k % 3 * 5f, sin(a) * 8f, 2.6f, 2.6f, 2.6f, W, TINT1, 7, 5); ball(cos(a + .7f) * 6f, 15f, sin(a + .7f) * 6f, 1.8f, 3.4f, 1.8f, W, TINT1, 6, 5) } }),
    FLAG({ cyl(0f, 0f, 3f, 1f, 0f, 2f, 0x6E6A78.c, seg = 8); cyl(0f, 0f, .8f, .8f, 0f, 38f, 0xF4F7F8.c, seg = 6); for (k in 0..3) soft(3.4f + k * 5f, 31f + sin(k * 1.4f) * .8f, sin(k * 1.4f) * 1.2f, 2.9f, 6f, .5f, .4f, W, TINT1); at(11f, 31f, 2f) { ball(0f, 0f, 0f, 2.6f, 3f, .8f, 0xFFFFFF.c, seg = 8, rings = 5); for (s in SIDES) tube(floatArrayOf(s * 1.2f, 2.4f, 0f, .6f, s * 2.6f, 5f, 0f, .3f), 0xFFFFFF.c, seg = 5) } }),
    FLAME({ for (k in 0..4) { val a = k * 1.257f; ball(cos(a) * 6f, 1.4f, sin(a) * 6f, 3f, 2.4f, 3f, 0x3A2430.c, seg = 7, rings = 5) }; for ((r, h, c) in arrayOf(Triple(7f, 30f, 0xF0501E.c), Triple(5f, 21f, 0xFFA51F.c))) for (k in 0..2) at(cos(k * 2.1f) * 3f, 1f, sin(k * 2.1f) * 3f + (if (r < 6f) 2.4f else 0f)) { m.rz((k - 1) * .16f); lathe(floatArrayOf(0f, 0f, r * .8f, h * .14f, r * .7f, h * .4f, r * .3f, h * .72f, 0f, h * (1f - k * .1f)), 8, c, LIGHT) } }),
    LOLLY({ cyl(0f, 0f, 1.2f, 1.2f, 0f, 24f, 0xFFFFFF.c, seg = 7); at(0f, 32f, 0f) { m.rx(1.5708f); cyl(0f, 0f, 11f, 11f, -2f, 2f, W, TINT1, 20) }; for (s in SIDES) at(0f, 32f, s * 1.8f) { torus(8f, 1.3f, 0xFFFFFF.c, seg = 18, side = 5); torus(4f, 1.3f, 0xFFFFFF.c, seg = 14, side = 5) } }),
    SHELL_HOUSE({
        ball(0f, 6f, 0f, 29f, 27f, 23f, W, TINT1, 20, 12); for (k in 0..6) at(0f, 3f, 0f) { m.ry(-1.35f + k * .45f); tube(floatArrayOf(0f, 0f, 24f, 2f, 0f, 20f, 18f, 1.8f, 0f, 31f, 4f, 1.4f), W, TINT2, 6) }
        at(-7f, 32f, -4f) { m.rz(.3f); lathe(floatArrayOf(11f, 0f, 8f, 6f, 9f, 7f, 5f, 13f, 6f, 14f, 0f, 24f), 12, W, TINT2) }
        soft(0f, 10f, 22f, 6f, 10f, 3f, 2.6f, 0xFFFFFF.c); soft(0f, 9f, 24f, 4.4f, 8.6f, 2f, 2f, W, TINT2); for (s in SIDES) at(s * 14f, 16f, 18.6f) { m.ry(s * .5f); torus(4.6f, 1.3f, 0xFFC91F.c, seg = 14, side = 6); m.rx(1.5708f); cyl(0f, 0f, 4.4f, 4.4f, -.6f, .6f, 0xFFE28A.c, LIGHT, 12) }
    }),
    CAKE_HOUSE({
        cyl(0f, 0f, 29f, 29f, 0f, 17f, W, TINT1, 24); cyl(0f, 0f, 29.6f, 29.6f, 7f, 10f, W, TINT2, 24); cyl(0f, 0f, 30f, 30f, 16f, 19f, 0xFFFFFF.c, seg = 24); for (k in 0..13) { val a = k * .4488f; ball(cos(a) * 28f, 15f, sin(a) * 28f, 3.4f, 3f + k % 3 * 1.4f, 3.4f, 0xFFFFFF.c, seg = 7, rings = 5) }
        cyl(0f, 0f, 19f, 19f, 19f, 32f, W, TINT1, 20); cyl(0f, 0f, 20f, 20f, 31f, 34f, W, TINT2, 20); for (k in 0..8) { val a = k * .698f; ball(cos(a) * 18f, 34f, sin(a) * 18f, 3f, 3f, 3f, 0xFFFFFF.c, seg = 7, rings = 5) }
        ball(0f, 38f, 0f, 5f, 5f, 5f, 0xD8222A.c, seg = 11, rings = 8); tube(floatArrayOf(0f, 42f, 0f, .5f, 2f, 48f, 0f, .4f), 0x5E9A45.c, seg = 5)
        soft(0f, 8f, 28f, 5f, 8f, 2.4f, 2f, 0x7A4526.c); ball(2.4f, 8f, 30.6f, .9f, .9f, .9f, 0xFFC91F.c, seg = 6, rings = 4); for (s in SIDES) at(s * 15f, 10f, 24.6f) { m.ry(s * .55f); soft(0f, 0f, 0f, 4.4f, 4.4f, 1.2f, 1f, 0xFFFFFF.c); soft(0f, 0f, .6f, 3.2f, 3.2f, 1.2f, .8f, GLASS) }
    }),
    ZOMBIE({ person(0x8FB56A.c); soft(3f, 14f, 3f, 1.6f, 1.6f, .6f, .4f, 0x5B3C2C.c); ball(-2.4f, 27.6f, 2.6f, 2f, 1.2f, 1.8f, 0xF7A6B4.c, seg = 8, rings = 5) }),
    /** Schaut nach +z, Schwanz hinten. TINT1 Fell. */
    SQUIRREL({
        ball(0f, 6f, 0f, 3.4f, 4.4f, 4f, W, TINT1, 10, 7); ball(0f, 6f, 2.4f, 2.2f, 3.4f, 2f, 0xF7E3C4.c, seg = 8, rings = 6); ball(0f, 12f, 1.6f, 3.3f, 3f, 3.4f, W, TINT1, 10, 7); ball(0f, 11.2f, 4.8f, .8f, .7f, .7f, DARK, seg = 6, rings = 4)
        for (s in SIDES) { ball(s * 1.7f, 13f, 4f, 1f, 1.2f, .7f, 0xFFFFFF.c, seg = 7, rings = 5); ball(s * 1.7f, 13f, 4.6f, .5f, .7f, .4f, DARK, seg = 6, rings = 4); at(s * 2.2f, 14.6f, .6f) { m.rz(-s * .3f); cyl(0f, 0f, 1.2f, 0f, 0f, 3.6f, W, TINT1, 6) }; ball(s * 2.2f, 1.4f, 1.6f, 1.6f, 1.4f, 2.8f, W, TINT1, 7, 5); tube(floatArrayOf(s * 2.8f, 8f, 1f, 1f, s * 2f, 7.4f, 5f, .8f), W, TINT1, 5) }
        ball(0f, 7.8f, 6f, 1.8f, 2f, 1.8f, 0x9A6232.c, seg = 8, rings = 6); ball(0f, 9.2f, 6f, 1.9f, .9f, 1.9f, 0x5B3C2C.c, seg = 8, rings = 5)
        tube(floatArrayOf(0f, 3f, -3f, 1.6f, 0f, 7f, -7f, 3f, 0f, 14f, -7.4f, 3.6f, 0f, 19f, -5f, 3f, 0f, 19f, -2f, 1f), W, TINT1, 8)
    }),
    HELMET({ ball(0f, 14f, 1.2f, 3.9f, 2.8f, 4f, 0x5E7A3C.c, seg = 10, rings = 6); cyl(0f, 1.2f, 4.4f, 4.2f, 13f, 14f, 0x4A6230.c, seg = 12) }),
    /** Hoerner und Heiligenschein, falsch herum. Sitzt auf dem Ziegenkopf. */
    DEMON_HORNS({ for (s in SIDES) tube(floatArrayOf(s * 2.6f, 5f, -1f, 1.6f, s * 8f, 8f, -3f, 1.4f, s * 10f, 14f, -1f, 1f, s * 7f, 18f, 1f, .3f), 0x2B1C22.c, seg = 7); at(0f, 1.6f, 6.4f) { for (k in 0..4) { val a = k * 2.513f + 1.571f; val b = a + 2.513f; tube(floatArrayOf(cos(a) * 1.8f, sin(a) * 1.8f, 0f, .22f, cos(b) * 1.8f, sin(b) * 1.8f, 0f, .22f), 0xFF5A2E.c, LIGHT, 4) } } }),
    PENTAGRAM({ m.rx(1.5708f); torus(1f, .035f, 0xFF4A2A.c, LIGHT, 28, 4); for (k in 0..4) { val a = k * 2.513f + 1.571f; val b = a + 2.513f; tube(floatArrayOf(cos(a), sin(a), 0f, .03f, cos(b), sin(b), 0f, .03f), 0xFF4A2A.c, LIGHT, 4) } }),
    SPIDER({
        ball(0f, 9f, -8f, 8f, 7f, 9.4f, W, TINT1, 14, 9); ball(0f, 8f, 4f, 5f, 4.6f, 5f, W, TINT1, 12, 8); for (k in 0..2) ball(0f, 15.6f - k * .6f, -5f - k * 4f, 2.4f - k * .4f, .9f, 1.6f, 0xFFC91F.c, seg = 7, rings = 4)
        for (s in SIDES) { for (k in 0..1) { ball(s * (1.6f + k * 1.8f), 10.4f + k * 1.2f, 8f - k, 1.5f - k * .4f, 1.6f - k * .4f, 1f, 0xFFFFFF.c, seg = 7, rings = 5); ball(s * (1.6f + k * 1.8f), 10.4f + k * 1.2f, 8.8f - k, .7f, .8f, .5f, DARK, seg = 6, rings = 4) }; ball(s * 1.6f, 4.8f, 8.6f, .9f, 1.8f, .9f, 0xF1F5F6.c, seg = 6, rings = 4)
            for (k in 0..3) { val z = 7f - k * 4f; val f = 9f - k * 6f; tube(floatArrayOf(s * 4f, 8f, z, 1.3f, s * 11f, 17f, z + f * .5f, 1.1f, s * 18f, 6f, z + f, .9f, s * 20f, 0f, z + f * 1.1f, .6f), W, TINT1, 6); soft(s * 20f, 1f, z + f * 1.1f + 1f, 1.6f, 1.2f, 2.4f, .8f, 0xD8222A.c) } }
    }),
    /** Glibber mit Gesicht, TINT1. */
    BLOB({ lathe(floatArrayOf(17f, 0f, 18f, 3f, 14f, 9f, 13f, 15f, 9f, 22f, 0f, 25f), 18, W, TINT1); for (k in 0..5) ball(cos(k * 1.047f) * 14f, 3f, sin(k * 1.047f) * 14f, 5.4f, 4f, 5.4f, W, TINT1, 9, 6); for (s in SIDES) { ball(s * 4.6f, 16f, 10.6f, 3.3f, 3.7f, 2f, 0xFFFFFF.c, seg = 10, rings = 7); ball(s * 4.6f, 16f, 12.2f, 1.4f, 1.8f, .8f, DARK, seg = 7, rings = 5) }; ball(0f, 8.4f, 13f, 5f, 2.4f, 2.4f, 0x5A1020.c, seg = 10, rings = 6); ball(-6f, 24f, 0f, 2.2f, 2.2f, 2.2f, 0xFFFFFF.c, seg = 8, rings = 6) }),
    TOMATO({ ball(0f, 14f, 0f, 17f, 14f, 16f, 0xE03A22.c, seg = 18, rings = 11); for (k in 0..4) { val a = k * 1.257f; tube(floatArrayOf(0f, 27.4f, 0f, 1.8f, cos(a) * 7f, 28.4f, sin(a) * 7f, 1.4f, cos(a) * 11f, 25f, sin(a) * 11f, .3f), 0x4E8A3C.c, seg = 5) }; cyl(0f, 0f, 1.6f, 1.2f, 27f, 33f, 0x4E8A3C.c, seg = 6); for (s in SIDES) { ball(s * 5.4f, 17f, 14f, 3.4f, 3.8f, 2f, 0xFFFFFF.c, seg = 10, rings = 7); ball(s * 5f, 17f, 15.7f, 1.4f, 1.8f, .8f, DARK, seg = 7, rings = 5); at(s * 5.4f, 21.6f, 14.4f) { m.rz(s * .45f); soft(0f, 0f, 0f, 3.4f, .8f, .8f, .6f, 0x5A1020.c) } }; ball(0f, 8f, 14f, 7f, 3f, 2.4f, 0x5A1020.c, seg = 12, rings = 6); for (k in -2..2) cone(k * 2.4f, 10.6f, 16f, 1.2f, -3f) }),
    MARTIAN({
        soft(0f, 11f, 0f, 4.4f, 6.4f, 3f, 2.2f, 0xC9D2D6.c); soft(0f, 11f, 3f, 1f, 5f, .4f, .3f, 0xD8222A.c); for (s in SIDES) { soft(s * 2.2f, 2.8f, 0f, 1.6f, 3f, 2f, 1f, 0xC9D2D6.c); tube(floatArrayOf(s * 4f, 15f, 0f, 1.4f, s * 8f, 11f, 4f, 1.2f), 0xC9D2D6.c, seg = 6) }
        ball(0f, 23f, 0f, 5f, 5f, 4.6f, 0x9FCB7A.c, seg = 12, rings = 8); ball(0f, 28.4f, -1f, 7.6f, 5.4f, 7f, 0xF08FB0.c, seg = 14, rings = 9); for (k in 0..4) ball(sin(k * 1.9f) * 4f, 32f, cos(k * 1.9f) * 4f - 1f, 2.4f, 1.6f, 3f, 0xE57A9E.c, seg = 7, rings = 5)
        for (s in SIDES) { ball(s * 2.6f, 23.6f, 3.6f, 2.5f, 2.7f, 1.9f, 0xFFF1C0.c, seg = 9, rings = 6); ball(s * 2.6f, 23.6f, 5.2f, 1f, 1.2f, .6f, 0xD8222A.c, seg = 6, rings = 4) }; soft(0f, 19.6f, 4f, 2.6f, .8f, .8f, .5f, 0xFFFFFF.c)
        cyl(8f, 4f, 1f, 1.6f, 10f, 18f, 0x5CB8A8.c, seg = 7); ball(8f, 19f, 4f, 2f, 2f, 2f, 0xFF5A2E.c, LIGHT, 8, 6)
    }),
    CLOWN({ ball(0f, 22f, 6.2f, 2.1f, 2.1f, 2.1f, 0xD8222A.c, seg = 9, rings = 6); for (s in SIDES) { ball(s * 6f, 25f, -1f, 3.8f, 4f, 4f, 0xF08A24.c, seg = 9, rings = 6); ball(s * 6.6f, 28.6f, -1f, 2.8f, 2.8f, 2.8f, 0xF08A24.c, seg = 8, rings = 5); soft(s * 2.6f, 1f, 3f, 2.4f, 1.4f, 5f, 1.1f, 0xD8222A.c) }; for (k in 0..9) ball(cos(k * .628f) * 5f, 18f, sin(k * .628f) * 4.4f, 1.8f, 1f, 1.8f, 0xFFC91F.c, seg = 6, rings = 4); cyl(0f, 0f, 3f, 0f, 29f, 37f, 0x8D4FD0.c, seg = 9); ball(0f, 37f, 0f, 1.4f, 1.4f, 1.4f, 0xFFFFFF.c, seg = 7, rings = 5)
        cyl(11f, 6f, 1f, 2f, 8f, 16f, 0xFFFFFF.c, seg = 7); ball(11f, 20f, 6f, 5f, 5.4f, 5f, 0xFF9CC8.c, seg = 10, rings = 7) }),
    BEAR({
        soft(0f, 15f, -2f, 9f, 8f, 13f, 6f, W, TINT1); for (x in SIDES) for (z in floatArrayOf(-10f, 7f)) { soft(x * 5.6f, 5f, z, 3f, 5.4f, 3.2f, 2f, W, TINT1); soft(x * 5.6f, 1.2f, z + 1.4f, 3f, 1.3f, 3.6f, 1f, 0x3A2A22.c) }
        ball(0f, 23f, 13f, 7.4f, 7f, 7f, W, TINT1, 14, 9); ball(0f, 20.6f, 19f, 3.8f, 3f, 3.6f, 0xD8B48A.c, seg = 10, rings = 7); ball(0f, 22.4f, 22f, 1.7f, 1.2f, 1f, DARK, seg = 8, rings = 5); ball(0f, 21f, 22.6f, 2.6f, 1.2f, .9f, 0xFFFFFF.c, seg = 8, rings = 5)
        for (s in SIDES) { ball(s * 5.6f, 29f, 11f, 2.6f, 2.6f, 1.6f, W, TINT1, 8, 6); ball(s * 3f, 25.4f, 18f, 2.2f, 2.5f, 1.4f, 0xFFFFFF.c, seg = 9, rings = 6); ball(s * 3f + .4f, 25.6f, 19.3f, .7f, .9f, .4f, DARK, seg = 6, rings = 4) }; soft(0f, 17.4f, 19f, 2.6f, .8f, 1.4f, .6f, 0x5A1020.c)
    }),
    SNAKE({ tube(floatArrayOf(0f, 3f, -22f, .6f, 9f, 3f, -15f, 2.6f, -8f, 3f, -8f, 3.6f, 8f, 3.4f, -1f, 4f, -2f, 5f, 5f, 4f, 0f, 14f, 6f, 3.8f, 0f, 22f, 7f, 3.6f), W, TINT1, 10); ball(0f, 24f, 10f, 5f, 3.8f, 6.6f, W, TINT1, 12, 8); for (s in SIDES) { ball(s * 2.8f, 27f, 12f, 1.7f, 1.9f, 1.4f, 0xFFE45C.c, seg = 8, rings = 6); ball(s * 2.9f, 27f, 13.2f, .4f, 1.3f, .4f, DARK, seg = 6, rings = 4); cone(s * 2f, 22f, 15f, .8f, -3.4f) }; tube(floatArrayOf(0f, 23f, 15f, .5f, 0f, 22f, 20f, .4f, 1.6f, 22.6f, 23f, .2f), 0xD8222A.c, seg = 4); for (k in 0..3) ball(k % 2 * 8f - 4f, 6.4f, -11f + k * 4f, 2.4f, 1f, 2f, 0xFFC91F.c, seg = 7, rings = 4) }),
    KAIJU({
        lathe(floatArrayOf(9f, 4f, 11f, 10f, 9f, 20f, 5.6f, 30f, 0f, 34f), 14, W, TINT1); ball(0f, 14f, 5f, 7f, 10f, 6f, 0xD9D3A0.c, seg = 12, rings = 8); tube(floatArrayOf(0f, 8f, -7f, 6f, 0f, 4f, -16f, 4f, 4f, 3f, -25f, 2f, 8f, 4f, -31f, .4f), W, TINT1, 9)
        soft(0f, 35f, 3f, 5f, 4.4f, 6f, 2.4f, W, TINT1); soft(0f, 33f, 9f, 3.8f, 2.6f, 3f, 1.6f, W, TINT1); for (s in SIDES) { ball(s * 3.2f, 38f, 7f, 1.8f, 1.8f, 1.4f, 0xFFFFFF.c, seg = 8, rings = 6); ball(s * 3.2f, 38f, 8.2f, .7f, .9f, .5f, DARK, seg = 6, rings = 4); soft(s * 6.6f, 5f, 2f, 4f, 5.4f, 5f, 2.4f, W, TINT1); for (k in -1..1) cone(s * 6.6f + k * 2.4f, 1.2f, 8f, 1f, 2f); tube(floatArrayOf(s * 6f, 24f, 4f, 2f, s * 10f, 20f, 9f, 1.5f, s * 8f, 22f, 12f, .8f), W, TINT1, 6); cone(s * 1.8f, 31f, 11f, .8f, -2.4f) }
        for (k in 0..4) at(0f, 33f - k * 6f, -4f - k * 2.4f - (if (k > 3) 4f else 0f)) { m.rx(-.7f); cyl(0f, 0f, 2.6f, 0f, 0f, 7f - abs(k - 2f), 0x8FD0E8.c, LIGHT, 4) }
    }),
    MASK({ ball(0f, 23f, 1f, 5.9f, 6.2f, 5.6f, 0xF4EFE2.c, seg = 12, rings = 8); for (s in SIDES) ball(s * 2.2f, 24f, 6.2f, 1.4f, 1.6f, .8f, DARK, seg = 8, rings = 5); for (k in 0..5) ball((k % 3 - 1) * 1.7f, 20.6f - k / 3 * 1.6f, 6.1f, .45f, .45f, .4f, DARK, seg = 5, rings = 4); at(0f, 27f, 6f) { m.rz(.785f); soft(0f, 0f, 0f, 1f, 1f, .4f, .3f, 0xD8222A.c) } }),
    /** Hut, Ringe und lange Fingernaegel. */
    CLAWS({ cyl(0f, 0f, 9f, 9f, 27f, 28f, 0x5B3C2C.c, seg = 14); lathe(floatArrayOf(5.6f, 28f, 5f, 33f, 0f, 34f), 12, 0x5B3C2C.c); for (k in 0..2) at(0f, 10f + k * 3f, 0f) { m.rx(1.57f); torus(4.6f, .8f, 0x2E8B63.c, seg = 14, side = 5) }; for (k in 0..3) at(9f + k * 1.2f, 13f, 4f) { m.rx(1.9f); cyl(0f, 0f, .6f, 0f, 0f, 9f, 0xC9D2D6.c, seg = 4) } }),
    COAT({ lathe(floatArrayOf(6.4f, 3f, 5.4f, 12f, 4.6f, 18.6f), 12, 0xF4F7F8.c); for (s in SIDES) at(s * 2.4f, 23.4f, 5.6f) { torus(2f, .4f, DARK, seg = 10, side = 4) }; at(9f, 14f, 5f) { m.rx(-.6f); cyl(0f, 0f, 1.8f, 1.8f, 0f, 10f, 0x7CFF5A.c, LIGHT, 8); cyl(0f, 0f, .3f, .3f, 10f, 17f, 0xC9D2D6.c, seg = 4); cyl(0f, 0f, 2.6f, 2.6f, -1f, 0f, 0xF4F7F8.c, seg = 8) } }),
    /** Kuscheltier mit Riesenohren, TINT1. */
    CRITTER({ ball(0f, 8f, 0f, 6f, 8f, 5.4f, W, TINT1, 12, 8); ball(0f, 8f, 3f, 4f, 6f, 3.4f, 0xE9DDBB.c, seg = 10, rings = 7); ball(0f, 19f, 1f, 7f, 6f, 6f, W, TINT1, 12, 8); for (s in SIDES) { at(s * 6f, 20f, 0f) { m.rz(-s * 1.1f); cyl(0f, 0f, 3.6f, 0f, 0f, 14f, W, TINT1, 7); cyl(0f, 1.4f, 2.2f, 0f, 1f, 11f, 0xF7A6B4.c, seg = 6) }; ball(s * 3f, 20.6f, 5.6f, 2.4f, 2.6f, 1.6f, 0xFFE45C.c, seg = 9, rings = 6); ball(s * 3f, 20.6f, 7f, .6f, 1.7f, .5f, DARK, seg = 6, rings = 4); soft(s * 3f, 1f, 2.4f, 2f, 1.2f, 3f, .9f, W, TINT1) }; ball(0f, 16f, 6f, 4f, 1.6f, 1.6f, 0x5A1020.c, seg = 9, rings = 5); for (k in -1..1) cone(k * 2f, 17f, 7f, .8f, -2.4f) }),
    // ---------------------------------------------------------------- Versorgung
    MAST({ cyl(0f, 0f, 2.4f, 1.5f, 0f, 76f, 0x8A5A3A.c, seg = 8); box(-15f, 66f, -1.4f, 15f, 69f, 1.4f, 0x7A4A2E.c); box(-10f, 58f, -1.2f, 10f, 60.4f, 1.2f, 0x7A4A2E.c); for (x in floatArrayOf(-13f, 0f, 13f)) { cyl(x, 0f, 1.4f, 1.1f, 69f, 73f, 0xDDF3FB.c, seg = 7) }; box(-3f, 34f, 1.4f, 3f, 40f, 2.4f, 0xFFC91F.c); cyl(4f, 0f, 2.6f, 2.6f, 48f, 56f, 0x8D9AA0.c, seg = 9) }),
    HYDRANT({ cyl(0f, 0f, 4.4f, 4.4f, 0f, 2f, 0xB01820.c, seg = 12); cyl(0f, 0f, 3.2f, 3.2f, 2f, 12f, 0xD8222A.c, seg = 12); ball(0f, 12f, 0f, 3.6f, 3f, 3.6f, 0xD8222A.c, seg = 12, rings = 7); cyl(0f, 0f, 1f, 1f, 14f, 16.6f, 0xFFC91F.c, seg = 6); for (s in SIDES) at(s * 3f, 8.6f, 0f) { m.rz(s * -1.571f); cyl(0f, 0f, 1.7f, 1.7f, 0f, 2.4f, 0xFFC91F.c, seg = 8) } }),
    GASBOX({ soft(0f, 9f, 0f, 8f, 9f, 5f, 1.4f, 0xF2C53D.c); box(-6f, 4f, 4.8f, 6f, 15f, 5.6f, 0xE0A823.c); at(0f, 11f, 5.8f) { m.s(.13f, .13f, .13f); lathe(floatArrayOf(0f, -16f, 14f, -6f, 10f, 6f, 0f, 22f), 6, 0xE0402E.c) }; tube(floatArrayOf(-8f, 5f, 0f, 1.3f, -13f, 5f, 0f, 1.3f, -13f, 0f, 0f, 1.3f), 0xE0A823.c, seg = 6); tube(floatArrayOf(8f, 5f, 0f, 1.3f, 13f, 5f, 0f, 1.3f, 13f, 0f, 0f, 1.3f), 0xE0A823.c, seg = 6) }),
    POWER_PLANT({ box(-27f, 0f, -17f, 27f, 3f, 17f, 0x8D8790.c); soft(-12f, 14f, 0f, 13f, 12f, 12f, 2f, 0x9FB0B8.c); for (k in 0..3) box(-24.8f + k * 7f, 6f, 11.8f, -20.8f + k * 7f, 22f, 13f, 0x6F8088.c); for (x in floatArrayOf(10f, 21f)) { cyl(x, 0f, 4f, 3.4f, 3f, 30f, 0x6F8088.c, seg = 10); for (k in 0..3) cyl(x, 0f, 2.6f, 2.6f, 32f + k * 4f, 34f + k * 4f, 0xDDF3FB.c, seg = 9); cyl(x, 0f, 1f, 1f, 30f, 48f, 0x4A4450.c, seg = 6); ball(x, 50f, 0f, 2.4f, 2.4f, 2.4f, 0x9FE8FF.c, LIGHT, 8, 6) }; lathe(floatArrayOf(9f, 25f, 6f, 44f, 8f, 60f), 14, 0xF1F5F6.c); at(-12f, 16f, 12.6f) { box(-3f, -4f, 0f, 3f, 4f, .8f, 0xFFC91F.c); box(-.8f, -3f, .8f, .8f, 3f, 1.2f, DARK) } }),
    WATER_TOWER({ for (x in SIDES) for (z in SIDES) tube(floatArrayOf(x * 15f, 0f, z * 12f, 1.8f, x * 10f, 54f, z * 9f, 1.6f), 0x8D9AA0.c, seg = 6); for (y in floatArrayOf(18f, 38f)) for (z in SIDES) box(-14f, y, z * 11f - .8f, 14f, y + 1.8f, z * 11f + .8f, 0x8D9AA0.c); cyl(0f, 0f, 2f, 2f, 0f, 54f, 0x3FA7D6.c, seg = 8); cyl(0f, 0f, 19f, 19f, 54f, 78f, 0x3FA7D6.c, seg = 18); cyl(0f, 0f, 19.6f, 19.6f, 64f, 68f, 0xFFFFFF.c, seg = 18); cyl(0f, 0f, 20.6f, 0f, 78f, 91f, 0x2F6E8E.c, seg = 18) }),
    GAS_TANK({ for (x in SIDES) for (z in SIDES) cyl(x * 12f, z * 9f, 1.8f, 1.8f, 0f, 14f, 0x8D9AA0.c, seg = 6); ball(0f, 24f, 0f, 19f, 19f, 17f, 0xF4EFE2.c, seg = 18, rings = 12); at(0f, 24f, 0f) { m.rx(1.5708f); torus(18.4f, 1f, 0xE0A823.c, seg = 22, side = 5) }; cyl(0f, 0f, 3f, 3f, 42f, 46f, 0xE0A823.c, seg = 8); at(0f, 24f, 17f) { m.s(.4f, .4f, .1f); lathe(floatArrayOf(0f, -16f, 14f, -6f, 10f, 6f, 0f, 22f), 8, 0xE0402E.c) } }),
    DNA({ for (k in 0..11) { val a = k * .55f; for (s in SIDES) ball(cos(a) * 5f * s, k * 2.4f, sin(a) * 5f * s, 1.8f, 1.8f, 1.8f, if (s < 0) 0x7CF0C0.c else 0xFF8FA8.c, LIGHT, 7, 5); if (k % 2 == 0) tube(floatArrayOf(cos(a) * 5f, k * 2.4f, sin(a) * 5f, .6f, -cos(a) * 5f, k * 2.4f, -sin(a) * 5f, .6f), 0xFFFFFF.c, seg = 4) } }),
    MOUTH_FLAT({ soft(0f, 20f, 4.7f, 1.4f, .35f, .4f, .2f, 0x7A2E2A.c) }),
    MOUTH_OPEN({ ball(0f, 19.7f, 4.5f, 1.7f, 2.1f, .7f, 0x5A1420.c, seg = 10, rings = 6); ball(0f, 18.8f, 4.9f, 1.1f, .8f, .4f, 0xF07A86.c, seg = 8, rings = 4) }),
    LEG({ soft(0f, -3.6f, 0f, 1.6f, 4f, 1.6f, 1.2f, 0x2E3A55.c); soft(0f, -7.2f, .9f, 1.8f, 1f, 2.7f, .9f, DARK) }),
    ARM({ soft(0f, -3f, 0f, 1.4f, 3.8f, 1.4f, 1.1f, W, TINT1); ball(0f, -7.2f, 0f, 1.6f, 1.6f, 1.6f, SKIN, seg = 7, rings = 5) }),
    KID({
        soft(0f, 8.6f, 0f, 3.8f, 3.8f, 2.8f, 2f, W, TINT1)
        ball(0f, 17f, 0f, 6.2f, 6f, 5.8f, W, TINT2, 14, 10)
        ball(0f, 19f, -.3f, 6.4f, 4.6f, 6f, 0xD8222A.c, seg = 12, rings = 7); soft(0f, 19.2f, 5.6f, 3.6f, .5f, 2.4f, .4f, 0xFFC91F.c)
        for (s in SIDES) { ball(s * 2.2f, 16.6f, 5.2f, 1f, 1.3f, .7f, DARK, seg = 7, rings = 5); ball(s * 2.5f, 17.1f, 5.8f, .4f, .4f, .3f, 0xFFFFFF.c, seg = 5, rings = 3); ball(s * 3.8f, 14.6f, 4.3f, 1.2f, .8f, .6f, 0xFF9C8A.c, seg = 6, rings = 4) }
        ball(0f, 13.8f, 5f, 2f, 1.5f, .8f, 0x5A1420.c, seg = 9, rings = 5); box(-1f, 14.4f, 5.4f, 1f, 15f, 5.9f, 0xFFFFFF.c)
        cyl(0f, 0f, .5f, .5f, 23f, 26f, DARK, seg = 6)
    }),
    PROPELLER({ soft(0f, 0f, 0f, 7f, .5f, 1.3f, .4f, 0xFFC91F.c); ball(0f, .5f, 0f, 1.1f, 1.1f, 1.1f, 0x2F6E8E.c, seg = 7, rings = 5) }),
    PENGUIN({
        ball(0f, 11f, 0f, 7.6f, 11f, 7f, 0x23242F.c, seg = 14, rings = 9); ball(0f, 9.6f, 1.9f, 5.8f, 9f, 5.7f, 0xFFFFFF.c, seg = 12, rings = 8)
        ball(0f, 22.6f, 0f, 5.6f, 5.4f, 5.4f, 0x23242F.c, seg = 12, rings = 8)
        for (s in SIDES) { ball(s * 2.1f, 23.4f, 4.3f, 1.5f, 1.7f, .9f, 0xFFFFFF.c, seg = 7, rings = 5); ball(s * 2f, 23.4f, 5f, .7f, .8f, .4f, DARK, seg = 6, rings = 4); soft(s * 3f, .8f, 2.4f, 2.3f, .8f, 3.6f, .7f, 0xF08A24.c) }
        at(0f, 21.4f, 4.6f) { m.rx(1.57f); cyl(0f, 0f, 1.7f, 0f, 0f, 4.6f, 0xF08A24.c, seg = 8) }
    }),
    WING({ soft(0f, -4.6f, 0f, 1f, 5.6f, 3f, .9f, 0x23242F.c) }),
    /** Der Mann, den nichts aus der Ruhe bringt. */
    SITTER({
        cyl(0f, -1f, 5f, 6.4f, 0f, 8f, 0xF4F7F8.c, seg = 14); cyl(0f, -1f, 7f, 7f, 8f, 9.4f, 0xFFFFFF.c, seg = 14); soft(0f, 14f, -8.4f, 6.6f, 6.4f, 2.6f, 1.4f, 0xF4F7F8.c); ball(3f, 21f, -8.4f, 1.3f, .7f, 1.3f, 0xC9D2D6.c, seg = 7, rings = 4)
        soft(0f, 15f, -1.4f, 5f, 5.6f, 3.4f, 2.4f, 0xF2EFE8.c)
        for (s in SIDES) { soft(s * 2.7f, 10.4f, 3.4f, 1.9f, 1.8f, 4.6f, 1.5f, SKIN); soft(s * 2.7f, 5.6f, 7f, 1.6f, 4.6f, 1.6f, 1.2f, SKIN); soft(s * 2.7f, 2.4f, 7f, 2.3f, 1.8f, 2.2f, 1f, 0x6C4A8C.c); soft(s * 2.7f, .8f, 8f, 1.8f, .9f, 3f, .8f, DARK); tube(floatArrayOf(s * 5f, 18f, -1f, 1.5f, s * 7f, 14f, 3f, 1.4f, s * 5.6f, 16f, 7.4f, 1.4f), SKIN, seg = 7) }
        ball(0f, 25f, -1f, 5.4f, 5.6f, 5.1f, SKIN, seg = 14, rings = 9)
        for (s in SIDES) { ball(s * 4.6f, 25.6f, -1.6f, 1.8f, 2.6f, 3f, 0x9A8F86.c, seg = 8, rings = 5); at(s * 2.1f, 25.4f, 4.1f) { torus(1.6f, .35f, DARK, seg = 10, side = 4) }; soft(s * 2.1f, 25.6f, 3.9f, 1.3f, .3f, .4f, .2f, DARK) }
        soft(0f, 22.6f, 4.2f, 2.6f, .9f, .8f, .6f, 0x9A8F86.c)
        at(0f, 17.4f, 8.4f) { m.rx(-.28f); for (s in SIDES) at(s * 4.4f, 0f, 0f) { m.ry(s * -.3f); box(-4.5f, -5.6f, -.2f, 4.5f, 5.6f, .2f, 0xF7F3E6.c); box(-3.6f, 3.2f, .2f, 3.6f, 4.8f, .4f, DARK); for (k in 0..4) box(-3.6f, 1.8f - k * 1.5f, .2f, if (k == 4) 1f else 3.6f, 2.3f - k * 1.5f, .35f, 0x8B8790.c) } }
    }),

    // ---------------------------------------------------------------- Ziege
    GOAT_BODY({
        soft(0f, 14f, -1f, 5.6f, 5.4f, 9.6f, 4.4f, W, TINT1); ball(0f, 11.4f, -1f, 4.9f, 3.6f, 8f, 0xE9DFCB.c, TINT1, 10, 6)
        tube(floatArrayOf(0f, 17f, 7f, 3.4f, 0f, 22f, 10.4f, 2.9f), W, TINT1, 9)
        tube(floatArrayOf(0f, 17.6f, -10f, 1.6f, 0f, 21.6f, -12.4f, 1.1f), W, TINT1, 7)
    }),
    GOAT_LEG({ soft(0f, -4.4f, 0f, 1.6f, 5f, 1.7f, 1.2f, W, TINT1); soft(0f, -9.2f, .3f, 1.8f, 1.2f, 2f, .7f, 0x3A3036.c) }),
    GOAT_HEAD({
        ball(0f, 0f, 0f, 4.5f, 4.6f, 5f, W, TINT1, 14, 9); soft(0f, -1f, 6f, 2.9f, 2.4f, 4.4f, 2f, W, TINT1); ball(0f, -.7f, 9.7f, 2.4f, 1.9f, 1.4f, 0xF2B9B0.c, seg = 9, rings = 6)
        for (s in SIDES) {
            ball(s * 1f, -.3f, 10.9f, .45f, .6f, .3f, 0x5A2A30.c, seg = 5, rings = 4)
            ball(s * 3.7f, 1.4f, 3f, 1.8f, 2f, 1.7f, 0xFFD23A.c, seg = 10, rings = 7); at(s * 4.45f, 1.5f, 3.9f) { m.ry(s * .72f); ball(0f, 0f, .62f, 1.15f, .42f, .4f, DARK, seg = 10, rings = 6) }; at(s * 3.8f, 3.1f, 3.6f) { m.ry(s * .6f); m.rz(s * .12f); ball(0f, 0f, 0f, 2f, .9f, 1.6f, W, TINT1, 9, 6) }
            tube(floatArrayOf(s * 1.9f, 4f, -.6f, 1.5f, s * 2.7f, 8.6f, -2f, 1.25f, s * 3.9f, 11.4f, -5.2f, .95f, s * 5.4f, 11.6f, -9f, .5f), 0xB59A73.c, seg = 8)
            at(s * 4.2f, 1.6f, -2.2f) { m.rz(s * -1.25f); m.ry(.4f); ball(0f, 3.6f, 0f, 1.9f, 4.2f, .9f, W, TINT1, 9, 6); ball(0f, 3.4f, .55f, 1.1f, 3f, .6f, 0xF2B9B0.c, seg = 8, rings = 5) }
        }
        for (k in -1..1) tube(floatArrayOf(k * 1f, 4f, 1f, .9f, k * 1.7f, 6f, 2.4f, .35f), W, TINT1, 6)
    }),
    GOAT_JAW({ soft(0f, 0f, 3.2f, 2.3f, .9f, 4f, .8f, W, TINT1); ball(0f, .8f, 3.6f, 1.5f, .5f, 3f, 0xF07A86.c, seg = 8, rings = 5); for (k in -1..1) soft(k * 1.2f, 1.1f, 6.6f, .5f, .7f, .35f, .2f, 0xFFFFFF.c); ball(0f, 1f, 2.4f, 2.1f, 1.5f, 3.6f, 0x5A1420.c, seg = 10, rings = 6); tube(floatArrayOf(0f, -.4f, 4.4f, 1.4f, 0f, -4.4f, 5f, .9f, 0f, -7f, 4.6f, .3f), 0xDCCFB8.c, TINT1, 7) }),
    TEAR({ ball(0f, 0f, 0f, .7f, 1.1f, .6f, 0x7CCBF0.c, seg = 7, rings = 5) }),
    SHADES({ for (s in SIDES) soft(s * 3.4f, 1.6f, 4.6f, 2.3f, 1.6f, .8f, .6f, DARK); box(-5f, 2.4f, 4.4f, 5f, 3f, 5f, DARK) }),

    // ---------------------------------------------------------------- Wetterdienst und Verkehr
    CAR({
        soft(0f, 6.4f, 0f, 9.8f, 4f, 18.4f, 2.4f, W, TINT1); soft(0f, 11.6f, -1.6f, 8.4f, 3.6f, 10f, 2.4f, W, TINT1)
        soft(0f, 11.7f, 8f, 7.2f, 2.5f, .9f, .6f, GLASS); soft(0f, 11.7f, -11.2f, 7.2f, 2.5f, .9f, .6f, GLASS); for (s in SIDES) { soft(s * 8.2f, 11.8f, 2f, .6f, 2.3f, 3.8f, .5f, GLASS); soft(s * 8.2f, 11.8f, -6f, .6f, 2.3f, 3f, .5f, GLASS) }
        for (s in SIDES) { ball(s * 6.6f, 7.4f, 18f, 1.9f, 1.4f, .8f, 0xFFF3B8.c, LIGHT, 8, 5); ball(s * 6.8f, 7.6f, -18f, 1.6f, 1.2f, .7f, 0xE02030.c, LIGHT, 8, 5); for (z in floatArrayOf(-11f, 11f)) at(s * 9.4f, 3.6f, z) { m.ry(1.57f); torus(2.6f, 1.3f, DARK, seg = 12, side = 6); at(0f, 0f, 0f) { m.rx(1.57f); cyl(0f, 0f, 2.2f, 2.2f, -.9f, .9f, 0xC9D2D6.c, seg = 9) } } }
        soft(0f, 4f, 18.4f, 8.6f, 1.2f, 1f, .7f, 0x3B3944.c); soft(0f, 4f, -18.4f, 8.6f, 1.2f, 1f, .7f, 0x3B3944.c); box(-3f, 4.6f, 18.8f, 3f, 6.4f, 19.6f, 0xFFFFFF.c)
    }),
    TRUCK({
        soft(0f, 9.5f, 0f, 11f, 5.6f, 22f, 2.2f, W, TINT1); soft(0f, 17f, 13.4f, 10.4f, 5.4f, 8f, 2.2f, W, TINT1); soft(0f, 18.4f, 21.2f, 8.8f, 3f, .9f, .6f, GLASS)
        for (s in SIDES) { soft(s * 10.4f, 18.4f, 14.6f, .7f, 2.8f, 4.4f, .5f, GLASS); box(s * 11.1f - .3f, 7.6f, -20f, s * 11.1f + .3f, 9.8f, 20f, 0xFFFFFF.c); ball(s * 7f, 8f, 22f, 2.1f, 1.7f, .8f, 0xFFF3B8.c, LIGHT, 8, 5); for (z in floatArrayOf(-13f, 13f)) at(s * 10.6f, 4.6f, z) { m.ry(1.57f); torus(3.2f, 1.6f, DARK, seg = 12, side = 6); m.rx(1.57f); cyl(0f, 0f, 2.8f, 2.8f, -1f, 1f, 0xC9D2D6.c, seg = 9) } }
        cyl(0f, -9f, 3f, 2.2f, 14f, 27f, 0x55525E.c, seg = 9); soft(0f, 23.4f, 14f, 5f, 1.2f, 1.6f, .7f, 0x3FA7FF.c, LIGHT)
    }),
    FAN_RING({ torus(13f, 1.5f, 0xE9EDEE.c, seg = 22, side = 7); for (k in 0..5) at(0f, 0f, 0f) { m.rz(k * PI.toFloat() / 3); box(-.35f, 0f, 1.5f, .35f, 13f, 2f, 0xB7C0C4.c) }; ball(0f, 0f, -3f, 3.4f, 3.4f, 4f, 0x55525E.c, seg = 10, rings = 6) }),
    FAN_BLADES({ ball(0f, 0f, 0f, 2.4f, 2.4f, 1.8f, 0xD8222A.c, seg = 9, rings = 6); for (k in 0..3) at(0f, 0f, 0f) { m.rz(k * 1.5708f); m.t(0f, 6.4f, 0f); m.ry(.6f); soft(0f, 0f, 0f, 2.7f, 5.4f, .5f, .4f, 0x2F86C0.c) } }),

    // ---------------------------------------------------------------- Natur und Kleinkram
    TREE({
        tube(floatArrayOf(0f, 0f, 0f, 3f, .6f, 14f, 0f, 2.2f), 0x7A4E30.c, seg = 8)
        ball(0f, 25f, 0f, 12.4f, 11f, 12f, W, TINT1, 12, 8); ball(7f, 20f, 4f, 7.4f, 6.6f, 7.2f, W, TINT1, 10, 7); ball(-7.4f, 21f, 2f, 7f, 6.4f, 7f, W, TINT1, 10, 7); ball(1f, 33f, 1f, 8f, 6.6f, 7.8f, W, TINT1, 10, 7)
    }),
    FIR({ cyl(0f, 0f, 2.6f, 2.2f, 0f, 9f, 0x6B4330.c, seg = 8); for (k in 0..3) { val y = 6f + k * 8f; val r = 13.5f - k * 3f; cyl(0f, 0f, r, r * .28f, y, y + 13f, W, TINT1, 11); cyl(0f, 0f, r * .56f, r * .2f, y + 7.4f, y + 13.6f, 0xF6FBFC.c, OWN, 11) } }),
    PALM({
        tube(floatArrayOf(0f, 0f, 0f, 2.8f, 1.2f, 12f, 0f, 2.3f, 3.4f, 24f, 0f, 2f, 6.4f, 35f, 0f, 1.8f), 0xB07F4C.c, seg = 8)
        for (k in 0..6) { val a = k * .898f; val c = cos(a); val s = sin(a); for (j in 0..3) { val q = 3f + j * 4.8f; at(6.4f + c * q, 37.4f + 1.2f * j - j * j * 1.35f, s * q) { m.ry(-a); m.rz(.3f - j * .42f); ball(0f, 0f, 0f, 4f, .7f, 3.1f - j * .55f, W, TINT1, 6, 4) } } }
        for (k in 0..2) ball(6.4f + cos(k * 2.1f) * 2.4f, 34f, sin(k * 2.1f) * 2.4f, 1.9f, 2f, 1.9f, 0x7A4E30.c, seg = 8, rings = 6)
    }),
    CACTUS({ tube(floatArrayOf(0f, 0f, 0f, 4f, 0f, 30f, 0f, 3.8f), W, TINT1, 10); tube(floatArrayOf(0f, 14f, 0f, 2.6f, -9f, 15f, 0f, 2.6f, -9.4f, 24f, 0f, 2.4f), W, TINT1, 9); tube(floatArrayOf(0f, 10f, 0f, 2.5f, 8.6f, 11f, 0f, 2.5f, 9f, 18f, 0f, 2.3f), W, TINT1, 9); ball(0f, 34f, 0f, 2.4f, 1.8f, 2.4f, 0xFF6FA0.c, seg = 8, rings = 5) }),
    SPIKES({ for ((x, z, h) in arrayOf(Triple(-4f, 0f, 30f), Triple(5f, 2f, 20f), Triple(0f, 6f, 13f), Triple(9f, -3f, 11f))) at(x, 0f, z) { m.rz(-x * .03f); cyl(0f, 0f, h * .22f, 0f, 0f, h, 0xC9ECF8.c, seg = 6) } }),
    BENCH({ for (k in 0..2) soft(0f, 6.4f, -2.4f + k * 2.4f, 10f, .6f, 1f, .4f, 0xA8653A.c); for (k in 0..1) soft(0f, 9.6f + k * 2.8f, -4.2f, 10f, 1f, .6f, .4f, 0xA8653A.c); for (s in SIDES) box(s * 8f - .7f, 0f, -4.4f, s * 8f + .7f, 6f, 2.6f, DARK) }),
    LAMP({ cyl(0f, 0f, 1.7f, 1.1f, 0f, 4f, 0x3B3944.c, seg = 7); cyl(0f, 0f, .8f, .7f, 4f, 36f, 0x3B3944.c, seg = 6); ball(0f, 37.6f, 0f, 3f, 3f, 3f, 0xFFE9A0.c, LIGHT, 9, 6); cyl(0f, 0f, 3.4f, 1f, 39.4f, 41.4f, 0x3B3944.c, seg = 8) }),

    // ---------------------------------------------------------------- Haeuser: TINT1 Wand, TINT2 Dach
    HOUSE_A({
        walls(60f, 48f, 33f); gable(-34f, 34f, 31f, 52f, 29f, W, TINT2)
        for (s in SIDES) quad(floatArrayOf(s * 29.8f, 33f, -24f, s * 29.8f, 33f, 24f, s * 29.8f, 50f, 0f), W, TINT1, 0f, 40f, 0f)
        door(-3f, 24f); window(-19f, 17f, 24f); window(17f, 17f, 24f); sideWindows(30f, 17f)
        box(14f, 40f, -14f, 23f, 60f, -5f, W, TINT1); box(13f, 60f, -15f, 24f, 63f, -4f, 0x5B5563.c); hedge(-20f, 27.5f, 9f); hedge(18f, 27.5f, 10f)
    }),
    STATION({
        for (x in floatArrayOf(-22f, 22f)) for (z in floatArrayOf(-14f, 14f)) cyl(x, z, 2f, 2f, 0f, 12f, 0x55525E.c, seg = 7)
        soft(0f, 23f, 0f, 31f, 12f, 22f, 6f, W, TINT2); box(-31.6f, 21f, -21f, 31.6f, 24f, 21f, W, TINT1)
        for (k in 0..3) at(-21f + k * 13f, 25f, 21.4f) { m.rx(1.57f); cyl(0f, 0f, 4.4f, 4.4f, 0f, 1.2f, 0xFFFFFF.c, seg = 12); cyl(0f, 0f, 3.4f, 3.4f, 0f, 1.7f, 0xFFE28A.c, LIGHT, 12) }
        ball(15f, 38f, -4f, 8f, 8f, 8f, 0xF4F7F8.c, seg = 12, rings = 8); cyl(-18f, 0f, .8f, .6f, 34f, 58f, DARK, seg = 6); ball(-18f, 59f, 0f, 1.8f, 1.8f, 1.8f, 0xFF3040.c, LIGHT, 7, 5); box(-3f, 0f, 21f, 4f, 12f, 27f, 0x7C8790.c)
    }),
    BLOCK({
        walls(94f, 64f, 73f)
        for (f in 0..2) for (k in 0..4) { val x = -36f + k * 18f; val y = 31f + f * 16f; if ((f + k) % 3 == 1) balcony(x, y, 32f) else window(x, y, 32f, 10f, 10f, (f * 5 + k * 3) % 4 == 0) }
        for (s in SIDES) for (f in 0..2) for (k in 0..2) pane(s * 47f, 31f + f * 16f, -18f + k * 18f, s)
        // Ladenzeile
        box(-45f, 2f, 31.6f, 45f, 18f, 32.6f, 0x3B3944.c); box(-42f, 3f, 32.6f, -8f, 16f, 33.2f, 0xFFE28A.c, LIGHT); box(10f, 3f, 32.6f, 42f, 16f, 33.2f, GLASS); box(-5f, 1f, 32.6f, 6f, 16f, 33.4f, 0x7A4526.c)
        for (k in 0 until 10) quad(floatArrayOf(-46f + k * 9.2f, 23f, 32f, -36.8f + k * 9.2f, 23f, 32f, -36.8f + k * 9.2f, 17.4f, 41f, -46f + k * 9.2f, 17.4f, 41f), if (k % 2 == 0) 0xFFFFFF.c else W, if (k % 2 == 0) OWN else TINT2, 0f, 0f, 20f)
        flatRoof(94f, 64f, 73f); soft(-24f, 80f, -8f, 9f, 5f, 7f, 1f, 0xC9D2D6.c); at(-24f, 85f, -8f) { m.rx(1.57f); torus(4f, .8f, 0x55525E.c, seg = 12, side = 5) }; cyl(22f, 4f, 9f, 9f, 76f, 92f, 0xA8653A.c, seg = 12); cyl(22f, 4f, 10f, 0f, 92f, 99f, 0x55525E.c, seg = 12)
    }),
    TOWER({
        walls(72f, 58f, 150f)
        for (f in 0 until 9) { box(-33f, 12f + f * 15f, 29f, 33f, 22.5f + f * 15f, 29.8f, GLASS); for (s in SIDES) box(s * 36.4f - .5f, 12f + f * 15f, -25f, s * 36.4f + .5f, 22.5f + f * 15f, 25f, GLASS); for (k in 0..4) if ((f * 7 + k * 5) % 4 == 0) box(-32f + k * 13f, 12.6f + f * 15f, 29.8f, -21f + k * 13f, 22f + f * 15f, 30.2f, 0xFFE28A.c, LIGHT) }
        for (k in 0..5) box(-34f + k * 13f - .9f, 8f, 29f, -34f + k * 13f + .9f, 147f, 31.4f, W, TINT1)
        flatRoof(72f, 58f, 150f); box(-20f, 152f, -16f, 20f, 166f, 14f, W, TINT1); box(-21.5f, 166f, -17.5f, 21.5f, 169f, 15.5f, W, TINT2); cyl(0f, 0f, 1.4f, .6f, 169f, 205f, 0xE9EDEE.c, seg = 7); ball(0f, 206f, 0f, 2.6f, 2.6f, 2.6f, 0xFF3040.c, LIGHT, 8, 6); box(-9f, 0f, 29f, 9f, 11f, 34f, 0x3B3944.c)
    }),

    // ---------------------------------------------------------------- Wahrzeichen
    WHEEL_STAND({ for (z in floatArrayOf(-13f, 13f)) for (s in SIDES) tube(floatArrayOf(s * 46f, 0f, z, 3.6f, 0f, 92f, z * .5f, 3f), 0xE9EDEE.c, seg = 8); soft(0f, 4f, 0f, 58f, 4f, 24f, 2f, 0x6E6A78.c) }),
    WHEEL({ for (z in floatArrayOf(-7f, 7f)) at(0f, 0f, z) { torus(78f, 2.4f, 0xFFC91F.c, seg = 36, side = 6); torus(62f, 1.4f, 0xD8222A.c, seg = 32, side = 5) }; for (k in 0..11) at(0f, 0f, 0f) { m.rz(k * PI.toFloat() / 6); box(-.9f, 0f, -6f, .9f, 78f, -5f, 0xE9EDEE.c); box(-.9f, 0f, 5f, .9f, 78f, 6f, 0xE9EDEE.c); ball(0f, 70f, 7.6f, 2f, 2f, 2f, 0xFFF3B8.c, LIGHT, 6, 4) }; at(0f, 0f, 0f) { m.rx(1.5708f); cyl(0f, 0f, 9f, 9f, -11f, 11f, 0xD8222A.c, seg = 14) } }),
    GONDOLA({ soft(0f, -11f, 0f, 9f, 6f, 8f, 3f, W, TINT1); cyl(0f, 0f, 10.4f, 3f, -3f, 1.4f, 0xFFFFFF.c, seg = 12); soft(0f, -9f, 7.6f, 6.4f, 2.6f, .8f, .6f, GLASS) }),
    // ---------------------------------------------------------------- Zweites Ensemble (Cast.kt)
    LAMA({ lama() }), ALPACA({ alpaca() }), STICK({ stick() }), HAT_TOP({ hat(0) }), HAT_COWBOY({ hat(1) }), HAT_BOWLER({ hat(2) }),
    RAT({ rat() }), VIRUS({ virus() }), PILL({ pill() }), RICH({ rich() }), ROTZILLA({ rotzilla() }), GOLF_CART({ cart2() }), WOLF({ wolf() }), VAMP({ vamp() }), BAT({ bat() }),
    TROOP({ troop() }), SPEAR({ spear() }), CLUB({ club() }), SLING({ sling() }), SAFETY({ safety() }),
    DOG({ dog() }), SHEEP({ sheep() }), PIG({ pig() }), HORSE({ horse() }), ELEPHANT({ elephant() }), LION({ lion() }), GIRAFFE({ giraffe() }),
    BASKET({ basket() }), FIRE_HAT({ fireHat() }),
    SUN_DISC({ sunDisc() }), BEARD({ beard() }), LAUREL({ laurel() }), BOLT({ bolt() }), WING_HELM({ wingHelm() }), HAMMER({ hammer() }), BEAK({ beak() }), FEATHERS({ feathers() }),
    GUILLOTINE({ guillotine() }), STAR({ star() }), SLEUTH({ sleuth() }), BULL_HORNS({ bullHorns() }), SCREEN({ screen() }), TUSKS({ tusks() }),
    DOOMLING({ doomling() }), GEAR_0({ doomGear(0) }), GEAR_1({ doomGear(1) }), GEAR_2({ doomGear(2) }), GEAR_3({ doomGear(3) }), GEAR_4({ doomGear(4) }), GEAR_5({ doomGear(5) }), GEAR_6({ doomGear(6) }), GEAR_7({ doomGear(7) }), GEAR_8({ doomGear(8) }), GEAR_9({ doomGear(9) }), GEAR_10({ doomGear(10) }),
    STALL_0({ stall(0) }), STALL_1({ stall(1) }), STALL_2({ stall(2) }), STALL_3({ stall(3) }), STALL_4({ stall(4) }), STALL_5({ stall(5) }), STALL_6({ stall(6) }), STALL_7({ stall(7) }), STALL_8({ stall(8) }),
    BAGS({ bags() }), PALISADE({ palisade() }), FIELD({ field() }), TENT({ tent() }), HUT({ hut() }), VILLA({ villa() }), SCAFFOLD({ scaffold() }), CART({ cart() }), BOULDER({ boulder() }), HOOP({ m.rx(1.5708f); torus(1f, .06f, W, TINT1, 32, 5) }),
    /** Fluegelpaar des Schmetterlings, liegt in der x/z-Ebene. */
    MOTH_WING({ ball(6f, 0f, 3f, 6f, .4f, 5.4f, W, TINT1, 12, 5); ball(4.4f, 0f, -4.4f, 4.4f, .4f, 4f, W, TINT1, 10, 5); ball(6.4f, .4f, 3f, 2.4f, .3f, 2.2f, W, TINT2, 8, 4) }), FLOWER({ cyl(0f, 0f, .5f, .4f, 0f, 9f, 0x4E8A3C.c, seg = 5); for (k in 0..4) ball(cos(k * 1.257f) * 2.4f, 9.6f, sin(k * 1.257f) * 2.4f, 1.9f, .9f, 1.9f, W, TINT1, 7, 5); ball(0f, 10f, 0f, 1.5f, 1.1f, 1.5f, 0xFFC91F.c, seg = 7, rings = 5) }),
    GRAVE({ soft(0f, 1f, 5f, 7f, 1.6f, 9f, 1.4f, 0x7A9A5A.c); soft(0f, 9f, -4f, 6f, 9f, 1.8f, 1.6f, 0xB4AEA6.c); ball(0f, 17f, -4f, 6f, 5f, 1.8f, 0xB4AEA6.c, seg = 12, rings = 7); box(-3.4f, 11f, -2f, 3.4f, 12.2f, -1.6f, 0x6E6A78.c); box(-.7f, 7f, -2f, .7f, 15f, -1.6f, 0x6E6A78.c) }),
    /** Platzhalter: Die Szene laedt hier das Wahrzeichen des Orts hinein. */
    SIGHT({ box(-1f, 0f, -1f, 1f, 1f, 1f, W) }),
    // Wie das Wahrzeichen: Platzhalter, die Szene laedt Haeuser und Kleidung je Ort
    HOME_0({ box(-1f, 0f, -1f, 1f, 1f, 1f, W) }), HOME_1({ box(-1f, 0f, -1f, 1f, 1f, 1f, W) }), FLATS({ box(-1f, 0f, -1f, 1f, 1f, 1f, W) }), HIGHRISE({ box(-1f, 0f, -1f, 1f, 1f, 1f, W) }),
    FIT_0({ box(-1f, 0f, -1f, 1f, 1f, 1f, W) }), FIT_1({ box(-1f, 0f, -1f, 1f, 1f, 1f, W) }), FIT_2({ box(-1f, 0f, -1f, 1f, 1f, 1f, W) }), FIT_3({ box(-1f, 0f, -1f, 1f, 1f, 1f, W) }), FIT_4({ box(-1f, 0f, -1f, 1f, 1f, 1f, W) }), FIT_GUARD({ box(-1f, 0f, -1f, 1f, 1f, 1f, W) }),

    // ---------------------------------------------------------------- Munition
    TIRE({ torus(9.4f, 4.6f, 0x2B2A33.c, seg = 22, side = 9); for (k in 0..21) at(0f, 0f, 0f) { m.rz(k * .2856f); box(-1f, 13.2f, -3f, 1f, 14.6f, 3f, 0x1D1B26.c) }; at(0f, 0f, 0f) { m.rx(1.5708f); cyl(0f, 0f, 6.6f, 6.6f, -2.4f, 2.4f, 0xC9D2D6.c, seg = 14); cyl(0f, 0f, 2.4f, 2f, 2.4f, 4f, 0xD8222A.c, seg = 8); for (k in 0..4) ball(cos(k * 1.257f) * 4.4f, 2.5f, sin(k * 1.257f) * 4.4f, 1.2f, .7f, 1.2f, DARK, seg = 6, rings = 4) } }),
    SHARK({
        // Nase zeigt nach +z
        ball(0f, 0f, 0f, 9f, 9.6f, 24f, 0x6F8CA3.c, seg = 16, rings = 12); ball(0f, -2.6f, 2f, 7.6f, 7.8f, 21f, 0xF1F5F6.c, seg = 14, rings = 10)
        fin(0f, 8f, 0f, 14f, 12f, 0f); for (s in SIDES) at(s * 7f, -3f, 4f) { m.rz(s * -2f); fin(0f, 0f, 0f, 13f, 9f, 0f) }
        at(0f, 1f, -22f) { fin(0f, 0f, 0f, 15f, 9f, -8f); m.rz(PI.toFloat()); fin(0f, 0f, 0f, 9f, 7f, -5f) }
        for (s in SIDES) { ball(s * 7.4f, 3f, 12f, 2f, 2.4f, 2.2f, 0xFFFFFF.c, seg = 9, rings = 6); ball(s * 8.7f, 3f, 13f, .9f, 1.3f, 1.2f, DARK, seg = 7, rings = 5); at(s * 7f, 6f, 12.6f) { m.ry(s * .5f); m.rz(s * -.4f); soft(0f, 0f, 0f, 2.8f, .7f, .9f, .4f, DARK) }; for (k in 0..2) at(s * 8.6f, -.6f, 2f - k * 2.8f) { box(-.3f, -2.6f, -.35f, .3f, 2.6f, .35f, 0x3E5263.c) } }
        for (k in -3..3) cone(k * 1.75f, -3.4f, 18.6f - k * k * .7f, 1.1f, -3f)
    }),
    SHARK_JAW({ soft(0f, -1.4f, 6f, 5.8f, 1.5f, 7f, 1.3f, 0xE3EAEC.c); ball(0f, -.2f, 6f, 4.4f, 1f, 5.6f, 0xC2303E.c, seg = 9, rings = 5); for (k in -2..2) cone(k * 2f, .2f, 11.6f - k * k * .8f, 1f, 2.8f) }),
    SQUID_HEAD({
        lathe(floatArrayOf(0f, 40f, 4f, 38.6f, 9f, 34f, 12.6f, 26f, 13f, 17f, 10.6f, 9f, 9f, 5f, 0f, 4f), 16, 0xC2417A.c); for (s in SIDES) { at(s * 9f, 33f, 0f) { m.rz(s * -1f); fin(0f, 0f, 0f, 10f, 5f, 0f, 0xC2417A.c) }; ball(s * 5.8f, 16f, 9.6f, 4.8f, 5.4f, 3.6f, 0xFFFFFF.c, seg = 12, rings = 8); ball(s * 5.4f, 15.4f, 12.4f, 2.3f, 2.8f, 1.3f, DARK, seg = 9, rings = 6); ball(s * 6.2f, 17f, 13.3f, .8f, .8f, .5f, 0xFFFFFF.c, seg = 5, rings = 4) }
        for (k in 0..4) ball(sin(k * 2.2f) * 7f, 27f + k * 2f, 8.6f - k * 1.2f, 1.6f, 1.6f, 1f, 0xE27CA6.c, seg = 7, rings = 5)
    }),
    SUCKER_BALL({ ball(0f, 0f, 0f, 1f, 1f, 1f, 0xC2417A.c, seg = 12, rings = 8); ball(0f, 0f, .34f, .74f, .8f, .74f, 0xF09CB8.c, seg = 10, rings = 7) }),
    SUCKER({ torus(1f, .42f, 0xFFD3DC.c, seg = 16, side = 8); at(0f, 0f, 0f) { m.rx(1.5708f); cyl(0f, 0f, .9f, .9f, -.1f, .15f, 0x8E2752.c, seg = 12) } }),
    STUMP({ cyl(0f, 0f, 1f, 1.06f, 0f, .4f, 0xC2417A.c, seg = 18); for (k in 0..10) { val a = k * .571f; at(cos(a) * .92f, .3f, sin(a) * .92f) { m.rz(-cos(a) * .3f); m.rx(sin(a) * .3f); cyl(0f, 0f, .27f, 0f, 0f, .5f + (k * 7 % 5) * .13f, 0xA01F3D.c, seg = 6) } }; cyl(0f, 0f, .94f, .9f, .3f, .45f, 0xA01F3D.c, seg = 18); ball(0f, .46f, 0f, .3f, .2f, .3f, 0xFFF1DC.c, seg = 10, rings = 6) }),
    DIXI({
        box(-10.5f, 0f, -10.5f, 10.5f, 2f, 10.5f, 0x3B3944.c); box(-10f, 2f, -10f, 10f, 34f, 10f, 0x2F86C0.c); for (x in floatArrayOf(-10f, 8f)) for (z in floatArrayOf(-10.6f, 8.6f)) box(x, 2f, z, x + 2f, 34.6f, z + 2f, 0x246A9A.c); box(-7.4f, 4f, 10f, 7.4f, 31f, 10.9f, 0x63B4E4.c); box(-4.6f, 24f, 10.9f, 4.6f, 28.6f, 11.3f, 0xF4F7F8.c); ball(5f, 17f, 11.2f, 1.2f, 1.2f, .8f, 0xE02030.c, LIGHT, 7, 5)
        cyl(0f, 0f, 1.6f, 1.6f, 11.2f, 11.21f, DARK); at(0f, 19.4f, 11f) { ball(0f, 2.4f, 0f, 1.1f, 1.1f, .5f, 0xF4F7F8.c, seg = 7, rings = 5); box(-1.4f, -2.8f, 0f, 1.4f, 1f, .4f, 0xF4F7F8.c) }
        at(0f, 34f, 0f) { quad(floatArrayOf(-11.5f, 0f, -11.5f, 11.5f, 0f, -11.5f, 8f, 5f, -8f, -8f, 5f, -8f), 0xF4F7F8.c, OWN, 0f, -9f, 0f); quad(floatArrayOf(-11.5f, 0f, 11.5f, 11.5f, 0f, 11.5f, 8f, 5f, 8f, -8f, 5f, 8f), 0xF4F7F8.c, OWN, 0f, -9f, 0f); for (s in SIDES) quad(floatArrayOf(s * 11.5f, 0f, -11.5f, s * 11.5f, 0f, 11.5f, s * 8f, 5f, 8f, s * 8f, 5f, -8f), 0xF4F7F8.c, OWN, 0f, -9f, 0f); box(-8f, 4.6f, -8f, 8f, 5f, 8f, 0xF4F7F8.c); cyl(5f, -5f, 1.6f, 1.6f, 5f, 11f, 0x3B3944.c, seg = 8) }
    }),
    BRAIN({ ball(0f, 0f, 0f, 1f, .8f, 1.1f, 0xFF9DB4.c, seg = 10, rings = 7); for (k in 0..9) { val a = k * .628f; ball(cos(a) * .62f, .3f + .1f * sin(k * 2f), sin(a) * .72f, .36f, .34f, .36f, 0xFF86A4.c, seg = 7, rings = 5) }; box(-.06f, .2f, -1f, .06f, .86f, 1f, 0xD65D7E.c) }),

    // ---------------------------------------------------------------- Hausrat im Wirbel
    PLANK({ soft(0f, 0f, 0f, 9f, 1.2f, 2.6f, .5f, W, TINT1) }),
    ROOF_BIT({ soft(0f, 0f, 0f, 11f, 1.6f, 8f, .6f, W, TINT1); for (k in 0..2) box(-11f, 1.4f, -6f + k * 5f, 11f, 2.4f, -4f + k * 5f, W, TINT1) }),
    SOFA({ soft(0f, 0f, 0f, 13f, 3f, 6f, 1.6f, 0xD8622A.c); soft(0f, 5f, -4.6f, 13f, 5.6f, 2.4f, 1.8f, 0xD8622A.c); for (s in SIDES) { soft(s * 12.4f, 2.6f, 0f, 2.2f, 4.4f, 6f, 1.6f, 0xB94E1E.c); soft(s * 5.4f, 3.4f, 1f, 5f, 1.4f, 4.6f, 1.2f, 0xF08448.c) } }),
    WASHER({ soft(0f, 0f, 0f, 8f, 9.4f, 7.6f, 1f, 0xF4F7F8.c); at(0f, -1f, 7.8f) { torus(4.8f, 1f, 0xB7C0C4.c, seg = 16, side = 6); m.rx(1.5708f); cyl(0f, 0f, 4.4f, 4.4f, -.3f, .3f, GLASS, seg = 14) }; box(-7f, 5.6f, 7.4f, 7f, 8f, 8f, 0xC9D2D6.c); ball(5f, 6.8f, 8.2f, 1f, 1f, .5f, 0xE02030.c, seg = 6, rings = 4) }),
    GNOME({ ball(0f, 4f, 0f, 4.4f, 5f, 4.2f, 0x2F6E8E.c, seg = 10, rings = 7); ball(0f, 10f, 0f, 3.4f, 3.4f, 3.4f, SKIN, seg = 10, rings = 7); ball(0f, 8f, 2f, 3.2f, 3.8f, 2f, 0xFFFFFF.c, seg = 10, rings = 6); cyl(0f, 0f, 4f, 0f, 11.4f, 22f, 0xD8222A.c, seg = 11); ball(0f, 10.4f, 3.4f, 1f, .9f, 1f, 0xF08A70.c, seg = 6, rings = 4); for (s in SIDES) { ball(s * 1.4f, 11.4f, 3f, .5f, .6f, .3f, DARK, seg = 5, rings = 4); soft(s * 1.8f, -.6f, 1f, 1.5f, 1f, 2.4f, .7f, DARK) } }),
    GRILL({ lathe(floatArrayOf(0f, -7f, 6f, -5f, 8f, 0f, 8.4f, .6f), 14, DARK); lathe(floatArrayOf(8.2f, .8f, 6.6f, 5f, 0f, 7f), 14, 0xD8222A.c); for (k in 0..2) at(0f, -4f, 0f) { m.ry(k * 2.094f); m.rx(.35f); cyl(0f, 0f, .6f, .6f, -13f, 0f, 0xC9D2D6.c, seg = 5) } }),

    // ---------------------------------------------------------------- Gesicht des Sturms und Fliege
    EYE({ ball(0f, 0f, 0f, 1f, 1f, .8f, W, TINT1, 16, 12) }),
    PUPIL({ ball(0f, 0f, 0f, 1f, 1f, .5f, DARK, seg = 12, rings = 8); ball(-.32f, .38f, .42f, .28f, .28f, .15f, 0xFFFFFF.c, LIGHT, 7, 5) }),
    BROW({ soft(0f, 0f, 0f, 1f, .26f, .3f, .22f, DARK) }),
    MAW({ ball(0f, 0f, 0f, 1f, .8f, .45f, 0x2A0F1C.c, seg = 16, rings = 10); ball(0f, -.34f, .28f, .62f, .32f, .24f, 0xF0627A.c, seg = 11, rings = 7); soft(-.3f, .5f, .3f, .2f, .22f, .1f, .06f, 0xFFFFFF.c); soft(.24f, .53f, .3f, .15f, .17f, .1f, .05f, 0xFFFFFF.c) }),
    FLY_BODY({
        ball(0f, 0f, -6f, 4.4f, 4f, 7f, 0x1F5B4C.c, seg = 14, rings = 10); for (k in 0..2) at(0f, 0f, -4f - k * 3f) { torus(4.3f - k * .5f, .5f, 0x123A33.c, seg = 14, side = 5) }; ball(0f, .6f, 2.6f, 4f, 3.8f, 4.2f, 0x2A2A36.c, seg = 12, rings = 8); ball(0f, .6f, 8f, 3.4f, 3.2f, 3f, 0x2A2A36.c, seg = 12, rings = 8)
        for (s in SIDES) { ball(s * 2.4f, 1.8f, 9f, 2.3f, 2.6f, 2.3f, 0xD8222A.c, seg = 12, rings = 8); ball(s * 2.8f, 3.2f, 10.6f, .6f, .6f, .5f, 0xFFFFFF.c, LIGHT, 6, 4); for (k in -1..1) tube(floatArrayOf(s * 3f, -1f, 2f + k * 2.4f, .55f, s * 8f, 1.6f, 2f + k * 5f, .45f, s * 10.4f, -5f, 2f + k * 6.4f, .35f), DARK, seg = 5) }
    }),
    FLY_WING({ ball(0f, 0f, -7f, 3.6f, .3f, 8.4f, 0xDDF3FB.c, seg = 12, rings = 8) });
}

private const val W = 0xFFFFFF
private const val SKIN = 0xF2BC92
private const val DARK = 0x1D1B26
private const val GLASS = 0x35556B
private val SIDES = floatArrayOf(-1f, 1f)
private val Int.c get() = this

internal fun Builder.person(skin: Int) {
        soft(0f, 13f, 0f, 4.6f, 5.4f, 3.2f, 2.4f, W, TINT1)
        soft(0f, 8.2f, 0f, 4.2f, 1.6f, 3f, 1.4f, 0x2E3A55.c)
        head(skin)
}
internal fun Builder.head(skin: Int, k: Float = OWN) {
        ball(0f, 23f, 0f, 5.4f, 5.6f, 5.1f, skin, k, 14, 10)
        ball(0f, 25.2f, -.9f, 5.7f, 4.3f, 5.2f, W, TINT2, 12, 7)
        for (s in SIDES) { ball(s * 2f, 23.4f, 4.5f, 1.35f, 1.6f, .8f, 0xFFFFFF.c, seg = 8, rings = 5); ball(s * 2f, 23.4f, 5.1f, .7f, .85f, .45f, DARK, seg = 6, rings = 4); ball(s * 5.3f, 22.8f, 0f, 1f, 1.4f, 1f, skin, k, 6, 4) }
        ball(0f, 22f, 5.2f, .9f, .8f, .9f, if (k == OWN) 0xE59A72.c else 0xE8D8D0.c, k, 6, 4)
}
internal fun Builder.walls(w: Float, d: Float, h: Float) { box(-w / 2, 3f, -d / 2, w / 2, h, d / 2, W, TINT1); box(-w / 2 - 1f, 0f, -d / 2 - 1f, w / 2 + 1f, 5f, d / 2 + 1f, 0x8D8790) }
internal fun Builder.door(x: Float, z: Float) { box(x - 5.6f, 3f, z - .4f, x + 5.6f, 21f, z + .8f, 0xFFFFFF); box(x - 4.4f, 3f, z, x + 4.4f, 19.6f, z + 1.4f, W, TINT2); ball(x + 3f, 11f, z + 1.7f, .7f, .7f, .7f, 0xFFC91F, seg = 6, rings = 4); box(x - 6f, 0f, z, x + 6f, 3f, z + 5f, 0xB7B2BC) }
internal fun Builder.window(x: Float, y: Float, z: Float, w: Float = 13f, h: Float = 11f, lit: Boolean = false) {
    box(x - w / 2 - 1.3f, y - h / 2 - 1.3f, z - .4f, x + w / 2 + 1.3f, y + h / 2 + 1.3f, z + .9f, 0xFFFFFF); box(x - w / 2, y - h / 2, z, x + w / 2, y + h / 2, z + 1.3f, if (lit) 0xFFE28A else GLASS, if (lit) LIGHT else OWN)
    box(x - .5f, y - h / 2, z, x + .5f, y + h / 2, z + 1.8f, 0xFFFFFF); box(x - w / 2 - 2f, y - h / 2 - 2.6f, z - .4f, x + w / 2 + 2f, y - h / 2 - 1.2f, z + 2.6f, 0xEDE8E2)
}
internal fun Builder.sideWindows(x: Float, y: Float) { for (s in SIDES) for (z in floatArrayOf(-11f, 10f)) pane(s * x, y, z, s) }
private fun Builder.pane(x: Float, y: Float, z: Float, s: Float) { box(x - .6f, y - 6.4f, z - 5.6f, x + .6f + s * .3f, y + 6.4f, z + 5.6f, 0xFFFFFF); box(x - .9f, y - 5.2f, z - 4.4f, x + .9f + s * .3f, y + 5.2f, z + 4.4f, GLASS) }
private fun Builder.balcony(x: Float, y: Float, z: Float) { box(x - 5f, y - 6f, z, x + 5f, y + 6f, z + .8f, GLASS); box(x - 7f, y - 7.6f, z, x + 7f, y - 6f, z + 8f, 0xEDE8E2); box(x - 7f, y - 6f, z + 7f, x + 7f, y - .6f, z + 8f, W, TINT2); for (k in 0..1) ball(x - 3f + k * 6f, y + .8f, z + 7.4f, 2f, 1.8f, 1.4f, if (k == 0) 0xE8455A else 0x5E9A45, seg = 7, rings = 5) }
private fun Builder.flatRoof(w: Float, d: Float, h: Float) { box(-w / 2 - 2f, h - 1f, -d / 2 - 2f, w / 2 + 2f, h + 2f, d / 2 + 2f, W, TINT2); val x = w / 2 + 2f; val z = d / 2 + 2f; box(-x, h + 2f, z - 3f, x, h + 5.4f, z, W, TINT2); box(-x, h + 2f, -z, x, h + 5.4f, -z + 3f, W, TINT2); for (s in SIDES) box(s * (x - 1.5f) - 1.5f, h + 2f, -z, s * (x - 1.5f) + 1.5f, h + 5.4f, z, W, TINT2) }
private fun Builder.hedge(x: Float, z: Float, w: Float) = soft(x, 3.4f, z, w, 3.6f, 2.6f, 2f, 0x5E9A45)
internal fun Builder.cone(x: Float, y: Float, z: Float, r: Float, h: Float) = at(x, y, z) { if (h < 0) m.rx(PI.toFloat()); cyl(0f, 0f, r, 0f, 0f, abs(h), 0xFFFFFF, seg = 5) }
/** Flosse in der y/z-Ebene, h hoch, l lang, nach hinten gezogen. */
private fun Builder.fin(x: Float, y: Float, z: Float, h: Float, l: Float, back: Float, col: Int = 0x6F8CA3) {
    val a = floatArrayOf(x - 1.3f, y - 2f, z + l / 2, x + 1.3f, y - 2f, z + l / 2, x + .3f, y + h, z - l * .55f + back, x - .3f, y + h, z - l * .55f + back)
    val b = floatArrayOf(x - 1.3f, y - 2f, z - l / 2, x + 1.3f, y - 2f, z - l / 2, x + .3f, y + h, z - l * .8f + back, x - .3f, y + h, z - l * .8f + back)
    quad(a, col, OWN, x, y, z - 2f); quad(b, col, OWN, x, y, z + 2f)
    for (i in intArrayOf(0, 1)) { val s = if (i == 0) floatArrayOf(a[0], a[1], a[2], a[9], a[10], a[11], b[9], b[10], b[11], b[0], b[1], b[2]) else floatArrayOf(a[3], a[4], a[5], a[6], a[7], a[8], b[6], b[7], b[8], b[3], b[4], b[5]); quad(s, col, OWN, x, y, z) }
}

/** Unveraenderlicher Boden eines Ortes: Platte, Strassen, Gruen, Teiche, Laternen. */
object Ground {
    private fun pond(th: Theme) = when (th) { Theme.ICE -> 0xE8FAFF; Theme.HOELLE -> 0xFF7A1F; Theme.SUESS -> 0x7A4526; Theme.MOND -> 0x6E6D79; Theme.MEER -> 0x2F7F96; else -> 0x5CC0E4 }
    const val LIFT = 3f
    fun build(size: Float, cells: Int, cell: Float, street: Float, block: Float, parks: List<Triple<Float, Float, Boolean>>, th: Theme, era: Era? = null): Builder = Builder().apply {
        fun mix(a: Int, b: Int, t: Float): Int { var o = 0; for (s in intArrayOf(16, 8, 0)) o = o or (((a shr s and 255) + ((b shr s and 255) - (a shr s and 255)) * t).toInt() shl s); return o }
        // Vor 1888 gibt es weder Asphalt noch Laternen, vor den Autos keine Mittelstreifen
        val dirt = era?.wired == false; val lines = era?.cars != false
        val road = if (dirt) mix(mix(th.ground, 0xB98A5A, .55f), 0x6A4A30, .25f) else mix(th.street, 0x3A3846, .25f); val curb = if (dirt) mix(th.ground, 0xA8947A, .5f) else mix(th.street, 0xFFFFFF, .55f)
        box(-14f, -26f, -14f, size + 14f, -.4f, size + 14f, mix(th.ground, 0x2A2418, .15f)); box(-14f, -80f, -14f, size + 14f, -26f, size + 14f, 0x7A5238); box(-14f, -130f, -14f, size + 14f, -80f, size + 14f, 0x5B3C2C)
        for (k in 0 until (size / 46f).toInt()) { val x = k * 46f; soft(x, -26f, size + 12f, 25f, 12f + k * 7 % 9, 5f, 4f, mix(th.ground, 0x2A2418, .15f)); ball(x + 13f, -62f - k * 13 % 40, size + 12f, 9f + k % 4 * 3f, 7f, 5f, 0x8D8790, seg = 8, rings = 6) }
        quad(floatArrayOf(0f, 0f, 0f, size, 0f, 0f, size, 0f, size, 0f, 0f, size), road, OWN, 0f, -9f, 0f)
        fun flat(x0: Float, z0: Float, x1: Float, z1: Float, y: Float, c: Int) = quad(floatArrayOf(x0, y, z0, x1, y, z0, x1, y, z1, x0, y, z1), c, OWN, x0, y - 9f, z0)
        for (n in 0..cells) {
            val mid = n * cell + street / 2
            if (lines) for (q in 0 until cells) { val s = q * cell + street; var a = s + 22f; while (a < s + block - 34f) { flat(mid - 1.5f, a, mid + 1.5f, a + 16f, .35f, 0xF4EEDF); flat(a, mid - 1.5f, a + 16f, mid + 1.5f, .35f, 0xF4EEDF); a += 34f } }
            if (lines) for (q in 0..cells) for (k in 0..5) { val o = q * cell + 7f + k * 9f; val y = n * cell; if (n > 0) { flat(o, y - 14f, o + 5f, y - 2f, .35f, 0xF4EEDF); flat(y - 14f, o, y - 2f, o + 5f, .35f, 0xF4EEDF) } }
        }
        parks.forEachIndexed { idx, (x, z, park) ->
            val g = if (park) th.patch else th.ground
            soft(x + block / 2, -1f, z + block / 2, block / 2 + 7f, 3f, block / 2 + 7f, 1.6f, curb); soft(x + block / 2, -1f, z + block / 2, block / 2 - 1f, 4f, block / 2 - 1f, 1.6f, g)
            for (k in 0 until 26) {
                val q = (k * 7919 + idx * 3571) and 0xFFFF; val px = x + 12f + q % 246; val pz = z + 12f + (q / 246 * 53 + k * 41) % 246
                when (k % 5) {
                    0 -> at(px, LIFT, pz) { m.s(1f, .05f, .7f); ball(0f, 0f, 0f, 15f + k % 7, 8f, 15f, mix(g, 0xFFFFFF, .12f), seg = 12, rings = 4) }
                    1 -> { cyl(px, pz, .5f, .4f, LIFT, LIFT + 4.6f, 0x4E8A3C, seg = 4); ball(px, LIFT + 5.4f, pz, 1.8f, 1.3f, 1.8f, intArrayOf(0xFFD23A, 0xFF6F8F, 0xFFFFFF, 0xB48CFF)[k / 5 % 4], seg = 6, rings = 4) }
                    2 -> if (th != Theme.ICE) ball(px, LIFT, pz, 3f + k % 3, 2.2f, 2.6f, if (th == Theme.SUESS) intArrayOf(0xE8455A, 0x8FD0C8, 0xFFD23A)[k % 3] else if (th == Theme.HOELLE) 0x2A2028 else 0xA7A1AC, seg = 7, rings = 5)
                    else -> for (j in -1..1) at(px + j * 1.7f, LIFT, pz) { m.rz(-j * .35f); cyl(0f, 0f, .9f, 0f, 0f, 6.4f, mix(g, 0x1F4A22, .32f), seg = 4) }
                }
            }
            if (park) { at(x + block * .5f, LIFT + .1f, z + block * .52f) { m.s(1f, 1f, .56f); cyl(0f, 0f, 68f, 66f, 0f, 1.4f, 0xE9DDBB, seg = 26); cyl(0f, 0f, 62f, 62f, 1.4f, 1.8f, pond(th), seg = 26); cyl(-14f, -12f, 30f, 30f, 1.8f, 2f, mix(pond(th), 0xFFFFFF, .3f), seg = 20) } }
            for (k in 0..3) at(x + (if (k % 2 == 0) -3f else block + 3f), 2f, z + (if (k < 2) 20f else block - 20f)) { if (!dirt) with(Model.LAMP) { make() } else if (era != Era.STEINZEIT && k % 3 == 0) { cyl(0f, 0f, 1f, .8f, 0f, 17f, 0x6A4630, seg = 6); cyl(0f, 0f, 1.6f, 2.4f, 17f, 20f, 0x3A3036, seg = 7); cyl(0f, 0f, 1.8f, 0f, 20f, 26f, 0xFFA51F, LIGHT, 6) } }
        }
    }
}
