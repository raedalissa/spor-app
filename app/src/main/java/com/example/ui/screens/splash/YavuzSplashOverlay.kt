package com.example.ui.screens.splash

import android.content.Context
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.graphics.drawable.Animatable2
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.view.Surface
import android.view.TextureView
import android.widget.ImageView
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.R
import com.example.data.SampleAcademyData
import com.example.localization.AppStrings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object YavuzSplashPolicy {
  const val TARGET_VIDEO_DURATION_MS = 3_120L
  const val MAX_SAFETY_TIMEOUT_MS = 4_200L
  const val POST_INIT_VIDEO_SAFETY_MS = 3_500L

  fun isYavuz27Center(
    centerId: String,
    academyNameAr: String = "",
    academyNameTr: String = "",
    flavorEnabled: Boolean = BuildConfig.YAVUZ27_SPLASH_ENABLED,
  ): Boolean {
    if (!flavorEnabled) return false
    val normalizedId = centerId.trim().lowercase()
    if (normalizedId.isBlank()) return false
    val configuredCenterId = BuildConfig.YAVUZ27_CENTER_ID.trim().lowercase()
    if (
      normalizedId == configuredCenterId ||
      normalizedId == SampleAcademyData.YAVUZ27_CENTER_ID.lowercase() ||
      normalizedId == SampleAcademyData.LEGACY_PRIMARY_CENTER_ID.lowercase() ||
      normalizedId == "yavuz27" ||
      normalizedId.contains("yavuz27")
    ) {
      return true
    }
    val combinedName = "$academyNameAr $academyNameTr".lowercase()
    return combinedName.contains("yavuz27") || combinedName.contains("yavuz 27")
  }
}

enum class SplashPhase {
  INITIALIZING,
  PLAYING_VIDEO,
  DISMISSED,
}

data class SplashGateInput(
  val isSessionInitialized: Boolean,
  val isYavuz27Center: Boolean,
  val videoCompleted: Boolean,
  val videoError: Boolean,
  val safetyTimeoutReached: Boolean,
  val alreadyDismissed: Boolean,
)

fun resolveSplashPhase(input: SplashGateInput): SplashPhase {
  if (input.alreadyDismissed || input.safetyTimeoutReached) {
    return SplashPhase.DISMISSED
  }
  if (!input.isSessionInitialized) {
    return SplashPhase.INITIALIZING
  }
  if (!input.isYavuz27Center) {
    return SplashPhase.DISMISSED
  }
  if (input.videoCompleted || input.videoError) {
    return SplashPhase.DISMISSED
  }
  return SplashPhase.PLAYING_VIDEO
}

interface SplashVideoHandle {
  fun pause()
  fun resume()
  fun release()
}

@RequiresApi(Build.VERSION_CODES.P)
private class AnimatedWebpSplashPlayer(
  private val context: Context,
  private val scope: CoroutineScope,
  private val drawableResId: Int,
  private val shouldAutoStart: () -> Boolean,
  private val onFinished: () -> Unit,
  private val onError: () -> Unit,
) : SplashVideoHandle {

  private var animatedDrawable: AnimatedImageDrawable? = null
  private var attachedImageView: ImageView? = null
  private var animationCallback: Animatable2.AnimationCallback? = null
  private var isReleased = false
  private var pausedByLifecycle = false

  fun attachImageView(imageView: ImageView) {
    attachedImageView = imageView
    if (animatedDrawable != null || isReleased) return

    scope.launch {
      val decoded =
        withContext(Dispatchers.IO) {
          runCatching {
            val source = ImageDecoder.createSource(context.resources, drawableResId)
            ImageDecoder.decodeDrawable(source)
          }.getOrNull()
        }

      if (isReleased) {
        (decoded as? AnimatedImageDrawable)?.stop()
        return@launch
      }

      val anim = decoded as? AnimatedImageDrawable
      if (anim == null) {
        onError()
        return@launch
      }

      animatedDrawable = anim
      anim.repeatCount = 0
      val callback =
        object : Animatable2.AnimationCallback() {
          override fun onAnimationEnd(drawable: Drawable?) {
            if (!isReleased) {
              release()
              onFinished()
            }
          }
        }
      animationCallback = callback
      anim.registerAnimationCallback(callback)
      attachedImageView?.setImageDrawable(anim)
      if (shouldAutoStart()) {
        pausedByLifecycle = false
        anim.start()
      } else {
        pausedByLifecycle = true
      }
    }
  }

  override fun pause() {
    if (isReleased) return
    val anim = animatedDrawable ?: return
    if (anim.isRunning) {
      pausedByLifecycle = true
      anim.stop()
    }
  }

  override fun resume() {
    if (isReleased) return
    val anim = animatedDrawable ?: return
    if (pausedByLifecycle && !anim.isRunning) {
      pausedByLifecycle = false
      anim.start()
    }
  }

  override fun release() {
    if (isReleased) return
    isReleased = true
    pausedByLifecycle = false
    val anim = animatedDrawable
    animatedDrawable = null
    val cb = animationCallback
    animationCallback = null
    if (anim != null) {
      if (cb != null) {
        runCatching { anim.unregisterAnimationCallback(cb) }
      }
      runCatching { anim.clearAnimationCallbacks() }
      runCatching { anim.stop() }
    }
    attachedImageView?.setImageDrawable(null)
    attachedImageView = null
  }
}

private class LegacyMediaSplashPlayer(
  private val context: Context,
  private val rawResId: Int,
  private val shouldAutoStart: () -> Boolean,
  private val onVideoFinished: () -> Unit,
  private val onVideoError: () -> Unit,
) : SplashVideoHandle {

  private var mediaPlayer: MediaPlayer? = null
  private var surface: Surface? = null
  private var isPrepared = false
  private var isReleased = false
  private var pausedByLifecycle = false
  private var pendingStartOnResume = false

  fun attachTextureView(textureView: TextureView) {
    if (textureView.isAvailable && textureView.surfaceTexture != null) {
      startWithSurfaceTexture(textureView, textureView.surfaceTexture!!)
    }
    textureView.surfaceTextureListener =
      object : TextureView.SurfaceTextureListener {
        override fun onSurfaceTextureAvailable(
          surfaceTexture: SurfaceTexture,
          width: Int,
          height: Int,
        ) {
          startWithSurfaceTexture(textureView, surfaceTexture)
        }

        override fun onSurfaceTextureSizeChanged(
          surfaceTexture: SurfaceTexture,
          width: Int,
          height: Int,
        ) {
          val mp = mediaPlayer ?: return
          if (isPrepared) {
            applyCenterCropTransform(textureView, mp.videoWidth, mp.videoHeight)
          }
        }

        override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
          release()
          return true
        }

        override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
      }
  }

  private fun startWithSurfaceTexture(
    textureView: TextureView,
    surfaceTexture: SurfaceTexture,
  ) {
    if (isReleased || mediaPlayer != null) return
    val createdSurface = Surface(surfaceTexture)
    surface = createdSurface
    val mp = MediaPlayer()
    mediaPlayer = mp
    try {
      val videoUri = Uri.parse("android.resource://${context.packageName}/$rawResId")
      mp.setDataSource(context, videoUri)
      mp.setSurface(createdSurface)
      mp.setVolume(0f, 0f)
      mp.isLooping = false
      mp.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
      mp.setOnVideoSizeChangedListener { _, width, height ->
        applyCenterCropTransform(textureView, width, height)
      }
      mp.setOnPreparedListener { preparedPlayer ->
        if (isReleased) return@setOnPreparedListener
        isPrepared = true
        applyCenterCropTransform(
          textureView,
          preparedPlayer.videoWidth,
          preparedPlayer.videoHeight,
        )
        if (shouldAutoStart()) {
          pausedByLifecycle = false
          pendingStartOnResume = false
          runCatching { preparedPlayer.start() }.onFailure {
            release()
            onVideoError()
          }
        } else {
          pendingStartOnResume = true
        }
      }
      mp.setOnCompletionListener {
        if (!isReleased) {
          release()
          onVideoFinished()
        }
      }
      mp.setOnErrorListener { _, _, _ ->
        if (!isReleased) {
          release()
          onVideoError()
        }
        true
      }
      mp.prepareAsync()
    } catch (_: Throwable) {
      release()
      onVideoError()
    }
  }

  override fun pause() {
    if (isReleased) return
    val mp = mediaPlayer ?: return
    if (isPrepared) {
      val playing = runCatching { mp.isPlaying }.getOrDefault(false)
      if (playing) {
        pausedByLifecycle = true
        runCatching { mp.pause() }
      }
    } else {
      pendingStartOnResume = true
    }
  }

  override fun resume() {
    if (isReleased) return
    val mp = mediaPlayer ?: return
    if (isPrepared && (pausedByLifecycle || pendingStartOnResume)) {
      pausedByLifecycle = false
      pendingStartOnResume = false
      runCatching { mp.start() }.onFailure {
        release()
        onVideoError()
      }
    }
  }

  override fun release() {
    if (isReleased) return
    isReleased = true
    isPrepared = false
    pausedByLifecycle = false
    pendingStartOnResume = false
    val mp = mediaPlayer
    mediaPlayer = null
    if (mp != null) {
      runCatching {
        if (mp.isPlaying) {
          mp.stop()
        }
      }
      runCatching { mp.setSurface(null) }
      runCatching { mp.setOnPreparedListener(null) }
      runCatching { mp.setOnCompletionListener(null) }
      runCatching { mp.setOnErrorListener(null) }
      runCatching { mp.setOnVideoSizeChangedListener(null) }
      runCatching { mp.release() }
    }
    val ownedSurface = surface
    surface = null
    if (ownedSurface != null) {
      runCatching { ownedSurface.release() }
    }
  }
}

private fun applyCenterCropTransform(
  textureView: TextureView,
  videoWidth: Int,
  videoHeight: Int,
) {
  val viewWidth = textureView.width.toFloat()
  val viewHeight = textureView.height.toFloat()
  if (viewWidth <= 0f || viewHeight <= 0f || videoWidth <= 0 || videoHeight <= 0) return

  val viewRatio = viewWidth / viewHeight
  val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
  val scaleX: Float
  val scaleY: Float
  if (videoRatio > viewRatio) {
    scaleX = videoRatio / viewRatio
    scaleY = 1f
  } else {
    scaleX = 1f
    scaleY = viewRatio / videoRatio
  }
  val matrix = Matrix().apply { setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f) }
  textureView.setTransform(matrix)
}

@Composable
fun YavuzSplashGate(
  isSessionInitialized: Boolean,
  activeCenterId: String,
  academyNameAr: String,
  academyNameTr: String,
  strings: AppStrings,
  flavorEnabled: Boolean = BuildConfig.YAVUZ27_SPLASH_ENABLED,
  safetyTimeoutMs: Long = YavuzSplashPolicy.MAX_SAFETY_TIMEOUT_MS,
  postInitVideoSafetyMs: Long = YavuzSplashPolicy.POST_INIT_VIDEO_SAFETY_MS,
  playerHandleFactory: ((onFinished: () -> Unit, onError: () -> Unit) -> SplashVideoHandle)? = null,
  onSplashDismissed: () -> Unit = {},
  content: @Composable (isSplashVisible: Boolean) -> Unit,
) {
  var videoCompleted by remember { mutableStateOf(false) }
  var videoError by remember { mutableStateOf(false) }
  var safetyTimeoutReached by remember { mutableStateOf(false) }
  var latchedDismissed by remember { mutableStateOf(false) }

  val isYavuzCenter =
    remember(activeCenterId, academyNameAr, academyNameTr, flavorEnabled) {
      YavuzSplashPolicy.isYavuz27Center(
        centerId = activeCenterId,
        academyNameAr = academyNameAr,
        academyNameTr = academyNameTr,
        flavorEnabled = flavorEnabled,
      )
    }

  val phase =
    resolveSplashPhase(
      SplashGateInput(
        isSessionInitialized = isSessionInitialized,
        isYavuz27Center = isYavuzCenter,
        videoCompleted = videoCompleted,
        videoError = videoError,
        safetyTimeoutReached = safetyTimeoutReached,
        alreadyDismissed = latchedDismissed,
      ),
    )

  LaunchedEffect(phase) {
    if (phase == SplashPhase.DISMISSED && !latchedDismissed) {
      latchedDismissed = true
      onSplashDismissed()
    }
  }

  // Hard global safety timeout to guarantee the app never stalls if init or playback hangs
  LaunchedEffect(latchedDismissed, safetyTimeoutMs) {
    if (!latchedDismissed) {
      delay(safetyTimeoutMs)
      safetyTimeoutReached = true
    }
  }

  // Playback safety timeout once initialization confirms YAVUZ27
  LaunchedEffect(phase, postInitVideoSafetyMs) {
    if (phase == SplashPhase.PLAYING_VIDEO) {
      delay(postInitVideoSafetyMs)
      safetyTimeoutReached = true
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    // Wait until session/language/centerId initialization resolves (or safety timeout fires)
    // before composing destination screens so RTL/LTR and center-specific state never flicker.
    if (isSessionInitialized || phase == SplashPhase.DISMISSED) {
      content(phase != SplashPhase.DISMISSED)
    }

    AnimatedVisibility(
      visible = phase != SplashPhase.DISMISSED,
      exit = fadeOut(animationSpec = tween(durationMillis = 220)),
    ) {
      YavuzSplashOverlay(
        phase = phase,
        strings = strings,
        onVideoFinished = { videoCompleted = true },
        onVideoError = { videoError = true },
        playerHandleFactory = playerHandleFactory,
      )
    }
  }
}

@Composable
private fun YavuzSplashOverlay(
  phase: SplashPhase,
  strings: AppStrings,
  onVideoFinished: () -> Unit,
  onVideoError: () -> Unit,
  playerHandleFactory: ((onFinished: () -> Unit, onError: () -> Unit) -> SplashVideoHandle)?,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val coroutineScope = rememberCoroutineScope()
  val backdropColor = Color(0xFF090E11)
  val goldAccent = Color(0xFFE0B44A)

  val useAnimatedWebp = playerHandleFactory == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

  val animatedWebpPlayer =
    remember(context, useAnimatedWebp) {
      if (useAnimatedWebp) {
        AnimatedWebpSplashPlayer(
          context = context.applicationContext,
          scope = coroutineScope,
          drawableResId = R.drawable.yavuz27_splash_anim,
          shouldAutoStart = {
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
          },
          onFinished = onVideoFinished,
          onError = onVideoError,
        )
      } else {
        null
      }
    }

  val legacyMediaPlayer =
    remember(context, playerHandleFactory, useAnimatedWebp) {
      if (playerHandleFactory == null && !useAnimatedWebp) {
        LegacyMediaSplashPlayer(
          context = context.applicationContext,
          rawResId = R.raw.yavuz27_splash,
          shouldAutoStart = {
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
          },
          onVideoFinished = onVideoFinished,
          onVideoError = onVideoError,
        )
      } else {
        null
      }
    }

  val activeHandle: SplashVideoHandle =
    remember(animatedWebpPlayer, legacyMediaPlayer, playerHandleFactory) {
      playerHandleFactory?.invoke(onVideoFinished, onVideoError)
        ?: animatedWebpPlayer
        ?: legacyMediaPlayer!!
    }

  val latestPhase by rememberUpdatedState(phase)

  DisposableEffect(lifecycleOwner, activeHandle) {
    val observer =
      LifecycleEventObserver { _, event ->
        when (event) {
          Lifecycle.Event.ON_PAUSE,
          Lifecycle.Event.ON_STOP -> activeHandle.pause()
          Lifecycle.Event.ON_RESUME -> {
            if (latestPhase == SplashPhase.PLAYING_VIDEO) {
              activeHandle.resume()
            }
          }
          Lifecycle.Event.ON_DESTROY -> activeHandle.release()
          else -> Unit
        }
      }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      activeHandle.release()
    }
  }

  LaunchedEffect(phase, activeHandle) {
    if (phase == SplashPhase.DISMISSED) {
      activeHandle.release()
    }
  }

  var showInitSpinner by remember { mutableStateOf(false) }
  LaunchedEffect(phase) {
    if (phase == SplashPhase.INITIALIZING) {
      delay(450L)
      showInitSpinner = true
    } else {
      showInitSpinner = false
    }
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(backdropColor)
        .testTag("yavuz_splash_overlay")
        .semantics { contentDescription = strings.splashVideoContentDescription },
  ) {
    if (phase == SplashPhase.INITIALIZING || phase == SplashPhase.PLAYING_VIDEO) {
      Image(
        painter = painterResource(id = R.drawable.yavuz27_splash_poster),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().testTag("yavuz_splash_poster_image"),
      )
    }

    when (phase) {
      SplashPhase.PLAYING_VIDEO -> {
        if (animatedWebpPlayer != null) {
          AndroidView(
            factory = { viewContext ->
              ImageView(viewContext).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                animatedWebpPlayer.attachImageView(this)
              }
            },
            modifier = Modifier.fillMaxSize().testTag("yavuz_splash_video_view"),
          )
        } else if (legacyMediaPlayer != null) {
          AndroidView(
            factory = { viewContext ->
              TextureView(viewContext).apply {
                isOpaque = true
                legacyMediaPlayer.attachTextureView(this)
              }
            },
            modifier = Modifier.fillMaxSize().testTag("yavuz_splash_video_view"),
          )
        } else {
          Box(modifier = Modifier.fillMaxSize().testTag("yavuz_splash_video_view"))
        }
      }
      SplashPhase.INITIALIZING -> {
        if (showInitSpinner) {
          Column(
            modifier =
              Modifier.align(Alignment.Center)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(32.dp).testTag("yavuz_splash_init_indicator"),
              color = goldAccent,
              strokeWidth = 3.dp,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
              text = strings.splashInitializingLabel,
              style = MaterialTheme.typography.bodyMedium,
              color = Color(0xFFE6E1D6),
            )
          }
        }
      }
      SplashPhase.DISMISSED -> Unit
    }
  }
}
