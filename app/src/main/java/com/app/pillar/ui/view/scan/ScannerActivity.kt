package com.app.pillar.ui.view.scan

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.app.pillar.databinding.ActivityScannerBinding
import org.koin.androidx.viewmodel.ext.android.viewModel
import com.app.pillar.R

class ScannerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScannerBinding
    private val viewModel: ScannerViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityScannerBinding.inflate(layoutInflater)
        setContentView(binding.root)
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

