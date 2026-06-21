package com.example.servicemanager.repository

import com.example.servicemanager.database.ConsumableEntity
import com.example.servicemanager.database.DeviceDao
import com.example.servicemanager.database.DeviceEntity
import kotlinx.coroutines.flow.Flow

class DeviceRepository(private val deviceDao: DeviceDao) {
    // Devices
    val allDevices: Flow<List<DeviceEntity>> = deviceDao.getAllDevices()

    // Оптимизация списков: Загрузка данных частями (требование 2)
    suspend fun getDevicesPaged(limit: Int, offset: Int): List<DeviceEntity> {
        return deviceDao.getDevicesPaged(limit, offset)
    }

    fun searchDevices(query: String): Flow<List<DeviceEntity>> {
        return deviceDao.searchDevices(query)
    }

    suspend fun insert(device: DeviceEntity): Long {
        return deviceDao.insertDevice(device)
    }

    suspend fun update(device: DeviceEntity) {
        deviceDao.updateDevice(device)
    }

    suspend fun delete(device: DeviceEntity) {
        deviceDao.deleteDevice(device)
    }

    // Consumables
    val allConsumables: Flow<List<ConsumableEntity>> = deviceDao.getAllConsumables()

    suspend fun getConsumablesPaged(limit: Int, offset: Int): List<ConsumableEntity> {
        return deviceDao.getConsumablesPaged(limit, offset)
    }

    fun searchConsumables(query: String): Flow<List<ConsumableEntity>> {
        return deviceDao.searchConsumables(query)
    }

    suspend fun insertConsumable(consumable: ConsumableEntity) {
        deviceDao.insertConsumable(consumable)
    }

    suspend fun updateConsumable(consumable: ConsumableEntity) {
        deviceDao.updateConsumable(consumable)
    }

    suspend fun deleteConsumable(consumable: ConsumableEntity) {
        deviceDao.deleteConsumable(consumable)
    }
}
