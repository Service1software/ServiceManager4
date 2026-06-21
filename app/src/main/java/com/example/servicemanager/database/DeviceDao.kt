package com.example.servicemanager.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceDao {
    // Devices
    @Query("SELECT * FROM devices ORDER BY id DESC")
    fun getAllDevices(): Flow<List<DeviceEntity>>

    @Query("SELECT * FROM devices ORDER BY id DESC LIMIT :limit OFFSET :offset")
    suspend fun getDevicesPaged(limit: Int, offset: Int): List<DeviceEntity>

    @Query("SELECT * FROM devices WHERE deviceName LIKE '%' || :query || '%' OR receiptNumber LIKE '%' || :query || '%' ORDER BY id DESC")
    fun searchDevices(query: String): Flow<List<DeviceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevice(device: DeviceEntity): Long

    @Update
    suspend fun updateDevice(device: DeviceEntity)

    @Delete
    suspend fun deleteDevice(device: DeviceEntity)

    // Consumables
    @Query("SELECT * FROM consumables ORDER BY id DESC")
    fun getAllConsumables(): Flow<List<ConsumableEntity>>

    @Query("SELECT * FROM consumables ORDER BY id DESC LIMIT :limit OFFSET :offset")
    suspend fun getConsumablesPaged(limit: Int, offset: Int): List<ConsumableEntity>

    @Query("SELECT * FROM consumables WHERE deviceName LIKE '%' || :query || '%' OR receiptNumber LIKE '%' || :query || '%' OR consumableName LIKE '%' || :query || '%' ORDER BY id DESC")
    fun searchConsumables(query: String): Flow<List<ConsumableEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConsumable(consumable: ConsumableEntity)

    @Update
    suspend fun updateConsumable(consumable: ConsumableEntity)

    @Delete
    suspend fun deleteConsumable(consumable: ConsumableEntity)
}
