package io.github.direraven1143.antigravityremote

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.webkit.WebView

/**
 * Custom WebView combining touch-scroll stability with anti-hidden-tab throttling
 * (adapted from MIT-licensed PersistentWebView) so switching apps or locking the
 * screen does not abruptly freeze active Antigravity SSE/WebSocket/WebRTC streams.
 */
class AntigravityWebView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.webViewStyle
) : WebView(context, attrs, defStyleAttr) {

    @Volatile
    var keepSessionAliveInBackground: Boolean = true

    init {
        isNestedScrollingEnabled = false
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        if (keepSessionAliveInBackground && visibility != View.VISIBLE) {
            super.onWindowVisibilityChanged(View.VISIBLE)
        } else {
            super.onWindowVisibilityChanged(visibility)
        }
    }

    override fun onTouchEvent(event: MotionEvent?): Boolean {
        if (event != null &&
            (event.actionMasked == MotionEvent.ACTION_DOWN || event.actionMasked == MotionEvent.ACTION_MOVE)
        ) {
            parent?.requestDisallowInterceptTouchEvent(true)
        }
        return super.onTouchEvent(event)
    }

    override fun destroy() {
        keepSessionAliveInBackground = false
        super.destroy()
    }
}
