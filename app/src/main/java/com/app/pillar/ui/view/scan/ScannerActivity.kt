package com.app.pillar.ui.view.scan

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.app.pillar.R
import com.app.pillar.broadcast.ScanResultBroadcaster
import com.app.pillar.data.scan_search.ScanParam
import com.app.pillar.databinding.ActivityScannerBinding
import com.app.pillar.domain.model.CellScanResult
import com.app.pillar.helper.PermissionHelper
import com.app.pillar.ui.dialog.scan.ScanDialog
import com.app.pillar.ui.view.session.SessionActivity
import com.app.pillar.ui.view.setting.SettingViewModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

class ScannerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScannerBinding
    private val viewModel: ScannerViewModel by viewModel()
    private val settingViewModel: SettingViewModel by viewModel()
    private var isOverlayShowing = false
    private var dataMarkedCells = mutableListOf<ScanParam>()

    companion object {
        const val REQUEST_CODE = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityScannerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // todo need to decide whether will be setting it manually or not
        settingViewModel.setSimModel(true)

        checkPermission()

        setupHeaderListeners()
    }

    override fun onStart() {
        super.onStart()

        lifecycleScope.launch {
            ScanResultBroadcaster.scanFlow.collect { latest ->
                bindCellScannedData(latest)
            }
        }
    }

    override fun onResume() {
        super.onResume()

        // Check whether scanning service is running or not
        viewModel.checkCurrentStatus(this)

        // Observe LiveData of scanning status
        checkScanningStatus()

        // Handle button click
        setupStartStopListeners()

        // Observe scan detail from overlay
        observeScanDetailSearch()
    }

    override fun onStop() {
        super.onStop()

        viewModel.setMNC1(null)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        val granted = requestCode == REQUEST_CODE && PermissionHelper.readyToScan(grantResults)
        if (!granted) {
            Toast.makeText(
                this,
                getString(R.string.warning_some_permissions_required),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun observeScanDetailSearch() {
        viewModel.getScanDetailParam.observe(this) { dataList ->
            dataMarkedCells = dataList
        }
    }

    private fun bindCellScannedData(data: CellScanResult) {
        val cellId = if (data.lte.eci != null) {
            data.lte.eci.toString()
        } else {
            data.nr.nci.toString()
        }

        val operatorName = data.network.operatorName

        val sectorId = if (data.lte.ecellid != null) {
            data.lte.ecellid.toString()
        } else {
            data.nr.gcellid.toString()
        }

        val eNodeB = if (data.lte.enodeb != null) {
            data.lte.enodeb.toString()
        } else {
            data.nr.gnodeb.toString()
        }

        val tac = if (data.lte.tac != null) {
            data.lte.tac.toString()
        } else {
            data.nr.nrTac.toString()
        }

        if (viewModel.getMNC1.value == null || data.network.mnc == viewModel.getMNC1.value) {
            binding.textOperatorName1.text = operatorName
            binding.textCellId1.text = cellId
            binding.textSectorId1.text = sectorId
            binding.textENodeB1.text = eNodeB
            binding.textLacTac1.text = tac

            data.network.mnc?.let { viewModel.setMNC1(it) }
        } else {
            binding.textOperatorName2.text = operatorName
            binding.textCellId2.text = cellId
            binding.textSectorId2.text = sectorId
            binding.textENodeB2.text = eNodeB
            binding.textLacTac2.text = tac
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
                binding.iconPlay.visibility = View.GONE
                binding.iconStop.visibility = View.VISIBLE
                binding.textStatus.text = getString(R.string.text_scanning_in_progress)
            } else {
                binding.iconPlay.visibility = View.VISIBLE
                binding.iconStop.visibility = View.GONE
                binding.textStatus.text = getString(R.string.text_scanning_idle)
            }
        }
    }

    private fun setButtonState(iconPlayVisibility: Int, iconStopVisibility: Int, textStatus: CharSequence) {
        binding.iconPlay.visibility = iconPlayVisibility
        binding.iconStop.visibility = iconStopVisibility
        binding.textStatus.text = textStatus
    }

    private fun setupStartStopListeners() {
        binding.iconPlay.setOnClickListener {
            showScanDetailConfirmation()
        }

        binding.iconStop.setOnClickListener {
            setButtonState(
                View.VISIBLE,
                View.GONE,
                getString(R.string.text_scanning_idle)
            )

            Snackbar.make(findViewById(
                R.id.root_layout),
                getString(R.string.text_scanning_stopped),
                Snackbar.LENGTH_SHORT
            )
                .setBackgroundTint(Color.RED)
                .setTextColor(Color.WHITE)
                .setAction(getString(R.string.text_scanning_view_result)) {

                }.show()

            viewModel.stopScanning(this)
        }
    }

    private fun proceedScanning(dataList: MutableList<ScanParam>) {
        viewModel.setScanParam(dataList)

        setButtonState(
            View.GONE,
            View.VISIBLE,
            getString(R.string.text_scanning_in_progress)
        )

        Snackbar.make(findViewById(
            R.id.root_layout),
            getString(R.string.text_scanning_already_started),
            Snackbar.LENGTH_SHORT
        )
            .setBackgroundTint(Color.GREEN)
            .setTextColor(Color.WHITE)
            .show()

        viewModel.startScanning(this)
    }

    private fun showScanDetailConfirmation() {
        if (isOverlayShowing) {
            return
        }

        isOverlayShowing = true

        val dialog = ScanDialog(this)
        dialog.showDialog(object : ScanDialog.OnDialogActionListener {
            override fun onConfirmClicked(dataList: MutableList<ScanParam>) {
                isOverlayShowing = false
                proceedScanning(dataList)
            }

            override fun onCloseClicked() {
                isOverlayShowing = false
            }

            override fun onSkipClicked() {
                isOverlayShowing = false
                proceedScanning(mutableListOf())
            }
        })
    }

    private fun setupHeaderListeners() {
        binding.iconFile.setOnClickListener {
            val intent = Intent(this, SessionActivity::class.java)
            startActivity(intent)
        }
    }

}

