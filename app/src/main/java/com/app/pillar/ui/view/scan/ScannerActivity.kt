package com.app.pillar.ui.view.scan

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import androidx.lifecycle.lifecycleScope
import com.app.pillar.R
import com.app.pillar.broadcast.ScanResultBroadcaster
import com.app.pillar.data.confirmation.ConfirmationDialogParam
import com.app.pillar.data.scan_search.ScanGetTaskParam
import com.app.pillar.data.scan_search.ScanParam
import com.app.pillar.data.scan_search.StartStopScanningParam
import com.app.pillar.databinding.ActivityScannerBinding
import com.app.pillar.domain.model.scan.CellScanResult
import com.app.pillar.domain.model.task.StartStopRequest
import com.app.pillar.helper.PayloadHelper
import com.app.pillar.helper.PermissionHelper
import com.app.pillar.helper.SimInfoHelper
import com.app.pillar.ui.dialog.confirmation.ConfirmationDialog
import com.app.pillar.ui.dialog.error.ErrorDialog
import com.app.pillar.ui.dialog.scan.ScanDialog
import com.app.pillar.ui.dialog.scan.ScanNewTaskDialog
import com.app.pillar.ui.dialog.scan.ScanOptionDialog
import com.app.pillar.ui.dialog.scan.ScanSelectTaskDialog
import com.app.pillar.ui.view.base.BaseActivity
import com.app.pillar.ui.view.login.LoginViewModel
import com.app.pillar.ui.view.session.SessionActivity
import com.app.pillar.ui.view.setting.SettingViewModel
import com.app.pillar.util.DataMapper
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

class ScannerActivity : BaseActivity<ActivityScannerBinding>() {

    private val viewModel: ScannerViewModel by viewModel()
    private val settingViewModel: SettingViewModel by viewModel()
    private val loginViewModel: LoginViewModel by viewModel()
    private var dataMarkedCells = mutableListOf<ScanParam>()
    private var assignedTaskList = mutableListOf<ScanGetTaskParam>()
    private var scanTaskParam: StartStopScanningParam? = null

    override fun inflateBinding(): ActivityScannerBinding {
        return ActivityScannerBinding.inflate(layoutInflater)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        settingViewModel.setSimModel(true)

        checkPermission()

        swipeToRefreshHandler()
        setupHeaderListeners()

        // Observe API call
        observeSaveUpdatedScanTask()
        observeLogout()
        observeStartScanning()
        observeStopScanning()
        observeErrorStartStopScanning()
        observeErrorGetScanTask()
        observeGettingScanTaskList()
        observeScanTaskParam()

        // Get scan task
        loadScanTasks()
    }

    @SuppressLint("RepeatOnLifecycleWrongUsage")
    override fun onStart() {
        super.onStart()

//        lifecycleScope.launch {
//            ScanResultBroadcaster.scanFlow.collect { latest ->
//                bindCellScannedData(latest)
//                checkForNotification(latest)
//            }
//        }

        lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Real-time notifications
                launch {
                    ScanResultBroadcaster.scanFlow.collect { latest ->
                        checkForNotification(latest)
                    }
                }
                // Throttled UI updates
                launch {
                    ScanResultBroadcaster.scanFlow
                        .sample(100)
                        .collect { latest ->
                            bindCellScannedData(latest)
                        }
                }
            }
//        }
    }

    override fun onResume() {
        super.onResume()

        // Check whether scanning service is running or not
        viewModel.checkCurrentStatus(this)

        // Observe LiveData of scanning status
        checkScanningStatus()

        // Handle button click
        setupStartStopListeners()

        // Observe and resume scanning parameter
        observeScanDetailSearch()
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

    private fun swipeToRefreshHandler() {
        binding.layoutSwipeRefresh.setOnRefreshListener {
            binding.layoutSwipeRefresh.isRefreshing = false
            loadScanTasks()
        }
    }

    private fun loadScanTasks() {
        showLoading()
        viewModel.getAssignedTaskList()
    }

    private fun observeScanDetailSearch() {
        viewModel.getScanDetailParam.observe(this) { dataList ->
            dataMarkedCells = dataList
        }
    }

    private fun observeSaveUpdatedScanTask() {
        viewModel.succeedSaveScanTask.observe(this) { newData ->
            val dialog = ScanNewTaskDialog(this)
            dialog.showDialog(newData, object : ScanNewTaskDialog.OnNewTaskActionListener {
                override fun onAcknowledgeClicked() {}
            })
        }
    }

    private fun observeLogout() {
        loginViewModel.isLoading.observe(this) { isLoading ->
            if (isLoading) {
                showLoading()
            } else {
                hideLoading()
            }
        }

        loginViewModel.isSucceedLogout.observe(this) {
            if (it) {
                navigateToLoginPage()
            } else {
                showSnackBarError(findViewById(R.id.root_layout), getString(R.string.notification_logout_failed))
            }
        }
    }

    private fun observeScanTaskParam() {
        viewModel.storedStartStopScanningParam.observe(this) {
            if (it != null) {
                scanTaskParam = it
            }
        }
    }

    private fun observeStartScanning() {
        viewModel.succeedStart.observe(this) {
            hideLoading()

            if (scanTaskParam != null) {
                val targets = scanTaskParam?.targets
                if (targets != null) {
                    proceedScanning(targets)
                } else {
                    proceedScanning(mutableListOf())
                }
            } else {
                proceedScanning(mutableListOf())
            }
        }
    }

    private fun observeStopScanning() {
        viewModel.succeedStop.observe(this) {
            setButtonState(
                View.VISIBLE,
                View.GONE,
                getString(R.string.text_scanning_idle)
            )

            viewModel.stopScanning(this@ScannerActivity)
            viewModel.resetParameters()

            clearDisplayInformation()

            hideLoading()

            showNotification(NOTIFICATION_WITH_ACTION, null, null)
        }
    }

    private fun observeErrorStartStopScanning() {
        viewModel.errorStartStopScanning.observe(this) { errorCode ->
            hideLoading()
            showForbiddenOrOtherProblems(findViewById(R.id.root_layout), errorCode)
        }
    }

    private fun observeErrorGetScanTask() {
        viewModel.errorGetScanTask.observe(this) { errorCode ->
            hideLoading()
            showForbiddenOrOtherProblems(findViewById(R.id.root_layout), errorCode)
        }
    }

    private fun observeGettingScanTaskList() {
        viewModel.succeedGetTaskList.observe(this) {
            assignedTaskList = it ?: mutableListOf()
            hideLoading()
        }
    }

    private fun handleCellIdParam(givenParams: ScanParam, scannedCellId: String, data: CellScanResult) {
        if (givenParams.cellId == scannedCellId) {
            if (viewModel.currentCellId.value.isNullOrEmpty() || viewModel.currentCellId.value != scannedCellId) {
                viewModel.setCurrentState(scannedCellId, operatorName = data.network.operatorName)
                showNotification(
                    NOTIFICATION_ENTERING,
                    givenParams.cellId,
                    data.network.operatorName
                )
            }
        } else {
            if (!viewModel.currentCellId.value.isNullOrEmpty() && viewModel.currentCellId.value != scannedCellId) {
                showNotification(
                    NOTIFICATION_LEAVING,
                    viewModel.currentCellId.value,
                    viewModel.currentOperatorName.value
                )
                viewModel.setCurrentState(scannedCellId, operatorName = data.network.operatorName)
            }
        }
    }

    private fun handleSectorIdAndENodeBParams(
        isScannedDataMatched: Boolean,
        scannedSectorId: String,
        scannedENodeB: String,
        scannedCellId: String,
        data: CellScanResult
    ) {
        if (isScannedDataMatched) {
            if ((viewModel.currentSectorId.value.isNullOrEmpty() && viewModel.currentENodeB.value.isNullOrEmpty()) ||
                (viewModel.currentSectorId.value != scannedSectorId && viewModel.currentENodeB.value != scannedENodeB)) {
                viewModel.setCurrentState(scannedCellId, data.network.operatorName, scannedSectorId, scannedENodeB)
                showNotification(
                    NOTIFICATION_ENTERING,
                    scannedCellId,
                    data.network.operatorName
                )
            }
        } else {
            if ((!viewModel.currentSectorId.value.isNullOrEmpty() && !viewModel.currentENodeB.value.isNullOrEmpty()) &&
                (viewModel.currentSectorId.value != scannedSectorId && viewModel.currentENodeB.value != scannedENodeB)) {
                showNotification(
                    NOTIFICATION_LEAVING,
                    viewModel.currentCellId.value,
                    viewModel.currentOperatorName.value
                )
                viewModel.setCurrentState(scannedCellId, data.network.operatorName, scannedSectorId, scannedENodeB)
            }
        }
    }

    private fun checkForNotification(data: CellScanResult) {
        if (dataMarkedCells.isEmpty()) {
            return
        }

        for (givenParam in dataMarkedCells) {
            val givenCellId = givenParam.cellId
            val scannedCellId = DataMapper.generateCellId(data)

            val givenSectorId = givenParam.sectorId
            val scannedSectorId = DataMapper.generateSectorId(data)

            val givenENodeB = givenParam.eNodeB
            val scannedENodeB = DataMapper.generateENodeB(data)

            val isCellIdParamExists = !givenCellId.isNullOrEmpty()
            val areSectorIdAndeNodeBExist = !givenSectorId.isNullOrEmpty() && !givenENodeB.isNullOrEmpty()
            val isScannedDataMatched = givenSectorId == scannedSectorId && givenENodeB == scannedENodeB

            if (!SimInfoHelper.areNetworkTypeAndMncMatched(data, givenParam)) {
                return
            }

            if (isCellIdParamExists) {
                handleCellIdParam(givenParam, scannedCellId, data)
            } else if (areSectorIdAndeNodeBExist) {
                handleSectorIdAndENodeBParams(isScannedDataMatched, scannedSectorId, scannedENodeB, scannedCellId, data)
            }
        }
    }

    @RequiresPermission(Manifest.permission.READ_PHONE_STATE)
    @RequiresApi(Build.VERSION_CODES.O)
    private fun bindCellScannedData(data: CellScanResult) {
        data.network.mnc?.let {
            if (!SimInfoHelper.isSelectedOperatorMatched(this, it)) {
                return
            }
        }

        if (!SimInfoHelper.isDataExistsAtLeastOne(data)) {
            return
        }

        val operatorName = data.network.operatorName

        if (viewModel.getMNC1.value == null || data.network.mnc == viewModel.getMNC1.value) {
            binding.textOperatorName1.text = operatorName
            binding.textCellId1.text = DataMapper.generateCellId(data)
            binding.textSectorId1.text = DataMapper.generateSectorId(data)
            binding.textENodeB1.text = DataMapper.generateENodeB(data)
            binding.textLacTac1.text = DataMapper.generateTac(data)

            viewModel.setMNC1(data.network.mnc)
        } else {
            binding.textOperatorName2.text = operatorName
            binding.textCellId2.text = DataMapper.generateCellId(data)
            binding.textSectorId2.text = DataMapper.generateSectorId(data)
            binding.textENodeB2.text = DataMapper.generateENodeB(data)
            binding.textLacTac2.text = DataMapper.generateTac(data)
        }
    }

    private fun clearDisplayInformation() {
        binding.textOperatorName1.text = "-"
        binding.textCellId1.text = "-"
        binding.textSectorId1.text = "-"
        binding.textENodeB1.text = "-"
        binding.textLacTac1.text = "-"

        binding.textOperatorName2.text = "-"
        binding.textCellId2.text = "-"
        binding.textSectorId2.text = "-"
        binding.textENodeB2.text = "-"
        binding.textLacTac2.text = "-"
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
            showScanOption()
        }

        binding.iconStop.setOnClickListener {
            showStopScanningConfirmation()
        }
    }

    private fun showScanOption() {
        val scanOptionDialog = ScanOptionDialog(this)
        scanOptionDialog.showDialog(object : ScanOptionDialog.OnOptionActionListener {
            override fun onSelectTaskClicked() {
                showSelectTask()
            }

            override fun onMarkManuallyClicked() {
                showScanDetailConfirmation()
            }

            override fun onScanWithoutMarkingClicked() {
                showLoading()
                viewModel.startStop(StartStopRequest(
                    action = PayloadHelper.ACTION_START,
                    session_type = PayloadHelper.SESSION_TYPE_ADHOC_FREE
                ))
            }
        })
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
        val data = ConfirmationDialogParam(
            getString(R.string.notification_stop_scanning),
            getString(R.string.notification_confirm_to_stop),
            getString(R.string.text_confirm),
            R.drawable.ic_check
        )

        val dialog = ConfirmationDialog(this)
        dialog.showDialog(data, object : ConfirmationDialog.OnConfirmationActionListener {
            override fun onConfirmClicked() {
                showLoading()
                viewModel.startStop(StartStopRequest(action = PayloadHelper.ACTION_STOP))
            }

            override fun onCancelClicked() {}
        })
    }

    @SuppressLint("MissingPermission")
    @RequiresApi(Build.VERSION_CODES.O)
    private fun showSelectTask() {
        val dialog = ScanSelectTaskDialog(this)
        dialog.showDialog(assignedTaskList, object : ScanSelectTaskDialog.OnSelectTaskActionListener {
            override fun onConfirmClicked(data: ScanGetTaskParam) {
                val targets = PayloadHelper.generateScanParamFromAssignedTask(data)

                if (SimInfoHelper.isReadyToScan(this@ScannerActivity, targets)) {
                    val mappedStartStopScanningParam = StartStopScanningParam(
                        taskUid = data.uid,
                        targets = targets
                    )

                    val request = PayloadHelper.generateStartStopRequest(PayloadHelper.ACTION_START, mappedStartStopScanningParam)
                    request?.let { it ->
                        showLoading()
                        viewModel.setStartStopScanningParam(mappedStartStopScanningParam)
                        viewModel.startStop(it)
                    }
                } else {
                    showOperatorNotMatchedError()
                }
            }

            override fun onCloseClicked() {}
        })
    }

    @SuppressLint("MissingPermission")
    @RequiresApi(Build.VERSION_CODES.O)
    private fun showScanDetailConfirmation() {
        val dialog = ScanDialog(this)
        dialog.showDialog(object : ScanDialog.OnDialogActionListener {
            override fun onConfirmClicked(dataList: MutableList<ScanParam>) {
                if (SimInfoHelper.isReadyToScan(this@ScannerActivity, dataList)) {
                    val request = PayloadHelper.generateStartStopRequest(
                        PayloadHelper.ACTION_START,
                        StartStopScanningParam(targets = dataList)
                    )
                    request?.let {
                        showLoading()
                        viewModel.setStartStopScanningParam(StartStopScanningParam(targets = dataList))
                        viewModel.startStop(it)
                    }
                } else {
                    showOperatorNotMatchedError()
                }
            }

            override fun onCloseClicked() {}

            override fun onRequireParameterError(errorCode: Int) {
                when (errorCode) {
                    ScanDialog.ERROR_CELL_ID_REQUIRED -> {
                        showSnackBarError(findViewById(R.id.root_layout), getString(R.string.notification_require_cell_id))
                    }
                    ScanDialog.ERROR_SECTOR_ID_E_NODE_B_REQUIRED -> {
                        showSnackBarError(findViewById(R.id.root_layout), getString(R.string.notification_require_sector_id_e_node_b))
                    }
                    ScanDialog.ERROR_CELL_ID_ARE_SAME -> {
                        showSnackBarError(findViewById(R.id.root_layout), getString(R.string.notification_cell_id_should_not_be_the_same))
                    }
                    ScanDialog.ERROR_SECTOR_ID_E_NODE_B_ARE_SAME -> {
                        showSnackBarError(findViewById(R.id.root_layout), getString(R.string.notification_sector_id_e_node_b_should_not_be_the_same))
                    }
                }
            }
        })
    }

    private fun showOperatorNotMatchedError() {
        val errorDialog = ErrorDialog(this@ScannerActivity)
        errorDialog.showDialog(object : ErrorDialog.OnErrorActionListener {
            override fun onButtonClicked() {}
        })
    }

    private fun setupHeaderListeners() {
        binding.iconFile.setOnClickListener {
            val intent = Intent(this, SessionActivity::class.java)
            startActivity(intent)
        }

        binding.iconLogout.setOnClickListener {
            if (viewModel.isScanning(this)) {
                showSnackBarError(findViewById(R.id.root_layout), getString(R.string.notification_not_able_to_logout))
            } else {
                val data = ConfirmationDialogParam(
                    getString(R.string.text_logout),
                    getString(R.string.notification_logout),
                    getString(R.string.text_logout),
                    R.drawable.ic_logout_small
                )

                val dialog = ConfirmationDialog(this)
                dialog.showDialog(data, object : ConfirmationDialog.OnConfirmationActionListener {
                    override fun onConfirmClicked() {
                        loginViewModel.logout()
                    }

                    override fun onCancelClicked() {}
                })
            }
        }
    }

}