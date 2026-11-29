package com.example.tvcleaner.feature.diagnostics

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvcleaner.core.adb.AdbSessionManager
import com.example.tvcleaner.core.model.ConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DiagnosticsViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = AdbSessionManager.getInstance(application)

    private val _privacyReport = MutableStateFlow<PrivacyAuditReport?>(null)
    val privacyReport: StateFlow<PrivacyAuditReport?> = _privacyReport.asStateFlow()

    private val _benchmarkReport = MutableStateFlow<BenchmarkReport?>(null)
    val benchmarkReport: StateFlow<BenchmarkReport?> = _benchmarkReport.asStateFlow()

    private val _firmwareProfile = MutableStateFlow<FirmwareProfile?>(null)
    val firmwareProfile: StateFlow<FirmwareProfile?> = _firmwareProfile.asStateFlow()

    private val _driftReport = MutableStateFlow<DriftReport?>(null)
    val driftReport: StateFlow<DriftReport?> = _driftReport.asStateFlow()

    private val _networkReport = MutableStateFlow<NetworkSecurityReport?>(null)
    val networkReport: StateFlow<NetworkSecurityReport?> = _networkReport.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun runPrivacyAudit(connectionState: ConnectionState) {
        val connected = connectionState as? ConnectionState.Connected ?: return
        viewModelScope.launch {
            _statusMessage.value = "Running privacy and telemetry audit..."
            val report = PrivacyAuditor.auditPrivacy(sessionManager.getTransport(), connected.packages)
            _privacyReport.value = report
            _statusMessage.value = "Privacy audit complete! Risk level: ${report.riskLevel}"
        }
    }

    fun runBenchmark() {
        viewModelScope.launch {
            _statusMessage.value = "Executing performance benchmark..."
            val report = PerformanceBenchmarker.runBenchmark(sessionManager.getTransport())
            _benchmarkReport.value = report
            _statusMessage.value = "Benchmark complete! Overall score: ${report.overallScore}/100"
        }
    }

    fun captureFirmwareProfile() {
        viewModelScope.launch {
            _statusMessage.value = "Capturing system build props..."
            val profile = FirmwareDriftDetector.captureProfile(sessionManager.getTransport())
            val previous = _firmwareProfile.value
            if (previous != null) {
                _driftReport.value = FirmwareDriftDetector.detectDrift(previous, profile)
            }
            _firmwareProfile.value = profile
            _statusMessage.value = "Firmware profile captured: ${profile.buildDisplayId}"
        }
    }

    fun inspectNetworkSecurity(tvHost: String) {
        viewModelScope.launch {
            _statusMessage.value = "Inspecting network security & open ports..."
            val report = NetworkSecurityInspector.inspectNetwork(tvHost, sessionManager.getTransport())
            _networkReport.value = report
            _statusMessage.value = "Network inspection complete!"
        }
    }
}
