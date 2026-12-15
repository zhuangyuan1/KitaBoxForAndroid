package com.neko.splash.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import io.nekohasekai.sagernet.BuildConfig
import io.nekohasekai.sagernet.R
import io.nekohasekai.sagernet.database.DataStore
import io.nekohasekai.sagernet.ktx.KitaMotion
import io.nekohasekai.sagernet.ui.MainActivity
import io.nekohasekai.sagernet.ui.ThemedActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : ThemedActivity() {

    private var splashCenter: View? = null
    private var ownerText: TextView? = null
    private var versionText: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!DataStore.showSplashScreen) {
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

        runEntranceMotion()
        startSplash()
    }

    private fun runEntranceMotion() {
        if (!KitaMotion.animationsEnabled(this)) return

        val enterDuration = KitaMotion.scaledDuration(this, 260L)
        splashCenter?.apply {
            alpha = 0f
            scaleX = 0.96f
            scaleY = 0.96f
            animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(enterDuration)
                .setInterpolator(KitaMotion.EMPHASIZED_INTERPOLATOR)
                .start()
        }

        val footerDelay = KitaMotion.scaledDuration(this, 60L)
        val footerDuration = KitaMotion.scaledDuration(this, 240L)
        ownerText?.apply {
            alpha = 0f
            animate()
                .alpha(0.82f)
                .setStartDelay(footerDelay)
                .setDuration(footerDuration)
                .setInterpolator(KitaMotion.EMPHASIZED_INTERPOLATOR)
                .start()
        }
        versionText?.apply {
            alpha = 0f
            animate()
                .alpha(0.58f)
                .setStartDelay(footerDelay)
                .setDuration(footerDuration)
                .setInterpolator(KitaMotion.EMPHASIZED_INTERPOLATOR)
                .start()
        }
    }

    private fun startSplash() {
        val holdMs = if (KitaMotion.animationsEnabled(this)) 750L else 250L
        lifecycleScope.launch {
            delay(holdMs)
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
        splashCenter?.animate()?.cancel()
        ownerText?.animate()?.cancel()
        versionText?.animate()?.cancel()
        super.onDestroy()
    }

    override fun onBackPressed() {
    }
}
