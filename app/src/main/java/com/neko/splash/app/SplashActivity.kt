package com.neko.splash.app

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.lifecycle.lifecycleScope
import io.nekohasekai.sagernet.BuildConfig
import io.nekohasekai.sagernet.R
import io.nekohasekai.sagernet.database.DataStore
import io.nekohasekai.sagernet.ktx.KitaMotion
import io.nekohasekai.sagernet.ui.MainActivity
import io.nekohasekai.sagernet.ui.ThemedActivity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : ThemedActivity() {

    private var splashCenter: View? = null
    private var ownerText: TextView? = null
    private var versionText: TextView? = null

    private var splashJob: Job? = null
    private var splashStartElapsedMs: Long = 0L
    private var navigated: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Intentionally ignore back presses during splash screen
            }
        })

        if (!DataStore.showSplashScreen) {
            navigated = true
            startActivity(Intent(this, MainActivity::class.java))
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
            finish()
            return
        }

        setContentView(R.layout.uwu_activity_splash)

        splashCenter = findViewById(R.id.splash_center)
        ownerText = findViewById(R.id.splash_owner)
        versionText = findViewById(R.id.splash_version)

        val maintainer = getString(R.string.uwu_maintainer_summary)
        versionText?.text = "v${BuildConfig.VERSION_NAME} · $maintainer"

        splashStartElapsedMs = SystemClock.elapsedRealtime()
        runEntranceMotion()
    }

    override fun onStart() {
        super.onStart()
        if (!navigated) {
            scheduleNavigation()
        }
    }

    override fun onStop() {
        splashJob?.cancel()
        splashJob = null
        super.onStop()
    }

    private fun runEntranceMotion() {
        if (!KitaMotion.animationsEnabled(this)) return

        splashCenter?.apply {
            alpha = 0f
            scaleX = 0.96f
            scaleY = 0.96f
            animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(260L)
                .setInterpolator(KitaMotion.EMPHASIZED_INTERPOLATOR)
                .start()
        }

        ownerText?.apply {
            alpha = 0f
            animate()
                .alpha(0.82f)
                .setStartDelay(60L)
                .setDuration(240L)
                .setInterpolator(KitaMotion.EMPHASIZED_INTERPOLATOR)
                .start()
        }
        versionText?.apply {
            alpha = 0f
            animate()
                .alpha(0.58f)
                .setStartDelay(60L)
                .setDuration(240L)
                .setInterpolator(KitaMotion.EMPHASIZED_INTERPOLATOR)
                .start()
        }
    }

    private fun scheduleNavigation() {
        val holdMs = if (KitaMotion.animationsEnabled(this)) 750L else 250L
        val elapsed = SystemClock.elapsedRealtime() - splashStartElapsedMs
        val remainingMs = (holdMs - elapsed).coerceAtLeast(0L)

        splashJob?.cancel()
        splashJob = lifecycleScope.launch {
            if (remainingMs > 0L) {
                delay(remainingMs)
            }
            if (isFinishing || isDestroyed || navigated) return@launch
            navigated = true
            startActivity(Intent(this@SplashActivity, MainActivity::class.java))
            @Suppress("DEPRECATION")
            if (KitaMotion.animationsEnabled(this@SplashActivity)) {
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            } else {
                overridePendingTransition(0, 0)
            }
            finish()
        }
    }

    override fun onDestroy() {
        splashJob?.cancel()
        splashJob = null
        splashCenter?.animate()?.cancel()
        ownerText?.animate()?.cancel()
        versionText?.animate()?.cancel()
        super.onDestroy()
    }
}
