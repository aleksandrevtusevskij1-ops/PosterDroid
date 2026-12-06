package com.posterdroid.hook.overlay

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.posterdroid.core.PosterConstants
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

/**
 * Inserts [ForegroundOverlayView] into the keyguard shade panel right below `keyguard_bottom_area`,
 * i.e. above the clock, the notifications and the status area, but below the bottom shortcuts and the header.
 *
 * View tree (from a real HiOS dump):
 *   notification_panel (FrameLayout)
 *     keyguard_long_press
 *     notification_container_parent   <- clock (keyguard_status_view) and notifications live here
 *     keyguard_bottom_area            <- anchor
 *     keyguard_header
 */
class ForegroundOverlayInstaller(private val onSurface: (android.view.Surface?) -> Unit) {

    private var idsResolved = false
    private var anchorId = 0
    private var panelId = 0

    fun install() {
        XposedHelpers.findAndHookMethod(
            View::class.java,
            "onAttachedToWindow",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    try {
                        onViewAttached(param.thisObject as View)
                    } catch (t: Throwable) {
                        XposedBridge.log("[PosterDroid] overlay attach error: ${t.message}")
                    }
                }
            }
        )
        XposedBridge.log("[PosterDroid] Foreground overlay hook installed")
    }

    private fun resolveIds(v: View) {
        idsResolved = true
        val res = v.resources
        val pkg = PosterConstants.SYSTEMUI_PACKAGE
        anchorId = res.getIdentifier("keyguard_bottom_area", "id", pkg)
        panelId = res.getIdentifier("notification_panel", "id", pkg)
        XposedBridge.log("[PosterDroid] overlay ids: anchor=$anchorId panel=$panelId")
    }

    private fun onViewAttached(v: View) {
        if (v.id == View.NO_ID) return
        if (!idsResolved) resolveIds(v)
        if (anchorId == 0 || panelId == 0 || v.id != anchorId) return
        val parent = v.parent as? FrameLayout ?: return
        if (parent.id != panelId) return

        // Post: do not change the child list while the parent is still dispatching onAttachedToWindow.
        v.post {
            try {
                for (i in 0 until parent.childCount) {
                    if (parent.getChildAt(i) is ForegroundOverlayView) return@post
                }
                val index = parent.indexOfChild(v)
                if (index < 0) return@post
                val overlay = ForegroundOverlayView(v.context, onSurface)
                parent.addView(
                    overlay,
                    index,
                    FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                )
                XposedBridge.log("[PosterDroid] Foreground overlay added at index $index")
            } catch (t: Throwable) {
                XposedBridge.log("[PosterDroid] overlay insert error: ${t.message}")
            }
        }
    }
}
