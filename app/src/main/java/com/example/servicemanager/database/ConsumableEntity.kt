package com.example.servicemanager.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "consumables")
data class ConsumableEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceName: String,
    val receiptNumber: String,
    val consumablePrice: String,
    val dateAccepted: String,
    val consumableName: String,
    val imageUri: String = "", // Keep for compatibility
    val imageUris: String = "", // Pipe-separated list of up to 5 URIs
    val createdDate: Long = System.currentTimeMillis()
)
