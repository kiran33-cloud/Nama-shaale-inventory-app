package com.nammashaale.inventory.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "assets")
data class Asset(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val serialNumber: String,
    val category: String,
    val photoUri: String?,
    val currentStatus: AssetStatus
)

@Entity(
    tableName = "health_checks",
    foreignKeys = [
        ForeignKey(
            entity = Asset::class,
            parentColumns = ["id"],
            childColumns = ["assetId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("assetId")]
)
data class HealthCheck(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val assetId: Int,
    val status: AssetStatus,
    val notes: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "issue_logs",
    foreignKeys = [
        ForeignKey(
            entity = Asset::class,
            parentColumns = ["id"],
            childColumns = ["assetId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("assetId")]
)
data class IssueLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val assetId: Int,
    val issueType: String,
    val reason: String,
    val date: Long = System.currentTimeMillis(),
    val isResolved: Boolean = false
)
