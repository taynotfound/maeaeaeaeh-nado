package com.taynotfound.maehnado

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.FrameLayout
import android.window.OnBackInvokedDispatcher
import com.taynotfound.maehnado.gl.AndroidGl
import com.taynotfound.maehnado.gl.Scene
import java.util.concurrent.locks.ReentrantLock
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.opengles.GL10
import kotlin.concurrent.withLock
import kotlin.math.min

class MainActivity : Activity() {
    private lateinit var view: GameView
    private lateinit var audio: Audio
    private lateinit var update: SelfUpdate

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        val store = Prefs(this)
        audio = Audio(this, store)
        update = SelfUpdate(this)
        view = GameView(this, Game(Art(resources.getFont(R.font.barlow_condensed_bold), resources.getFont(R.font.bowlby_one)), store, audio, update))
        setContentView(view)
        if (Build.VERSION.SDK_INT >= 33) onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { back() }
    }

    private fun back() { if (!view.back()) finish() }

    @Deprecated("Nur noch fuer Android 12 und aelter")
    @Suppress("OVERRIDE_DEPRECATION", "GestureBackNavigation")
    override fun onBackPressed() { back() }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideBars()
    }

    @Suppress("DEPRECATION")
    private fun hideBars() {
        if (Build.VERSION.SDK_INT >= 30) window.insetsController?.run {
            hide(WindowInsets.Type.systemBars())
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    }

    override fun onResume() { super.onResume(); view.resume(); audio.resume(); update.check() }
    override fun onPause() { view.pause(); audio.pause(); super.onPause() }
    override fun onDestroy() { update.release(); audio.release(); super.onDestroy() }
}

class Prefs(ctx: Context) : Store {
    private val p = ctx.getSharedPreferences("spielstand", Context.MODE_PRIVATE)
    override var coins: Int get() = p.getInt("schrott", 0); set(v) = p.edit().putInt("schrott", v).apply()
    override var unlocked: Int get() = p.getInt("reise", -1).let { if (it >= 0) it else p.getInt("ort", 0).let { o -> if (o <= 0) 0 else (o * World.levels.size / 66).coerceIn(1, World.levels.size) } }; set(v) = p.edit().putInt("reise", v).apply()
    override var sound: Boolean get() = p.getBoolean("ton", true); set(v) = p.edit().putBoolean("ton", v).apply()
    override var vibration: Boolean get() = p.getBoolean("vibration", true); set(v) = p.edit().putBoolean("vibration", v).apply()
    override var story: Boolean get() = p.getBoolean("vorgeschichte", false); set(v) = p.edit().putBoolean("vorgeschichte", v).apply()
    override fun level(u: Up) = p.getInt("up_${u.name}", 0)
    override fun setLevel(u: Up, l: Int) = p.edit().putInt("up_${u.name}", l).apply()
    override fun medals(level: Int) = p.getInt("taler_$level", 0)
    override fun setMedals(level: Int, bits: Int) = p.edit().putInt("taler_$level", bits).apply()
    override var dna: Int get() = p.getInt("erbgut", 0); set(v) = p.edit().putInt("erbgut", v).apply()
    override fun tech(t: Tech) = p.getBoolean("tech_${t.name}", false)
    override fun learn(t: Tech) = p.edit().putBoolean("tech_${t.name}", true).apply()
    override fun note(key: String) = p.getInt("n_$key", 0)
    override fun note(key: String, v: Int) = p.edit().putInt("n_$key", v).apply()
    override fun film(f: Film) = p.getBoolean("film_${f.name}", false)
    override fun addFilm(f: Film) = p.edit().putBoolean("film_${f.name}", true).apply()
}

/** 3D-Buehne unten, gezeichnete Bedienung als durchsichtige Ebene darueber. */
class GameView(ctx: Context, private val game: Game) : FrameLayout(ctx), GLSurfaceView.Renderer {
    /** Fair, sonst laesst der Render-Thread auf langsamen Geraeten die Bedienung verhungern. */
    private val lock = ReentrantLock(true)
    private var insetTop = 0
    private var insetBottom = 0
    private var scene: Scene? = null
    private var glW = 1; private var glH = 1
    private var last = 0L
    private var slow = 0f; private var frames = 0
    @Volatile private var width3d = 1080
    @Volatile var fps = 0f; private set

    private val stage = GLSurfaceView(ctx).apply {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(::pickConfig)
        preserveEGLContextOnPause = true
        setRenderer(this@GameView)
    }

    private val overlay = object : View(ctx) {
        init { contentDescription = "Määääh-Nado, Spielfläche" }
        override fun onDraw(c: Canvas) {
            lock.withLock { game.layout(width, height, insetTop, insetBottom); game.draw(c) }
            postInvalidateOnAnimation()
        }
    }

    init { addView(stage); addView(overlay) }

    /** Kantenglaettung, wenn das Geraet sie kann. */
    private fun pickConfig(egl: EGL10, d: EGLDisplay): EGLConfig {
        val n = IntArray(1); val out = arrayOfNulls<EGLConfig>(1)
        for (samples in intArrayOf(4, 2, 0)) for (depth in intArrayOf(24, 16)) {
            val want = intArrayOf(EGL10.EGL_RENDERABLE_TYPE, 0x40, EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_DEPTH_SIZE, depth,
                EGL10.EGL_SAMPLE_BUFFERS, if (samples > 0) 1 else 0, EGL10.EGL_SAMPLES, samples, EGL10.EGL_NONE)
            if (egl.eglChooseConfig(d, want, out, 1, n) && n[0] > 0) return out[0]!!
        }
        error("Kein OpenGL ES 3")
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { super.onSizeChanged(w, h, ow, oh); resolution() }
    private fun resolution() { if (width > 0) { val w = min(width, width3d); stage.holder.setFixedSize(w, (height.toLong() * w / width).toInt()) } }

    fun pause() { lock.withLock { game.suspendPlay() }; stage.onPause() }
    fun resume() { last = 0L; stage.onResume() }
    fun back(): Boolean = lock.withLock { game.back() }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) { scene = Scene(AndroidGl()) }
    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) { glW = w; glH = h }

    override fun onDrawFrame(gl: GL10?) {
        val s = scene ?: return
        val now = SystemClock.elapsedRealtimeNanos()
        val real = if (last == 0L) .016f else (now - last) / 1e9f
        last = now
        lock.withLock {
            game.update(min(.05f, real))          // lange Haenger nicht nachholen
            game.shoot()?.let { s.collect(it, glW / glH.toFloat()) }
            game.cam = s.cam
        }
        s.render(glW, glH)
        tune(real)
    }

    /** Schwache Geraete bekommen weniger Pixel statt weniger Bilder. */
    private fun tune(dt: Float) {
        slow += dt
        if (++frames < 90) return
        fps = frames / slow; frames = 0; slow = 0f
        if (fps < 42f && width3d > 480) { width3d = (min(width3d, width) * .8f).toInt(); post(::resolution) }
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        if (Build.VERSION.SDK_INT >= 28) insets.displayCutout.let { insetTop = it?.safeInsetTop ?: 0; insetBottom = it?.safeInsetBottom ?: 0 }
        return super.onApplyWindowInsets(insets)
    }

    override fun onInterceptTouchEvent(e: MotionEvent) = true

    /** Finger, der lenkt. */
    private var thumb = -1

    override fun onTouchEvent(e: MotionEvent): Boolean {
        lock.withLock {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> { val n = e.actionIndex; if (game.busy) game.second() else { thumb = e.getPointerId(n); game.down(e.getX(n), e.getY(n)) } }
                MotionEvent.ACTION_MOVE -> { val n = e.findPointerIndex(thumb); if (n >= 0) game.move(e.getX(n), e.getY(n)) }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> if (e.getPointerId(e.actionIndex) == thumb) { thumb = -1; game.up() }
                MotionEvent.ACTION_CANCEL -> game.cancel()
            }
        }
        if (e.actionMasked == MotionEvent.ACTION_UP) performClick()
        return true
    }

    override fun performClick(): Boolean { super.performClick(); return true }
}

/** SoundPool fuer Effekte, MediaPlayer fuer Polka und Wind. */
class Audio(ctx: Context, private val store: Store) : Speaker {
    private val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private val pool = SoundPool.Builder().setMaxStreams(16).setAudioAttributes(attrs).build()
    private val ids = IntArray(Sfx.entries.size)
    private val streams = IntArray(Sfx.entries.size)
    private val lastAt = LongArray(Sfx.entries.size)
    private val tracks = arrayOf(loop(ctx, R.raw.music), loop(ctx, R.raw.music2))
    private var track = 0
    private var pitch = 1f
    private val music get() = tracks[track]
    private val wind = loop(ctx, R.raw.wind)
    private val vibrator = @Suppress("DEPRECATION") (ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
    private var mood = 1
    private var active = false

    init {
        val res = mapOf(
            Sfx.GOAT_LAUGH to R.raw.goat_laugh, Sfx.GOAT_SHORT to R.raw.goat_short, Sfx.GOAT_SHORT2 to R.raw.goat_short2, Sfx.SPLAT to R.raw.splat,
            Sfx.FLY to R.raw.fly, Sfx.BRAIN to R.raw.brain, Sfx.CRUNCH to R.raw.crunch, Sfx.SMALL to R.raw.small, Sfx.CHOMP to R.raw.chomp,
            Sfx.SQUID to R.raw.squid, Sfx.KIDS to R.raw.kids, Sfx.FREEZE to R.raw.freeze, Sfx.SPLASH to R.raw.splash, Sfx.TIRE to R.raw.tire,
            Sfx.GUST to R.raw.gust, Sfx.CLICK to R.raw.click, Sfx.NOPE to R.raw.nope, Sfx.BUY to R.raw.buy,
            Sfx.THUNDER to R.raw.thunder, Sfx.STAGE to R.raw.stage, Sfx.PLING to R.raw.pling, Sfx.RAGE to R.raw.rage,
            Sfx.SCREAM to R.raw.scream, Sfx.SCREAM2 to R.raw.scream2, Sfx.FLUSH to R.raw.flush, Sfx.NEWS to R.raw.news,
            Sfx.MOO to R.raw.moo, Sfx.MOO2 to R.raw.moo2, Sfx.OMA to R.raw.oma, Sfx.BONK to R.raw.bonk, Sfx.TUBA to R.raw.tuba, Sfx.FART to R.raw.fart,
            Sfx.FART2 to R.raw.fart2, Sfx.BURP to R.raw.burp, Sfx.BOING to R.raw.boing, Sfx.HONK to R.raw.honk, Sfx.ALARM to R.raw.alarm, Sfx.DISCO to R.raw.disco,
            Sfx.KACHING to R.raw.kaching, Sfx.BOSS to R.raw.boss, Sfx.BOSS_HIT to R.raw.boss_hit, Sfx.BOSS_DEAD to R.raw.boss_dead, Sfx.DUCK to R.raw.duck, Sfx.NOOT to R.raw.noot,
            Sfx.TROMBONE to R.raw.trombone, Sfx.SLIDE to R.raw.slide, Sfx.CROWD to R.raw.crowd, Sfx.DRUM to R.raw.drum, Sfx.HICCUP to R.raw.hiccup, Sfx.BLUBB to R.raw.blubb,
            Sfx.SHEEP to R.raw.sheep, Sfx.BELL to R.raw.bell,
            Sfx.ZAP to R.raw.zap, Sfx.HISS to R.raw.hiss, Sfx.BOOM to R.raw.boom, Sfx.ZOMBIE to R.raw.zombie, Sfx.SQUIRREL to R.raw.squirrel,
            Sfx.DEMON to R.raw.demon, Sfx.COUGH to R.raw.cough, Sfx.DNA to R.raw.dna, Sfx.TAPE to R.raw.tape,
            Sfx.LAMA to R.raw.lama, Sfx.NEEDLE to R.raw.needle, Sfx.HORN to R.raw.horn, Sfx.HOWL to R.raw.howl, Sfx.DOOM to R.raw.doom, Sfx.HAMMER to R.raw.hammer, Sfx.GLITTER to R.raw.glitter,
            Sfx.CREEP to R.raw.creep, Sfx.MUSICBOX to R.raw.musicbox, Sfx.GIGGLE to R.raw.giggle, Sfx.POP to R.raw.pop, Sfx.FLIP to R.raw.flip)
        for ((s, r) in res) ids[s.ordinal] = pool.load(ctx, r, 1)
    }

    private fun loop(ctx: Context, id: Int): MediaPlayer? = MediaPlayer.create(ctx, id, attrs, 0)?.apply { isLooping = true }

    override fun sound(s: Sfx, vol: Float, rate: Float) {
        if (!store.sound || !active) return
        val now = SystemClock.uptimeMillis(); val n = s.ordinal
        if (now - lastAt[n] < 55) return
        lastAt[n] = now
        val loud = s == Sfx.GOAT_LAUGH || s == Sfx.SPLAT || s == Sfx.FLY || s == Sfx.STAGE || s == Sfx.RAGE || s == Sfx.BOSS || s == Sfx.BOSS_DEAD || s == Sfx.DISCO || s == Sfx.CREEP || s == Sfx.MUSICBOX || s == Sfx.DOOM
        val fixed = loud || rate != 1f || s == Sfx.CLICK || s == Sfx.BUY || s == Sfx.STAGE || s == Sfx.RAGE
        val speed = if (fixed) rate else .9f + (now % 21) / 100f
        streams[n] = pool.play(ids[n], vol, vol, if (loud) 5 else 1, 0, speed.coerceIn(.5f, 2f))
    }

    override fun stop(s: Sfx) { pool.stop(streams[s.ordinal]) }

    override fun buzz(ms: Long) {
        if (store.vibration && active) vibrator?.takeIf { it.hasVibrator() }?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    @Synchronized override fun mood(m: Int) { mood = m; refresh() }
    @Synchronized override fun world(pitch: Float, track: Int) { this.pitch = pitch; if (track != this.track) { set(music, false, 0f); this.track = track }; refresh() }
    override fun applySettings() { if (!store.sound) pool.autoPause(); synchronized(this) { refresh() } }
    @Synchronized fun resume() { active = true; pool.autoResume(); refresh() }
    @Synchronized fun pause() { active = false; pool.autoPause(); refresh() }

    private fun refresh() {
        val on = active && store.sound
        set(music, on && mood > 0, when (mood) { 3 -> .6f; 2 -> .34f; else -> .5f })
        // Im Maehlstrom dreht die Polka durch
        if (on && mood > 0) music?.runCatching { playbackParams = playbackParams.setSpeed(if (mood == 3) 1.3f else 1f).setPitch(pitch) }
        set(wind, on && mood >= 2, if (mood == 3) .7f else .4f)
    }

    private fun set(p: MediaPlayer?, on: Boolean, vol: Float) {
        p ?: return
        p.setVolume(vol, vol)
        if (on && !p.isPlaying) p.start() else if (!on && p.isPlaying) p.pause()
    }

    @Synchronized fun release() { active = false; pool.release(); tracks.forEach { it?.release() }; wind?.release() }
}
