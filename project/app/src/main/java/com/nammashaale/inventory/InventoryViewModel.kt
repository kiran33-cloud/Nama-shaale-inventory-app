package com.nammashaale.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nammashaale.inventory.data.Asset
import com.nammashaale.inventory.data.AssetStatus
import com.nammashaale.inventory.data.InventoryRepository
import com.nammashaale.inventory.data.IssueLog
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class InventoryUiState(
    val assets: List<Asset> = emptyList(),
    val issues: List<IssueLog> = emptyList(),
    val auditDraft: Map<Int, AssetStatus> = emptyMap(),
    val generatedReport: String = ""
) {
    val totalAssets: Int = assets.size
    val healthyAssets: Int = assets.count { it.currentStatus == AssetStatus.GREEN }
    val attentionAssets: Int = assets.count { it.currentStatus == AssetStatus.YELLOW || it.currentStatus == AssetStatus.RED }
    val unresolvedIssues: List<IssueLog> = issues.filterNot { it.isResolved }
}

class InventoryViewModel(private val repository: InventoryRepository) : ViewModel() {
    private val generatedReport = kotlinx.coroutines.flow.MutableStateFlow("")
    private val auditDraft = kotlinx.coroutines.flow.MutableStateFlow<Map<Int, AssetStatus>>(emptyMap())

    val uiState: StateFlow<InventoryUiState> = combine(
        repository.assets,
        repository.issues,
        auditDraft,
        generatedReport
    ) { assets, issues, draft, report ->
        InventoryUiState(
            assets = assets,
            issues = issues,
            auditDraft = draft,
            generatedReport = report
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InventoryUiState()
    )

    fun addAsset(name: String, serialNumber: String, category: String, photoUri: String?) {
        if (name.isBlank() || category.isBlank()) return
        viewModelScope.launch {
            repository.addAsset(name, serialNumber, category, photoUri)
        }
    }

    fun updateDraft(assetId: Int, status: AssetStatus) {
        auditDraft.value = auditDraft.value + (assetId to status)
    }

    fun saveAudit() {
        val draft = auditDraft.value
        if (draft.isEmpty()) return
        viewModelScope.launch {
            repository.saveAudit(draft)
            auditDraft.value = emptyMap()
            generatedReport.value = buildReport(uiState.value.assets, uiState.value.issues)
        }
    }

    fun logIssue(assetId: Int, issueType: String, reason: String) {
        if (assetId == 0 || issueType.isBlank() || reason.isBlank()) return
        viewModelScope.launch {
            repository.logIssue(assetId, issueType, reason)
        }
    }

    fun setIssueResolved(issueId: Int, resolved: Boolean) {
        viewModelScope.launch {
            repository.setIssueResolved(issueId, resolved)
        }
    }

    fun generateReport() {
        val state = uiState.value
        generatedReport.value = buildReport(state.assets, state.issues)
    }

    private fun buildReport(assets: List<Asset>, issues: List<IssueLog>): String {
        val date = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        val redAssets = assets.filter { it.currentStatus == AssetStatus.RED }
        val yellowAssets = assets.filter { it.currentStatus == AssetStatus.YELLOW }
        val openIssues = issues.filterNot { it.isResolved }
        val urgentItems = redAssets.joinToString { it.name }.ifBlank { "None" }
        val watchItems = yellowAssets.joinToString { it.name }.ifBlank { "None" }

        return """
            Namma-Shaale Inventory Report
            Date: $date

            Overall asset health is ${if (redAssets.isEmpty()) "stable" else "requiring attention"}. The school currently has ${assets.size} registered assets, with ${assets.count { it.currentStatus == AssetStatus.GREEN }} healthy items, ${yellowAssets.size} watch-list items, and ${redAssets.size} items needing repair.

            Urgent action: $urgentItems.
            Watch list: $watchItems.
            Open issue logs: ${openIssues.size}.

            SDMC request: Please review the urgent items, assign repair or replacement responsibility, and mark issues resolved after action is completed.
        """.trimIndent()
    }

    class Factory(private val repository: InventoryRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(InventoryViewModel::class.java)) {
                return InventoryViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
