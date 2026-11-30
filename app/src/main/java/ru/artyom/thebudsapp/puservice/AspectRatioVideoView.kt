package ru.artyom.thebudsapp.puservice

import android.content.Context
import android.graphics.SurfaceTexture
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.util.AttributeSet
import android.util.Log
import android.view.Surface
import android.view.TextureView

class AspectRatioVideoView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : TextureView(context, attrs, defStyleAttr), TextureView.SurfaceTextureListener {

    private var mediaPlayer: MediaPlayer? = null
    private var videoUri: Uri? = null
    private var videoWidthPx = 0
    private var videoHeightPx = 0

    init {
        surfaceTextureListener = this
        isOpaque = false
    }

    fun setVideoUri(uri: Uri) {
        videoUri = uri
        preloadVideoSize(uri)
        preparePlayerIfPossible()
    }

    fun releasePlayer() {
        mediaPlayer?.let { player ->
            player.setOnPreparedListener(null)
            player.setOnVideoSizeChangedListener(null)
            player.setOnErrorListener(null)
            runCatching {
                if (player.isPlaying) {
                    player.stop()
                }
            }
            player.release()
        }
        mediaPlayer = null
    }

    override fun onDetachedFromWindow() {
        releasePlayer()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxWidth = MeasureSpec.getSize(widthMeasureSpec)
        val maxHeight = MeasureSpec.getSize(heightMeasureSpec)

        if (videoWidthPx <= 0 || videoHeightPx <= 0 || maxWidth <= 0 || maxHeight <= 0) {
            setMeasuredDimension(maxWidth, maxHeight)
            return
        }

        val aspectRatio = videoWidthPx.toFloat() / videoHeightPx.toFloat()
        var measuredWidth = maxWidth
        var measuredHeight = (measuredWidth / aspectRatio).toInt()

        if (measuredHeight > maxHeight) {
            measuredHeight = maxHeight
            measuredWidth = (measuredHeight * aspectRatio).toInt()
        }

        setMeasuredDimension(measuredWidth, measuredHeight)
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        preparePlayerIfPossible()
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        releasePlayer()
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    private fun preparePlayerIfPossible() {
        val surfaceTexture = surfaceTexture ?: return
        val targetUri = videoUri ?: return
        if (mediaPlayer != null) {
            return
        }

        val player = MediaPlayer()
        mediaPlayer = player
        try {
            val surface = Surface(surfaceTexture)
            try {
                player.setSurface(surface)
            } finally {
                surface.release()
            }
            player.isLooping = true
            player.setVolume(0f, 0f)
            player.setOnErrorListener { _, what, extra ->
                Log.w("AspectRatioVideoView", "Video playback failed: $what, $extra")
                releasePlayer()
                true
            }
            player.setDataSource(context, targetUri)
            player.setOnPreparedListener {
                updateVideoSize(it.videoWidth, it.videoHeight)
                it.start()
            }
            player.prepareAsync()
        } catch (error: Exception) {
            // Imported files can be missing or unsupported by this device's decoder.
            Log.w("AspectRatioVideoView", "Unable to open video", error)
            releasePlayer()
        }
    }

    private fun preloadVideoSize(uri: Uri) {
        runCatching {
            MediaMetadataRetriever().use { retriever ->
                retriever.setDataSource(context, uri)
                val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull()
                val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull()
                if (width != null && height != null) {
                    updateVideoSize(width, height)
                }
            }
        }
    }

    private fun updateVideoSize(width: Int, height: Int) {
        if (width <= 0 || height <= 0) {
            return
        }

        videoWidthPx = width
        videoHeightPx = height
        requestLayout()
    }
}
