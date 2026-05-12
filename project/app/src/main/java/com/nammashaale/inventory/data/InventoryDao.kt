package com.nammashaale.inventory.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryDao {
    @Query("SELECT * FROM assets ORDER BY category, name")
    fun observeAssets(): Flow<List<Asset>>

    @Query("SELECT * FROM issue_logs ORDER BY date DESC")
    fun observeIssues(): Flow<List<IssueLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAsset(asset: Asset)

    @Insert
    suspend fun insertIssue(issueLog: IssueLog)

    @Insert
    suspend fun insertHealthCheck(healthCheck: HealthCheck)

    @Query("UPDATE assets SET currentStatus = :status WHERE id = :assetId")
    suspend fun updateAssetStatus(assetId: Int, status: AssetStatus)

    @Query("UPDATE issue_logs SET isResolved = :resolved WHERE id = :issueId")
    suspend fun setIssueResolved(issueId: Int, resolved: Boolean)

    @Transaction
    suspend fun saveAudit(checks: List<HealthCheck>) {
        checks.forEach { check ->
            insertHealthCheck(check)
            updateAssetStatus(check.assetId, check.status)
        }
    }
}
