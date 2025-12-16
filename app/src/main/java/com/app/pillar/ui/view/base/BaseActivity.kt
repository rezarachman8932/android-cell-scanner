package com.app.pillar.ui.view.base

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.viewbinding.ViewBinding
import com.app.pillar.R
import com.app.pillar.domain.model.scan.DeviceInfo
import com.app.pillar.ext.slideDown
import com.app.pillar.ext.slideUp
import com.app.pillar.helper.SoundHelper
import com.app.pillar.scanner.collector.DeviceInfoCollector
import com.app.pillar.ui.view.login.LoginActivity
import com.app.pillar.ui.view.scan.ScannerActivity
import com.google.android.material.snackbar.Snackbar
import androidx.core.view.isVisible

abstract class BaseActivity<VB : ViewBinding> : AppCompatActivity() {

    private var dialog: Dialog? = null
    private lateinit var placeholder: FrameLayout

    private var _binding: VB? = null
    protected val binding get() = _binding!!

    abstract fun inflateBinding(): VB

    companion object {
        const val REQUEST_CODE = 1001
        const val DELAY_NOTIFICATION: Long = 3000L
        const val DELAY_SPLASH_SCREEN: Long = 3000L
        const val NOTIFICATION_ENTERING = 0
        const val NOTIFICATION_LEAVING = 1
        const val NOTIFICATION_ENTERING_NEIGHBOUR = 2
        const val NOTIFICATION_WITH_ACTION = 3
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _binding = inflateBinding()
        setContentView(binding.root)
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }

    private fun playNotification() {
        SoundHelper.play(this)
    }

    protected fun showNotification(notificationType: Int, param1: String?, param2: String?) {
        placeholder = findViewById(R.id.view_warning_notification)

        if (placeholder.isVisible) {
            return
        }

        placeholder.removeAllViews()

        val inflatedViewNoButton = layoutInflater.inflate(
            R.layout.view_notification,
            placeholder,
            false
        )

        val title = inflatedViewNoButton.findViewById<TextView>(R.id.text_notification_title)
        val desc = inflatedViewNoButton.findViewById<TextView>(R.id.text_notification_desc)

        playNotification()

        if (param1 == null && param2 == null) {
            if (notificationType == NOTIFICATION_ENTERING_NEIGHBOUR) {
                title.text = getString(R.string.notification_you_are_entering)
                desc.text = getString(R.string.notification_you_are_entering_neighbouring_cell)

                placeholder.addView(inflatedViewNoButton)
            } else {
                val inflatedViewWithButton = layoutInflater.inflate(
                    R.layout.view_notification_action,
                    placeholder,
                    false
                )
                val title = inflatedViewWithButton.findViewById<TextView>(R.id.text_notification_title_with_action)
                val button = inflatedViewWithButton.findViewById<FrameLayout>(R.id.view_see_can_result)

                title.text = getString(R.string.notification_scanning_has_been_stopped)
                button.setOnClickListener { Toast.makeText(this, "TEST!", Toast.LENGTH_SHORT).show() }

                placeholder.addView(inflatedViewWithButton)
            }
        } else {
            desc.text = getString(R.string.notification_cell_info, param1, param2)

            if (notificationType == NOTIFICATION_ENTERING) {
                title.text = getString(R.string.notification_you_are_entering)

                placeholder.addView(inflatedViewNoButton)
            } else {
                title.text = getString(R.string.notification_you_are_leaving)

                placeholder.addView(inflatedViewNoButton)
            }
        }

        placeholder.slideUp()

        // Auto hide after seconds
        Handler(Looper.getMainLooper()).postDelayed({
            placeholder.removeAllViews()
            placeholder.slideDown()

            SoundHelper.stop()
        }, DELAY_NOTIFICATION)
    }

    protected fun showSnackBarError(view: View, text: CharSequence) {
        Snackbar.make(view, text, Snackbar.LENGTH_SHORT)
            .setBackgroundTint(Color.RED)
            .show()
    }

    protected fun showForbiddenOrOtherProblems(view: View, responseCode: Int) {
        when (responseCode) {
            403 -> {
                showSnackBarError(view, getString(R.string.notification_must_belong_to_the_same_organization))
            }
            401 -> {
                showSnackBarError(view, getString(R.string.notification_auth_error))
            }
            0 -> {
                showSnackBarError(view, getString(R.string.notification_start_stop_scan_failed))
            }
        }
    }

    protected fun showLoading() {
        hideLoading()

        dialog = Dialog(this)
        dialog?.setContentView(ProgressBar(this))
        dialog?.setCancelable(false)
        dialog?.show()
    }

    protected fun hideLoading() {
        dialog?.let {
            if (it.isShowing) {
                it.dismiss()
            }
        }
    }

    protected fun navigateToScanPage() {
        val intent = Intent(this, ScannerActivity::class.java)
        startActivity(intent)
        finish()
    }

    protected fun navigateToLoginPage() {
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
        finish()
    }

    @SuppressLint("NewApi")
    protected fun getDeviceInfo(): DeviceInfo {
        val deviceInfoCollector = DeviceInfoCollector(this)
        return deviceInfoCollector.collect()
    }

}