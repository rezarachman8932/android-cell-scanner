package com.app.pillar.ui.view.scan

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.app.pillar.R
import com.app.pillar.broadcast.ScanResultBroadcaster
import com.app.pillar.data.scan_search.ScanParam
import com.app.pillar.databinding.ActivityScannerBinding
import com.app.pillar.domain.model.CellScanResult
import com.app.pillar.ext.slideDown
import com.app.pillar.ext.slideUp
import com.app.pillar.helper.PermissionHelper
import com.app.pillar.helper.SimInfoHelper
import com.app.pillar.ui.dialog.confirmation.ConfirmationDialog
import com.app.pillar.ui.dialog.error.ErrorDialog
import com.app.pillar.ui.dialog.scan.ScanDialog
import com.app.pillar.ui.view.session.SessionActivity
import com.app.pillar.ui.view.setting.SettingViewModel
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

class ScannerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScannerBinding
    private val viewModel: ScannerViewModel by viewModel()
    private val settingViewModel: SettingViewModel by viewModel()
    private var isOverlayShowing = false
    private var isConfirmationOverlayShowing = false
    private var isErrorOverlayShowing = false
    private var dataMarkedCells = mutableListOf<ScanParam>()

    companion object {
        const val REQUEST_CODE = 1001
        const val DELAY_NOTIFICATION: Long = 3000
        const val NOTIFICATION_NO_ACTION = 0
        const val NOTIFICATION_WITH_ACTION = 1
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityScannerBinding.inflate(layoutInflater)
        setContentView(binding.root)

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

    private fun showWarningNotification(notificationType: Int) {
        val placeholder = findViewById<FrameLayout>(R.id.view_warning_notification)

        if (notificationType == NOTIFICATION_NO_ACTION) {
            val inflatedViewNoButton = layoutInflater.inflate(
                R.layout.view_notification,
                placeholder,
                false
            )
            val title = inflatedViewNoButton.findViewById<TextView>(R.id.text_notification_title)
            val desc = inflatedViewNoButton.findViewById<TextView>(R.id.text_notification_desc)

            title.text = getString(R.string.notification_you_are_entering)
            desc.text = getString(R.string.notification_cell_info, "5345343", "Indosat")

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

        binding.viewWarningNotification.slideUp()

        // Auto hide after seconds
        Handler(Looper.getMainLooper()).postDelayed({
            binding.viewWarningNotification.removeAllViews()
            binding.viewWarningNotification.slideDown()
        }, DELAY_NOTIFICATION)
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
            showStopScanningConfirmation()
        }
    }

    private fun proceedScanning(dataList: MutableList<ScanParam>) {
        viewModel.setScanParam(dataList)

        setButtonState(
            View.GONE,
            View.VISIBLE,
            getString(R.string.text_scanning_in_progress)
        )

        viewModel.startScanning(this)
    }

    private fun showStopScanningConfirmation() {
        if (isConfirmationOverlayShowing) {
            return
        }

        isConfirmationOverlayShowing = true

        val dialog = ConfirmationDialog(this)
        dialog.showDialog(object : ConfirmationDialog.OnConfirmationActionListener {
            override fun onConfirmClicked() {
                isConfirmationOverlayShowing = false

                setButtonState(
                    View.VISIBLE,
                    View.GONE,
                    getString(R.string.text_scanning_idle)
                )

                viewModel.stopScanning(this@ScannerActivity)

                showWarningNotification(NOTIFICATION_WITH_ACTION)
            }

            override fun onCancelClicked() {
                isConfirmationOverlayShowing = false
            }
        })
    }

    @SuppressLint("MissingPermission")
    @RequiresApi(Build.VERSION_CODES.O)
    private fun showScanDetailConfirmation() {
        if (isOverlayShowing) {
            return
        }

        isOverlayShowing = true

        val dialog = ScanDialog(this)
        dialog.showDialog(object : ScanDialog.OnDialogActionListener {
            override fun onConfirmClicked(dataList: MutableList<ScanParam>) {
                if (isReadyToScan(dataList)) {
                    isOverlayShowing = false
                    proceedScanning(dataList)
                } else {
                    isOverlayShowing = false

                    if (isErrorOverlayShowing) {
                        return
                    }

                    isErrorOverlayShowing = true

                    val errorDialog = ErrorDialog(this@ScannerActivity)
                    errorDialog.showDialog(object : ErrorDialog.OnErrorActionListener {
                        override fun onButtonClicked() {
                            isErrorOverlayShowing = false
                        }
                    })
                }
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

    @SuppressLint("MissingPermission")
    @RequiresApi(Build.VERSION_CODES.O)
    private fun isReadyToScan(dataList: MutableList<ScanParam>): Boolean {
        if (dataList.isEmpty()) {
            return false
        }

        for (data in dataList) {
            val operatorMnc = data.operator?.let { SimInfoHelper.getMNCFromOperator(it) }
            val isOperatorMatched = operatorMnc?.let { SimInfoHelper.isSelectedOperatorMatched(this, it) }
            isOperatorMatched?.let { it -> return it }
        }

        return false
    }

    private fun setupHeaderListeners() {
        binding.iconFile.setOnClickListener {
            val intent = Intent(this, SessionActivity::class.java)
            startActivity(intent)
        }
    }

}

