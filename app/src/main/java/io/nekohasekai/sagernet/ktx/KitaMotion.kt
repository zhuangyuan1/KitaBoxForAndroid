package io.nekohasekai.sagernet.ktx

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import android.view.animation.Interpolator
import android.view.animation.PathInterpolator
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import java.util.WeakHashMap

/**
 * Unified motion language for KitaBox micro-interactions.
 * Respects system ANIMATOR_DURATION_SCALE and avoids leaking animations on recycled views.
 */
object KitaMotion {

    const val DURATION_FAST = 140L
    const val DURATION_SELECTION = 180L
    const val DURATION_SPEED_SMOOTH = 180L
    const val DURATION_NORMAL = 220L
    const val DURATION_EMPHASIZED = 300L

    // Material 3 Emphasized-like smooth deceleration curve
    val EMPHASIZED_INTERPOLATOR: Interpolator = PathInterpolator(0.2f, 0f, 0f, 1f)

    private const val PRESS_SPRING_STIFFNESS = 650f
    private const val PRESS_SPRING_DAMPING = 0.85f

    private class PressSprings(
        val scaleX: SpringAnimation,
        val scaleY: SpringAnimation
    )

    private val pressSpringMap = WeakHashMap<View, PressSprings>()

    fun durationScale(context: Context): Float {
        return try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f
            ).coerceAtLeast(0f)
        } catch (_: Throwable) {
            1.0f
        }
    }

    fun animationsEnabled(context: Context): Boolean = durationScale(context) > 0f

    fun scaledDuration(context: Context, baseDurationMs: Long): Long {
        val scale = durationScale(context)
        if (scale <= 0f) return 0L
        return (baseDurationMs * scale).toLong().coerceAtLeast(1L)
    }

    private fun getOrCreateSprings(view: View): PressSprings {
        return pressSpringMap[view] ?: PressSprings(
            scaleX = SpringAnimation(view, DynamicAnimation.SCALE_X, 1.0f).apply {
                spring = SpringForce(1.0f).apply {
                    stiffness = PRESS_SPRING_STIFFNESS
                    dampingRatio = PRESS_SPRING_DAMPING
                }
            },
            scaleY = SpringAnimation(view, DynamicAnimation.SCALE_Y, 1.0f).apply {
                spring = SpringForce(1.0f).apply {
                    stiffness = PRESS_SPRING_STIFFNESS
                    dampingRatio = PRESS_SPRING_DAMPING
                }
            }
        ).also { pressSpringMap[view] = it }
    }

    /**
     * Attaches a non-consuming tactile press scale spring to a View.
     * Returns false from OnTouchListener so click, scroll, and drag behaviors remain untouched.
     */
    @SuppressLint("ClickableViewAccessibility")
    fun attachPressScale(view: View, pressedScale: Float = 0.985f) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    if (animationsEnabled(v.context)) {
                        animateScale(v, pressedScale)
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (animationsEnabled(v.context)) {
                        animateScale(v, 1.0f)
                    } else {
                        resetPressScale(v)
                    }
                }
            }
            false
        }
    }

    private fun animateScale(view: View, targetScale: Float) {
        val springs = getOrCreateSprings(view)
        springs.scaleX.animateToFinalPosition(targetScale)
        springs.scaleY.animateToFinalPosition(targetScale)
    }

    /**
     * Immediately cancels press springs and resets scale (required in RecyclerView.onViewRecycled).
     */
    fun resetPressScale(view: View) {
        pressSpringMap[view]?.let { springs ->
            springs.scaleX.cancel()
            springs.scaleY.cancel()
        }
        view.scaleX = 1.0f
        view.scaleY = 1.0f
    }

    /**
     * Smoothly fades a selection overlay in/out, or snaps immediately when not animating.
     */
    fun setSelectedFade(view: View, selected: Boolean, animate: Boolean) {
        view.animate().cancel()
        val shouldAnimate = animate && animationsEnabled(view.context)
        if (!shouldAnimate) {
            view.alpha = if (selected) 1.0f else 0.0f
            view.visibility = if (selected) View.VISIBLE else View.INVISIBLE
            return
        }
        val duration = scaledDuration(view.context, DURATION_SELECTION)
        if (selected) {
            if (view.visibility != View.VISIBLE) {
                view.alpha = 0.0f
                view.visibility = View.VISIBLE
            }
            view.animate()
                .alpha(1.0f)
                .setDuration(duration)
                .setInterpolator(EMPHASIZED_INTERPOLATOR)
                .withEndAction(null)
                .start()
        } else {
            if (view.visibility != View.VISIBLE) {
                view.alpha = 0.0f
                view.visibility = View.INVISIBLE
                return
            }
            view.animate()
                .alpha(0.0f)
                .setDuration(duration)
                .setInterpolator(EMPHASIZED_INTERPOLATOR)
                .withEndAction {
                    view.visibility = View.INVISIBLE
                    view.alpha = 1.0f
                }
                .start()
        }
    }

    fun resetSelectedFade(view: View) {
        view.animate().cancel()
        view.alpha = 1.0f
        view.visibility = View.INVISIBLE
    }
}
