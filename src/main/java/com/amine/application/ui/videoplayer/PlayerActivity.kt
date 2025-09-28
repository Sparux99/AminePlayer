package com.amine.application.ui.videoplayer

import android.annotation.SuppressLint
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.SeekBar
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.amine.application.R
import java.util.Locale
import kotlin.math.abs

enum class LockState { UNLOCKED, LOCKED_VISIBLE, LOCKED_HIDDEN }
enum class GestureMode { NONE, SEEK }

class PlayerActivity : AppCompatActivity() {

    private lateinit var playerView: PlayerView
    private var player: ExoPlayer? = null

    // Views for Controls
    private lateinit var overlay: View
    private lateinit var bottomBar: View
    private lateinit var btnPlayPause: ImageButton
    private lateinit var btnReplay: ImageButton // <-- الزر الجديد
    private lateinit var btnSkipBack: ImageButton
    private lateinit var btnSkipForward: ImageButton
    private lateinit var btnFullscreen: ImageButton
    private lateinit var btnLock: ImageButton
    private lateinit var btnSpeed: ImageButton
    private lateinit var seekBar: SeekBar
    private lateinit var tvCurrentTime: TextView
    private lateinit var tvTotalTime: TextView
    private lateinit var tvOverlay: TextView

    // ... باقي المتغيرات كما هي ...
    private var gestureMode: GestureMode = GestureMode.NONE
    private var isDragging = false
    private var startX = 0f
    private var startY = 0f
    private var lockState = LockState.UNLOCKED
    private var initialPosition = 0L
    private var initialSeekPosition = 0L
    private val handler = Handler(Looper.getMainLooper())
    private val autoHideDelay = 3000L
    private val lockButtonHideDelay = 2000L
    private val gestureUIHideDelay = 1000L
    private val textHideDelay = 1000L
    private val gestureTolerance = 20f
    private val hideControlsRunnable = Runnable { hideControls() }
    private val hideLockButtonRunnable = Runnable {
        if (lockState == LockState.LOCKED_VISIBLE) {
            lockState = LockState.LOCKED_HIDDEN
            applyState()
        }
    }
    private val hideGestureUIRunnable = Runnable { tvOverlay.visibility = View.GONE }
    private val hideOverlayTextRunnable = Runnable { tvOverlay.visibility = View.GONE }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        initializeViews()
        enableImmersive(true)

        savedInstanceState?.let {
            lockState = LockState.valueOf(it.getString("lockState", LockState.UNLOCKED.name))
            initialPosition = it.getLong("position", 0L)
        } ?: run {
            initialPosition = 0L
        }

        val onBackPressedCallback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (lockState != LockState.UNLOCKED) {
                    exitLock()
                } else {
                    isEnabled = false
                    this@PlayerActivity.onBackPressedDispatcher.onBackPressed()
                }
            }
        }
        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)

        setupPlayer()
        setupControls()

        if (lockState != LockState.UNLOCKED) {
            lockState = LockState.LOCKED_VISIBLE
            applyState()
            handler.postDelayed(hideLockButtonRunnable, lockButtonHideDelay)
        } else {
            showControls()
        }
    }

    private fun initializeViews() {
        playerView = findViewById(R.id.player_view)
        overlay = findViewById(R.id.overlay)
        bottomBar = findViewById(R.id.bottom_bar)
        btnPlayPause = findViewById(R.id.btn_play_pause)
        btnReplay = findViewById(R.id.btn_replay) // <-- تهيئة الزر الجديد
        btnSkipBack = findViewById(R.id.btn_skip_back)
        btnSkipForward = findViewById(R.id.btn_skip_forward)
        btnFullscreen = findViewById(R.id.btn_fullscreen)
        btnLock = findViewById(R.id.btn_lock)
        btnSpeed = findViewById(R.id.btn_speed)
        seekBar = findViewById(R.id.seekBar)
        tvCurrentTime = findViewById(R.id.tv_position)
        tvTotalTime = findViewById(R.id.tv_duration)
        tvOverlay = findViewById(R.id.tv_overlay)
    }

    private fun setupPlayer() {
        player = ExoPlayer.Builder(this).build().also { exoPlayer ->
            playerView.player = exoPlayer
            intent?.dataString?.let {
                val mediaItem = MediaItem.fromUri(Uri.parse(it))
                exoPlayer.setMediaItem(mediaItem)
                exoPlayer.seekTo(initialPosition)
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
            }

            exoPlayer.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    updatePlayIcon()
                    updateUiForPlaybackState(playbackState) // <-- دالة جديدة لإدارة الأزرار
                    if (playbackState == Player.STATE_READY) {
                        tvTotalTime.text = formatTime(exoPlayer.duration)
                        seekBar.max = (exoPlayer.duration / 1000).toInt()
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    updatePlayIcon()
                    if (isPlaying) {
                        handler.post(updateProgressRunnable)
                    }
                }
            })
        }
    }

    // دالة جديدة لإظهار/إخفاء زر التشغيل والإعادة
    private fun updateUiForPlaybackState(state: Int) {
        if (state == Player.STATE_ENDED) {
            btnReplay.visibility = View.VISIBLE
            btnPlayPause.visibility = View.GONE
            showControls() // إظهار شريط التحكم ليرى المستخدم زر الإعادة
        } else {
            btnReplay.visibility = View.GONE
            btnPlayPause.visibility = View.VISIBLE
        }
    }


    @SuppressLint("ClickableViewAccessibility")
    private fun setupControls() {
        // ... إعدادات الأزرار الأخرى كما هي ...
        btnFullscreen.setOnClickListener { toggleFullscreen(); showControls() }
        btnLock.setOnClickListener {
            when (lockState) {
                LockState.UNLOCKED -> enterLock()
                LockState.LOCKED_VISIBLE, LockState.LOCKED_HIDDEN -> exitLock()
            }
        }
        val skipMs = 10000L
        btnPlayPause.setOnClickListener {
            player?.let { p ->
                if (p.playbackState == Player.STATE_ENDED) { // هذا الشرط لم يعد ضروريًا ولكنه لا يضر
                    p.seekTo(0)
                    p.play()
                } else {
                    togglePlayPause()
                }
            }
            showControls()
        }
        btnSkipBack.setOnClickListener { skipSeconds(-skipMs); showControls() }
        btnSkipForward.setOnClickListener { skipSeconds(skipMs); showControls() }
        btnSpeed.setOnClickListener { v ->
            val popup = PopupMenu(this, v)
            val speeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
            speeds.forEachIndexed { index, speed ->
                popup.menu.add(0, index, index, "${speed}x")
            }
            popup.setOnMenuItemClickListener { item ->
                val speed = speeds[item.itemId]
                player?.setPlaybackParameters(PlaybackParameters(speed))
                showOverlayText("Speed: ${speed}x")
                true
            }
            popup.show()
        }

        // <-- إضافة مستمع النقر لزر الإعادة
        btnReplay.setOnClickListener {
            player?.seekTo(0)
            player?.play()
            // سيتم إخفاء زر الإعادة وإظهار زر الإيقاف تلقائيًا عبر onPlaybackStateChanged
        }

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) tvCurrentTime.text = formatTime(progress * 1000L)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {
                if (lockState == LockState.UNLOCKED) handler.removeCallbacks(hideControlsRunnable)
            }
            override fun onStopTrackingTouch(sb: SeekBar?) {
                player?.seekTo((sb?.progress ?: 0) * 1000L)
                if (lockState == LockState.UNLOCKED) handler.postDelayed(hideControlsRunnable, autoHideDelay)
            }
        })

        // ... مستمع اللمس playerView.setOnTouchListener كما هو ...
        playerView.setOnTouchListener { _, event ->
            if (lockState != LockState.UNLOCKED) {
                if (event.action == MotionEvent.ACTION_UP) {
                    if (lockState == LockState.LOCKED_HIDDEN) {
                        lockState = LockState.LOCKED_VISIBLE
                        applyState()
                        handler.removeCallbacks(hideLockButtonRunnable)
                        handler.postDelayed(hideLockButtonRunnable, lockButtonHideDelay)
                    } else if (lockState == LockState.LOCKED_VISIBLE) {
                        lockState = LockState.LOCKED_HIDDEN
                        applyState()
                    }
                }
                return@setOnTouchListener true
            }

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.x
                    startY = event.y
                    isDragging = true
                    gestureMode = GestureMode.NONE
                    initialSeekPosition = player?.currentPosition ?: 0L
                    handler.removeCallbacks(hideControlsRunnable)
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!isDragging) return@setOnTouchListener true
                    val dx = event.x - startX
                    val dy = event.y - startY

                    if (gestureMode == GestureMode.NONE && abs(dx) > abs(dy) && abs(dx) > gestureTolerance) {
                        gestureMode = GestureMode.SEEK
                        if (overlay.visibility != View.VISIBLE) showControls()
                    }

                    if (gestureMode == GestureMode.SEEK) {
                        handleSeekGesture(dx)
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (isDragging) {
                        if (gestureMode == GestureMode.NONE) {
                            toggleControlsVisibility()
                        } else {
                            handler.postDelayed(hideGestureUIRunnable, gestureUIHideDelay)
                        }
                    }
                    isDragging = false
                    gestureMode = GestureMode.NONE
                    if (overlay.isVisible) {
                        handler.removeCallbacks(hideControlsRunnable)
                        handler.postDelayed(hideControlsRunnable, autoHideDelay)
                    }
                }
            }
            true
        }
    }


    private fun hideBarsKeepingLockVisible() {
        bottomBar.isVisible = false
    }

    private fun applyState() {
        when (lockState) {
            LockState.UNLOCKED -> {
                overlay.visibility = View.VISIBLE
                bottomBar.isVisible = true
                seekBar.isEnabled = true
                btnLock.setImageResource(R.drawable.ic_lock_open)
                btnLock.isVisible = true
                btnLock.isEnabled = true
                playerView.isClickable = true
                enableImmersive(true)
            }
            LockState.LOCKED_VISIBLE -> {
                overlay.visibility = View.VISIBLE
                hideBarsKeepingLockVisible()
                seekBar.isEnabled = false
                btnLock.setImageResource(R.drawable.ic_lock_closed)
                btnLock.isVisible = true
                btnLock.isEnabled = true
                btnLock.bringToFront()
                playerView.isClickable = false
                btnPlayPause.isVisible = false // <-- التأكيد على الإخفاء
                enableImmersive(true)
            }
            LockState.LOCKED_HIDDEN -> {
                overlay.visibility = View.GONE
                bottomBar.isVisible = false
                btnLock.isVisible = false
                seekBar.isEnabled = false
                playerView.isClickable = false
                btnPlayPause.isVisible = false // <-- التأكيد على الإخفاء
                enableImmersive(true)
            }
        }
    }

    // ... باقي الدوال كما هي بدون تغيير ...
    private fun enterLock() {
        lockState = LockState.LOCKED_VISIBLE
        applyState()
        handler.removeCallbacks(hideControlsRunnable)
        handler.removeCallbacks(hideLockButtonRunnable)
        handler.postDelayed(hideLockButtonRunnable, lockButtonHideDelay)
    }

    private fun exitLock() {
        lockState = LockState.UNLOCKED
        applyState()
        handler.removeCallbacks(hideLockButtonRunnable)
        showControls()
    }


    private fun showControls() {
        if (lockState == LockState.UNLOCKED) {
            overlay.visibility = View.VISIBLE
            bottomBar.isVisible = true
            btnLock.isVisible = true
            handler.removeCallbacks(hideControlsRunnable)
            handler.postDelayed(hideControlsRunnable, autoHideDelay)
        } else if (lockState == LockState.LOCKED_VISIBLE) {
            btnLock.isVisible = true
            btnLock.bringToFront()
            overlay.visibility = View.VISIBLE
            hideBarsKeepingLockVisible()
            handler.removeCallbacks(hideLockButtonRunnable)
            handler.postDelayed(hideLockButtonRunnable, lockButtonHideDelay)
            enableImmersive(true)
        }
    }

    private fun hideControls() {
        if (lockState == LockState.UNLOCKED) {
            overlay.visibility = View.GONE
            enableImmersive(true)
        }
    }

    private fun toggleControlsVisibility() {
        if (player?.playbackState == Player.STATE_ENDED) {
            showControls()
            return
        }

        if (lockState == LockState.UNLOCKED) {
            if (overlay.visibility == View.VISIBLE) {
                hideControls()
            } else {
                showControls()
            }
        } else if (lockState == LockState.LOCKED_VISIBLE) {
            lockState = LockState.LOCKED_HIDDEN
            applyState()
        } else if (lockState == LockState.LOCKED_HIDDEN) {
            lockState = LockState.LOCKED_VISIBLE
            applyState()
            handler.removeCallbacks(hideLockButtonRunnable)
            handler.postDelayed(hideLockButtonRunnable, lockButtonHideDelay)
        }
    }

    private fun togglePlayPause() {
        player?.let {
            if (it.isPlaying) it.pause() else it.play()
        }
    }

    private fun updatePlayIcon() {
        val playing = player?.isPlaying == true && player?.playbackState != Player.STATE_ENDED
        btnPlayPause.setImageResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play)
    }

    private val updateProgressRunnable = object : Runnable {
        override fun run() {
            player?.let {
                if (it.playbackState != Player.STATE_IDLE && it.playbackState != Player.STATE_ENDED) {
                    val position = it.currentPosition
                    tvCurrentTime.text = formatTime(position)
                    seekBar.progress = (position / 1000).toInt()
                }
                if (it.isPlaying) {
                    handler.postDelayed(this, 1000)
                }
            }
        }
    }

    private fun skipSeconds(deltaMs: Long) {
        player?.let { p ->
            val duration = p.duration.takeIf { it > 0 } ?: return
            var newPos = p.currentPosition + deltaMs
            newPos = newPos.coerceIn(0, duration)
            p.seekTo(newPos)
            showOverlayText("${if (deltaMs >= 0) "+" else ""}${formatTime(abs(deltaMs))}")
        }
    }

    private fun showOverlayText(text: String) {
        tvOverlay.text = text
        tvOverlay.visibility = View.VISIBLE
        handler.removeCallbacks(hideOverlayTextRunnable)
        handler.postDelayed(hideOverlayTextRunnable, textHideDelay)
    }

    private fun handleSeekGesture(dx: Float) {
        player?.let { p ->
            val duration = p.duration
            if (duration <= 0) return

            val screenW = resources.displayMetrics.widthPixels.toFloat()
            if (screenW == 0f) return

            val maxSeekDeltaMs = (duration * 0.5f).toLong().coerceAtMost(120000L) // <-- زيادة الحساسية
            val deltaMs = ((dx / screenW) * maxSeekDeltaMs).toLong()
            val targetPosition = (initialSeekPosition + deltaMs).coerceIn(0L, duration)

            p.seekTo(targetPosition)
            tvCurrentTime.text = formatTime(targetPosition)
            seekBar.progress = (targetPosition / 1000).toInt()
            showOverlayText("Seek: ${formatTime(targetPosition)}")
        }
    }

    private fun formatTime(milliseconds: Long): String {
        if (milliseconds < 0) return "00:00"
        val totalSeconds = milliseconds / 1000
        val seconds = totalSeconds % 60
        val minutes = (totalSeconds / 60) % 60
        val hours = totalSeconds / 3600
        return if (hours > 0) String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
        else String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }

    private fun enableImmersive(enable: Boolean) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, playerView)
        if (enable) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun toggleFullscreen() {
        val currentOrientation = resources.configuration.orientation
        requestedOrientation = if (currentOrientation == Configuration.ORIENTATION_LANDSCAPE) {
            ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE
        }
    }

    override fun onPause() {
        super.onPause()
        player?.playWhenReady = false
    }

    override fun onDestroy() {
        super.onDestroy()
        player?.release()
        player = null
        handler.removeCallbacksAndMessages(null)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("lockState", lockState.name)
        player?.let { outState.putLong("position", it.currentPosition) }
    }



    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enableImmersive(true)
        }
    }
}