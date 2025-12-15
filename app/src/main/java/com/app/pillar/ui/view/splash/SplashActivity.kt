package com.app.pillar.ui.view.splash

import android.os.Bundle
import android.view.animation.AnimationUtils
import androidx.lifecycle.lifecycleScope
import com.app.pillar.R
import com.app.pillar.databinding.ActivitySplashBinding
import com.app.pillar.ui.view.base.BaseActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

class SplashActivity : BaseActivity<ActivitySplashBinding>() {

    private val viewModel: SplashViewModel by viewModel()

    override fun inflateBinding(): ActivitySplashBinding {
        return ActivitySplashBinding.inflate(layoutInflater)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val animation = AnimationUtils.loadAnimation(this, R.anim.splash_alpha)
        binding.imageGeoScan.startAnimation(animation)

        viewModel.isLoggedIn.observe(this) { isLoggedIn -> checkNavigation(isLoggedIn) }
        viewModel.checkLoggedIn()
    }

    private fun checkNavigation(loggedIn: Boolean) {
        lifecycleScope.launch {
            delay(DELAY_SPLASH_SCREEN)

            if (loggedIn) {
                navigateToScanPage()
            } else {
                navigateToLoginPage()
            }
        }
    }

}