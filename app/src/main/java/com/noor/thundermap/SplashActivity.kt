package com.noor.thundermap

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.animation.doOnEnd

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val logoContainer = findViewById<View>(R.id.logoContainer)
        val glowEffect = findViewById<View>(R.id.glowEffect)
        val progressFill = findViewById<View>(R.id.progressFill)
        val progressBackground = findViewById<View>(R.id.progressBackground)

        // Float animation for logo
        val floatAnimator = ObjectAnimator.ofFloat(logoContainer, "translationY", 0f, -20f, 0f).apply {
            duration = 3000
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
        }
        floatAnimator.start()

        // Pulse animation for glow
        val pulseAnimator = ObjectAnimator.ofFloat(glowEffect, "alpha", 0.3f, 0.6f, 0.3f).apply {
            duration = 2000
            repeatCount = ValueAnimator.INFINITE
        }
        pulseAnimator.start()

        // Progress bar animation
        progressBackground.post {
            val targetWidth = progressBackground.width
            val animator = ValueAnimator.ofInt(0, targetWidth).apply {
                duration = 2500
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener { animation ->
                    val params = progressFill.layoutParams as ConstraintLayout.LayoutParams
                    params.width = animation.animatedValue as Int
                    progressFill.layoutParams = params
                }
                doOnEnd {
                    floatAnimator.cancel()
                    pulseAnimator.cancel()
                    navigateToMain()
                }
            }
            animator.start()
        }
    }

    private fun navigateToMain() {
        startActivity(Intent(this, HomeActivity::class.java))
        finish()
    }
}
