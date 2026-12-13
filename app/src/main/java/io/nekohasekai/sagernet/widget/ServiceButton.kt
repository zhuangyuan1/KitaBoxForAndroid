package io.nekohasekai.sagernet.widget

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.PointerIcon
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import androidx.appcompat.widget.TooltipCompat
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.progressindicator.BaseProgressIndicator
import io.nekohasekai.sagernet.R
import io.nekohasekai.sagernet.bg.BaseService
import io.nekohasekai.sagernet.ktx.KitaMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ServiceButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) :
    FloatingActionButton(context, attrs, defStyleAttr), DynamicAnimation.OnAnimationEndListener {

    private var checked = false
    private var shouldSpin = false
    private var delayedAnimation: Job? = null
    private lateinit var progress: BaseProgressIndicator<*>

    private var spinAnimator: ObjectAnimator? = null
    private var stopCoastAnimator: ObjectAnimator? = null
    private var liftAnimator: ObjectAnimator? = null
    private var progressLiftAnimator: ObjectAnimator? = null

    private val liftOffsetPx: Float
        get() = -7f * resources.displayMetrics.density

    init {
        setMaxImageSize((34f * resources.displayMetrics.density).toInt())
        setImageResource(R.drawable.ic_service_volleyball)
        KitaMotion.attachPressScale(this, pressedScale = 0.92f)
    }

    override fun performClick(): Boolean {
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        return super.performClick()
    }

    fun initProgress(progress: BaseProgressIndicator<*>) {
        this.progress = progress
        progress.progressDrawable?.addSpringAnimationEndListener(this)
    }

    override fun onAnimationEnd(
        animation: DynamicAnimation<out DynamicAnimation<*>>?, canceled: Boolean, value: Float,
        velocity: Float
    ) {
        if (!canceled && ::progress.isInitialized) progress.hide()
    }

    private fun hideProgress() {
        delayedAnimation?.cancel()
        delayedAnimation = null
        if (::progress.isInitialized) progress.hide()
    }

    override fun onCreateDrawableState(extraSpace: Int): IntArray {
        val drawableState = super.onCreateDrawableState(extraSpace + 1)
        if (checked) View.mergeDrawableStates(
            drawableState,
            intArrayOf(android.R.attr.state_checked)
        )
        return drawableState
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (shouldSpin) {
            startSpinning()
        }
    }

    override fun onDetachedFromWindow() {
        delayedAnimation?.cancel()
        delayedAnimation = null
        spinAnimator?.cancel()
        spinAnimator = null
        stopCoastAnimator?.cancel()
        stopCoastAnimator = null
        liftAnimator?.cancel()
        liftAnimator = null
        progressLiftAnimator?.cancel()
        progressLiftAnimator = null
        animate().cancel()
        KitaMotion.resetPressScale(this)
        super.onDetachedFromWindow()
    }

    private fun animateLift(lifted: Boolean, animate: Boolean) {
        val targetY = if (lifted) liftOffsetPx else 0f
        liftAnimator?.cancel()
        progressLiftAnimator?.cancel()
        if (!animate || !KitaMotion.animationsEnabled(context)) {
            translationY = targetY
            if (::progress.isInitialized) progress.translationY = targetY
            return
        }
        val durationMs = KitaMotion.scaledDuration(context, KitaMotion.DURATION_EMPHASIZED)
        liftAnimator = ObjectAnimator.ofFloat(this, View.TRANSLATION_Y, translationY, targetY).apply {
            duration = durationMs
            interpolator = KitaMotion.EMPHASIZED_INTERPOLATOR
            start()
        }
        if (::progress.isInitialized) {
            progressLiftAnimator = ObjectAnimator.ofFloat(
                progress, View.TRANSLATION_Y, progress.translationY, targetY
            ).apply {
                duration = durationMs
                interpolator = KitaMotion.EMPHASIZED_INTERPOLATOR
                start()
            }
        }
    }

    private fun startSpinning() {
        stopCoastAnimator?.cancel()
        stopCoastAnimator = null
        if (!KitaMotion.animationsEnabled(context)) {
            spinAnimator?.cancel()
            spinAnimator = null
            return
        }
        if (spinAnimator?.isRunning == true) return
        val startAngle = ((rotation % 360f) + 360f) % 360f
        spinAnimator = ObjectAnimator.ofFloat(this, View.ROTATION, startAngle, startAngle + 360f).apply {
            duration = KitaMotion.scaledDuration(context, 4200L)
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            interpolator = LinearInterpolator()
            start()
        }
    }

    private fun stopSpinning(animate: Boolean) {
        val wasSpinning = spinAnimator?.isRunning == true
        spinAnimator?.cancel()
        spinAnimator = null
        stopCoastAnimator?.cancel()
        stopCoastAnimator = null
        if (animate && wasSpinning && KitaMotion.animationsEnabled(context)) {
            val current = rotation
            stopCoastAnimator = ObjectAnimator.ofFloat(this, View.ROTATION, current, current + 24f).apply {
                duration = KitaMotion.scaledDuration(context, 320L)
                interpolator = DecelerateInterpolator()
                start()
            }
        }
    }

    fun changeState(state: BaseService.State, previousState: BaseService.State, animate: Boolean) {
        when (state) {
            BaseService.State.Connecting -> {
                hideProgress()
                delayedAnimation = (context as? LifecycleOwner)?.lifecycleScope?.launch {
                    delay(context.resources.getInteger(android.R.integer.config_mediumAnimTime) + 1000L)
                    if (::progress.isInitialized) {
                        progress.isIndeterminate = true
                        progress.show()
                    }
                }
                shouldSpin = true
                animateLift(lifted = true, animate = animate)
                startSpinning()
            }
            BaseService.State.Connected -> {
                delayedAnimation?.cancel()
                delayedAnimation = null
                if (::progress.isInitialized) progress.setProgressCompat(1, true)
                shouldSpin = true
                animateLift(lifted = true, animate = animate)
                startSpinning()
                if (animate && previousState == BaseService.State.Connecting && KitaMotion.animationsEnabled(context)) {
                    KitaMotion.resetPressScale(this)
                    scaleX = 0.95f
                    scaleY = 0.95f
                    animate()
                        .scaleX(1.0f)
                        .scaleY(1.0f)
                        .setDuration(KitaMotion.scaledDuration(context, KitaMotion.DURATION_NORMAL))
                        .setInterpolator(KitaMotion.EMPHASIZED_INTERPOLATOR)
                        .start()
                }
            }
            BaseService.State.Stopping -> {
                hideProgress()
                shouldSpin = false
                animateLift(lifted = false, animate = animate && previousState == BaseService.State.Connected)
                stopSpinning(animate && previousState == BaseService.State.Connected)
            }
            else -> {
                hideProgress()
                shouldSpin = false
                animateLift(lifted = false, animate = animate)
                stopSpinning(animate)
            }
        }
        checked = state == BaseService.State.Connected
        refreshDrawableState()
        val description = context.getText(if (state.canStop) R.string.stop else R.string.connect)
        contentDescription = description
        TooltipCompat.setTooltipText(this, description)
        val enabled = state.canStop || state == BaseService.State.Stopped
        isEnabled = enabled
        if (Build.VERSION.SDK_INT >= 24) pointerIcon = PointerIcon.getSystemIcon(
            context,
            if (enabled) PointerIcon.TYPE_HAND else PointerIcon.TYPE_WAIT
        )
    }
}
