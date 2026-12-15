package io.nekohasekai.sagernet.widget

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.text.format.Formatter
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.TextView
import androidx.appcompat.widget.TooltipCompat
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomappbar.BottomAppBar
import com.neko.marquee.text.AutoMarqueeTextView
import io.nekohasekai.sagernet.R
import io.nekohasekai.sagernet.bg.BaseService
import io.nekohasekai.sagernet.database.DataStore
import io.nekohasekai.sagernet.ktx.*
import io.nekohasekai.sagernet.ui.MainActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class StatsBar @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null,
    defStyleAttr: Int = R.attr.bottomAppBarStyle,
) : BottomAppBar(context, attrs, defStyleAttr) {
    private lateinit var statusText: AutoMarqueeTextView
    private lateinit var ipStatusText: AutoMarqueeTextView
    private lateinit var txText: TextView
    private lateinit var rxText: TextView
    private lateinit var behavior: YourBehavior

    private var stateJob: Job? = null
    private var testJob: Job? = null
    private var ipJob: Job? = null
    private var speedAnimator: ValueAnimator? = null
    private var displayedTxRate: Long = 0L
    private var displayedRxRate: Long = 0L

    var allowShow = true

    override fun getBehavior(): YourBehavior {
        if (!this::behavior.isInitialized) behavior = YourBehavior { allowShow }
        return behavior
    }

    class YourBehavior(val getAllowShow: () -> Boolean) : Behavior() {
        override fun onNestedScroll(
            coordinatorLayout: CoordinatorLayout, child: BottomAppBar, target: View,
            dxConsumed: Int, dyConsumed: Int, dxUnconsumed: Int, dyUnconsumed: Int,
            type: Int, consumed: IntArray,
        ) {
            super.onNestedScroll(
                coordinatorLayout,
                child,
                target,
                dxConsumed,
                dyConsumed + dyUnconsumed,
                dxUnconsumed,
                0,
                type,
                consumed
            )
        }

        override fun slideUp(child: BottomAppBar) {
            if (!getAllowShow()) return
            super.slideUp(child)
        }

        override fun slideDown(child: BottomAppBar) {
            if (!getAllowShow()) return
            super.slideDown(child)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun setOnClickListener(l: OnClickListener?) {
        statusText = findViewById(R.id.status)
        ipStatusText = findViewById(R.id.ip_status)
        txText = findViewById(R.id.tx)
        rxText = findViewById(R.id.rx)
        val content = getChildAt(0)
        setOnTouchListener { _, event ->
            val target = content ?: this
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    if (isEnabled && DataStore.serviceState.connected) {
                        if (KitaMotion.animationsEnabled(context)) {
                            target.animate().cancel()
                            target.animate()
                                .alpha(0.65f)
                                .setDuration(80L)
                                .setInterpolator(KitaMotion.EMPHASIZED_INTERPOLATOR)
                                .start()
                        } else {
                            target.alpha = 0.65f
                        }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (KitaMotion.animationsEnabled(context)) {
                        target.animate().cancel()
                        target.animate()
                            .alpha(1.0f)
                            .setDuration(KitaMotion.DURATION_FAST)
                            .setInterpolator(KitaMotion.EMPHASIZED_INTERPOLATOR)
                            .start()
                    } else {
                        target.alpha = 1.0f
                    }
                }
            }
            false
        }
        super.setOnClickListener { v ->
            if (DataStore.serviceState.connected) {
                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            l?.onClick(v)
        }
    }

    override fun onDetachedFromWindow() {
        stateJob?.cancel()
        stateJob = null
        testJob?.cancel()
        testJob = null
        ipJob?.cancel()
        ipJob = null
        speedAnimator?.cancel()
        speedAnimator = null
        if (this::statusText.isInitialized) {
            statusText.animate().cancel()
        }
        getChildAt(0)?.let {
            it.animate().cancel()
            it.alpha = 1.0f
        }
        super.onDetachedFromWindow()
    }

    private fun setStatus(text: CharSequence, animate: Boolean = true) {
        if (!this::statusText.isInitialized) return
        val changed = statusText.text?.toString() != text.toString()
        statusText.text = text
        TooltipCompat.setTooltipText(this, text)
        if (changed && animate && KitaMotion.animationsEnabled(context)) {
            statusText.animate().cancel()
            val offsetPx = 3f * resources.displayMetrics.density
            statusText.alpha = 0.35f
            statusText.translationY = offsetPx
            statusText.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(KitaMotion.DURATION_FAST)
                .setInterpolator(KitaMotion.EMPHASIZED_INTERPOLATOR)
                .start()
        } else {
            statusText.animate().cancel()
            statusText.alpha = 1f
            statusText.translationY = 0f
        }
    }

    fun changeState(state: BaseService.State) {
        val owner = findViewTreeLifecycleOwner() ?: (context as? LifecycleOwner) ?: return
        stateJob?.cancel()
        if (state != BaseService.State.Connected) {
            testJob?.cancel()
            testJob = null
            ipJob?.cancel()
            ipJob = null
            isEnabled = true
        }
        stateJob = owner.lifecycleScope.launch(Dispatchers.Main) {
            delay(100L)
            when (state) {
                BaseService.State.Connected -> {
                    hideOnScroll = true
                    allowShow = true
                    performShow()
                    setStatus(context.getText(R.string.vpn_connected))
                    if (this@StatsBar::ipStatusText.isInitialized) {
                        ipStatusText.visibility = View.GONE
                        ipStatusText.text = ""
                    }
                }

                else -> {
                    hideOnScroll = false
                    allowShow = false
                    performHide()
                    updateSpeed(0, 0)
                    if (this@StatsBar::ipStatusText.isInitialized) {
                        ipStatusText.visibility = View.GONE
                        ipStatusText.text = ""
                    }
                    setStatus(
                        context.getText(
                            when (state) {
                                BaseService.State.Connecting -> R.string.connecting
                                BaseService.State.Stopping -> R.string.stopping
                                else -> R.string.not_connected
                            }
                        )
                    )
                }
            }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun renderSpeed(txRate: Long, rxRate: Long) {
        if (!this::txText.isInitialized || !this::rxText.isInitialized) return
        txText.text = "▲  ${
            context.getString(
                R.string.speed, Formatter.formatFileSize(context, txRate)
            )
        }"
        rxText.text = "▼  ${
            context.getString(
                R.string.speed, Formatter.formatFileSize(context, rxRate)
            )
        }"
    }

    fun updateSpeed(txRate: Long, rxRate: Long) {
        if (!this::txText.isInitialized || !this::rxText.isInitialized) return
        speedAnimator?.cancel()
        speedAnimator = null

        val targetTx = txRate.coerceAtLeast(0L)
        val targetRx = rxRate.coerceAtLeast(0L)

        // Snap immediately when resetting to 0 or when animations are disabled / unchanged
        if ((targetTx == 0L && targetRx == 0L) ||
            !KitaMotion.animationsEnabled(context) ||
            (displayedTxRate == targetTx && displayedRxRate == targetRx)
        ) {
            displayedTxRate = targetTx
            displayedRxRate = targetRx
            renderSpeed(targetTx, targetRx)
            return
        }

        val startTx = displayedTxRate
        val startRx = displayedRxRate
        speedAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = KitaMotion.DURATION_SPEED_SMOOTH
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                displayedTxRate = startTx + ((targetTx - startTx) * f).toLong()
                displayedRxRate = startRx + ((targetRx - startRx) * f).toLong()
                renderSpeed(displayedTxRate, displayedRxRate)
            }
            start()
        }
    }

    private fun getFlagEmoji(countryCode: String): String {
        try {
            if (countryCode.length != 2) {
                return "❓"
            }
            val firstLetter = Character.codePointAt(countryCode.uppercase(), 0) - 0x41 + 0x1F1E6
            val secondLetter = Character.codePointAt(countryCode.uppercase(), 1) - 0x41 + 0x1F1E6
            return String(Character.toChars(firstLetter)) + String(Character.toChars(secondLetter))
        } catch (e: Exception) {
            return "❓"
        }
    }

    private suspend fun getPublicIpInfo(): String {
        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("https://speed.cloudflare.com/cdn-cgi/trace")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5000
                    readTimeout = 5000
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/114.0.0.0 Safari/537.36"
                    )
                }

                val response = connection.inputStream.bufferedReader().use { it.readText() }

                var ip = ""
                var countryCode = ""

                response.lines().forEach { line ->
                    if (line.startsWith("ip=")) {
                        ip = line.substringAfter("ip=")
                    } else if (line.startsWith("loc=")) {
                        countryCode = line.substringAfter("loc=")
                    }
                }

                if (ip.isNotEmpty()) {
                    val flag = getFlagEmoji(countryCode)
                    "IP: $ip ($flag $countryCode)"
                } else {
                    context.getString(R.string.ip_info_failed)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                context.getString(R.string.ip_info_failed)
            } finally {
                connection?.disconnect()
            }
        }
    }

    fun testConnection() {
        val activity = context as? MainActivity ?: return
        if (!DataStore.serviceState.connected) return

        testJob?.cancel()
        ipJob?.cancel()
        ipJob = null

        isEnabled = false
        setStatus(app.getText(R.string.connection_test_testing))

        if (this::ipStatusText.isInitialized) {
            ipStatusText.visibility = View.GONE
            ipStatusText.text = ""
        }

        testJob = activity.lifecycleScope.launch(Dispatchers.Default) {
            try {
                val elapsed = activity.urlTest()
                val latencyResult = app.getString(
                    if (DataStore.connectionTestURL.startsWith("https://")) {
                        R.string.connection_test_available
                    } else {
                        R.string.connection_test_available_http
                    }, elapsed
                )

                withContext(Dispatchers.Main) {
                    isEnabled = true
                    if (!DataStore.serviceState.connected) return@withContext
                    setStatus(latencyResult)

                    if (DataStore.connectionTestWithIp) {
                        ipJob?.cancel()
                        ipJob = activity.lifecycleScope.launch {
                            val ipInfo = getPublicIpInfo()
                            if (!DataStore.serviceState.connected) return@launch

                            if (DataStore.showIpInTwoLine && this@StatsBar::ipStatusText.isInitialized) {
                                ipStatusText.text = ipInfo
                                ipStatusText.visibility = View.VISIBLE
                            } else {
                                setStatus("$latencyResult • $ipInfo")
                                if (this@StatsBar::ipStatusText.isInitialized) {
                                    ipStatusText.visibility = View.GONE
                                }
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                withContext(NonCancellable + Dispatchers.Main) {
                    isEnabled = true
                }
                throw e
            } catch (e: Exception) {
                Logs.w(e.toString())
                withContext(Dispatchers.Main) {
                    isEnabled = true
                    if (!DataStore.serviceState.connected) return@withContext
                    setStatus(context.getText(R.string.vpn_connected))
                    if (this@StatsBar::ipStatusText.isInitialized) {
                        ipStatusText.visibility = View.GONE
                        ipStatusText.text = ""
                    }
                    activity.snackbar(
                        app.getString(
                            R.string.connection_test_error, e.readableMessage
                        )
                    ).show()
                }
            }
        }
    }
}
