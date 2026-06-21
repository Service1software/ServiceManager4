package com.example.servicemanager.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "devices",
    indices = [
        Index(value = ["deviceName"]),
        Index(value = ["receiptNumber"])
    ]
)
data class DeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceName: String,
    val receiptNumber: String,
    val problemDescription: String,
    val status: String,
    val imageUri: String, 
    val imageUris: String = "", 
    val createdDate: Long,
    val repairPrice: String = "",
    val deadlineDate: Long? = null, 
    val isDelivered: Boolean = false,
    val checkWifi: Boolean = false,
    val checkCamera: Boolean = false,
    val checkSound: Boolean = false,
    val checkMicrophone: Boolean = false,
    val checkFaceId: Boolean = false,
    val checkFlashlight: Boolean = false,
    val checkNetwork: Boolean = false,
    val checkVibration: Boolean = false,
    val checkSensors: Boolean = false,
    val checkButtons: Boolean = false,
    
    // Новые поля для меток (Pins)
    val isPinned: Boolean = false,
    val pinAction: Int = 0, // 0: Нет, 1: Не считать сумму, 2: Процент от суммы
    val pinValue: Double = 100.0 // Значение процента, если pinAction == 2
)
