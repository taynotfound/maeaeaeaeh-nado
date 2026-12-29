package com.taynotfound.maehnado

import android.app.Activity
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.window.OnBackInvokedDispatcher
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.min

class MainActivity : Activity() {
    private lateinit var view: GameView
    private lateinit var audio: Audio

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        val store = Prefs(this)
        audio = Audio(this, store)
        view = GameView(this, Game(Art(resources.getFont(R.font.barlow_condensed_bold), resources.getFont(R.font.bowlby_one)), store, audio))
        setContentView(view)
        if (Build.VERSION.SDK_INT >= 33) onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { back() }
    }

    private fun back() = view.post { game -> if (!game.back()) runOnUiThread { finish() } }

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

    override fun onResume() { super.onResume(); audio.resume() }
    override fun onPause() { view.post { it.suspendPlay() }; audio.pause(); super.onPause() }
    override fun onDestroy() { audio.release(); super.onDestroy() }
}

class Prefs(ctx: Context) : Store {
    private val p = ctx.getSharedPreferences("spielstand", Context.MODE_PRIVATE)
    override var coins: Int get() = p.getInt("schrott", 0); set(v) = p.edit().putInt("schrott", v).apply()
    override var unlocked: Int get() = p.getInt("ort", 0); set(v) = p.edit().putInt("ort", v).apply()
    override var sound: Boolean get() = p.getBoolean("ton", true); set(v) = p.edit().putBoolean("ton", v).apply()
    override var vibration: Boolean get() = p.getBoolean("vibration", true); set(v) = p.edit().putBoolean("vibration", v).apply()
    override fun level(u: Up) = p.getInt("up_${u.name}", 0)
    override fun setLevel(u: Up, l: Int) = p.edit().putInt("up_${u.name}", l).apply()
    override fun medals(level: Int) = p.getInt("taler_$level", 0)
    override fun setMedals(level: Int, bits: Int) = p.edit().putInt("taler_$level", bits).apply()
}

class GameView(ctx: Context, private val game: Game) : SurfaceView(ctx), SurfaceHolder.Callback {
    private val inbox = ConcurrentLinkedQueue<(Game) -> Unit>()
    @Volatile private var running = false
    @Volatile private var w = 0
    @Volatile private var h = 0
    @Volatile private var insetTop = 0
    @Volatile private var insetBottom = 0
    private var thread: Thread? = null

    init {
        holder.addCallback(this)
        contentDescription = "Mähnado, Spielfläche"
    }

    fun post(f: (Game) -> Unit) { inbox += f }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        if (Build.VERSION.SDK_INT >= 28) insets.displayCutout.let { insetTop = it?.safeInsetTop ?: 0; insetBottom = it?.safeInsetBottom ?: 0 }
        return super.onApplyWindowInsets(insets)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        running = true
        thread = Thread(::loop, "Wirbel").also { it.start() }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) { w = width; h = height }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        running = false
        thread?.join()
        thread = null
    }

    private fun loop() {
        var last = SystemClock.elapsedRealtimeNanos()
        while (running) {
            while (true) (inbox.poll() ?: break)(game)
            val now = SystemClock.elapsedRealtimeNanos()
            // Lange Haenger nicht nachholen
            game.update(min(.05f, (now - last) / 1e9f))
            last = now
            if (w == 0) { Thread.sleep(8); continue }
            val c = (if (holder.surface.isValid) holder.lockHardwareCanvas() else null) ?: run { Thread.sleep(8); null } ?: continue
            try {
                game.layout(w, h, insetTop, insetBottom)
                game.draw(c)
            } finally {
                holder.unlockCanvasAndPost(c)
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val x = e.x; val y = e.y
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> post { it.down(x, y) }
            MotionEvent.ACTION_MOVE -> post { it.move(x, y) }
            MotionEvent.ACTION_UP -> { performClick(); post { it.up() } }
            MotionEvent.ACTION_CANCEL -> post { it.cancel() }
        }
        return true
    }

    override fun performClick(): Boolean { super.performClick(); return true }
}

/** SoundPool fuer Effekte, MediaPlayer fuer Polka und Wind. */
class Audio(ctx: Context, private val store: Store) : Speaker {
    private val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private val pool = SoundPool.Builder().setMaxStreams(10).setAudioAttributes(attrs).build()
    private val ids = IntArray(Sfx.entries.size)
    private val streams = IntArray(Sfx.entries.size)
    private val lastAt = LongArray(Sfx.entries.size)
    private val music = loop(ctx, R.raw.music)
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
            Sfx.THUNDER to R.raw.thunder, Sfx.STAGE to R.raw.stage, Sfx.PLING to R.raw.pling, Sfx.RAGE to R.raw.rage)
        for ((s, r) in res) ids[s.ordinal] = pool.load(ctx, r, 1)
    }

    private fun loop(ctx: Context, id: Int): MediaPlayer? = MediaPlayer.create(ctx, id, attrs, 0)?.apply { isLooping = true }

    override fun sound(s: Sfx, vol: Float, rate: Float) {
        if (!store.sound || !active) return
        val now = SystemClock.uptimeMillis(); val n = s.ordinal
        if (now - lastAt[n] < 55) return
        lastAt[n] = now
        val loud = s == Sfx.GOAT_LAUGH || s == Sfx.SPLAT || s == Sfx.FLY || s == Sfx.STAGE || s == Sfx.RAGE
        val fixed = loud || rate != 1f || s == Sfx.CLICK || s == Sfx.BUY || s == Sfx.STAGE || s == Sfx.RAGE
        val speed = if (fixed) rate else .9f + (now % 21) / 100f
        streams[n] = pool.play(ids[n], vol, vol, if (loud) 5 else 1, 0, speed.coerceIn(.5f, 2f))
    }

    override fun stop(s: Sfx) { pool.stop(streams[s.ordinal]) }

    override fun buzz(ms: Long) {
        if (store.vibration && active) vibrator?.takeIf { it.hasVibrator() }?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    @Synchronized override fun mood(m: Int) { mood = m; refresh() }
    override fun applySettings() { if (!store.sound) pool.autoPause(); synchronized(this) { refresh() } }
    @Synchronized fun resume() { active = true; pool.autoResume(); refresh() }
    @Synchronized fun pause() { active = false; pool.autoPause(); refresh() }

    private fun refresh() {
        val on = active && store.sound
        set(music, on && mood > 0, when (mood) { 3 -> .6f; 2 -> .34f; else -> .5f })
        // Im Maehlstrom dreht die Polka durch
        if (on && mood > 0) music?.runCatching { playbackParams = playbackParams.setSpeed(if (mood == 3) 1.3f else 1f) }
        set(wind, on && mood >= 2, if (mood == 3) .7f else .4f)
    }

    private fun set(p: MediaPlayer?, on: Boolean, vol: Float) {
        p ?: return
        p.setVolume(vol, vol)
        if (on && !p.isPlaying) p.start() else if (!on && p.isPlaying) p.pause()
    }

    @Synchronized fun release() { active = false; pool.release(); music?.release(); wind?.release() }
}
