package com.nammashaale.inventory.data

class InventoryRepository(private val dao: InventoryDao) {
    val assets = dao.observeAssets()
    val issues = dao.observeIssues()

    suspend fun addAsset(name: String, serialNumber: String, category: String, photoUri: String?) {
        dao.insertAsset(
            Asset(
                name = name.trim(),
                serialNumber = serialNumber.trim(),
                category = category.trim(),
                photoUri = photoUri,
                currentStatus = AssetStatus.GREEN
            )
        )
    }

    suspend fun logIssue(assetId: Int, issueType: String, reason: String) {
        dao.insertIssue(
            IssueLog(
                assetId = assetId,
                issueType = issueType.trim(),
                reason = reason.trim()
            )
        )
        dao.updateAssetStatus(assetId, AssetStatus.RED)
    }

    suspend fun saveAudit(draft: Map<Int, AssetStatus>) {
        val checks = draft.map { (assetId, status) ->
            HealthCheck(assetId = assetId, status = status, notes = "Monthly quick audit")
        }
        dao.saveAudit(checks)
    }

    suspend fun setIssueResolved(issueId: Int, resolved: Boolean) {
        dao.setIssueResolved(issueId, resolved)
    }
}
