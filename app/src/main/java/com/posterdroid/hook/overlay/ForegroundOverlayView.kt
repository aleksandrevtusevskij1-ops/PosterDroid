package com.posterdroid.hook.overlay

import android.content.Context
import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.TextureView
import android.view.View

/**
 * Transparent full-screen layer living inside SystemUI, right above the lock screen clock.
 * It owns no content: the wallpaper engine draws the Foreground layer into [Surface] from another process.
 */
class ForegroundOverlayView(
    context: Context,
    private val onSurface: (Surface?) -> Unit
) : TextureView(context), TextureView.SurfaceTextureListener {

    private var surface: Surface? = null

    init {
        isOpaque = false
        isClickable = false
        isFocusable = false
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        surfaceTextureListener = this
    }

    override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
        st.setDefaultBufferSize(width, height)
        val s = Surface(st)
        surface = s
        onSurface(s)
    }

    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
        st.setDefaultBufferSize(width, height)
    }

    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
        onSurface(null)
        surface?.release()
        surface = null
        return true
    }

    override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
}
