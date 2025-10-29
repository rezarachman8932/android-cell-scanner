package com.app.pillar.ui.view.scan

import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.app.pillar.R
import com.app.pillar.databinding.ActivityScannerBinding
import com.app.pillar.helper.PermissionHelper
import org.koin.androidx.viewmodel.ext.android.viewModel

class ScannerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScannerBinding
    private val viewModel: ScannerViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityScannerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        checkPermission()
    }

    override fun onResume() {
        super.onResume()

        // Check whether scanning service is running or not
        viewModel.checkCurrentStatus(this)

        // Observe LiveData of scanning status
        checkScanningStatus()

        // Handle button click
        setupListeners()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == 1001 && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
            Log.i(packageName, getString(R.string.warning_location_permission_granted))
        } else {
            Toast.makeText(
                this,
                getString(R.string.warning_location_permission_required),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun checkPermission() {
        if (!PermissionHelper.hasLocationPermissions(this)) {
            PermissionHelper.requestLocationPermissions(this, 1001)
            return
        }
    }

    private fun checkScanningStatus() {
        viewModel.isScanning.observe(this) { running ->
            if (running) {
                binding.btnToggle.text = getString(R.string.button_stop_scanning)
                binding.textStatus.text = getString(R.string.text_scanning_in_progress)
            } else {
                binding.btnToggle.text = getString(R.string.button_start_scanning)
                binding.textStatus.text = getString(R.string.text_scanning_idle)
            }
        }
    }

    private fun setupListeners() {
        binding.btnToggle.setOnClickListener {
            val isCurrentlyScanning = viewModel.isScanning.value ?: false
            if (isCurrentlyScanning) {
                viewModel.stopScanning(this)
            } else {
                viewModel.startScanning(this)
            }
        }
    }

}

