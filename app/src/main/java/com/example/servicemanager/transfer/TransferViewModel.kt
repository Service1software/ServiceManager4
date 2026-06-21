package com.example.servicemanager.transfer

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class TransferViewModel(application: Application) : AndroidViewModel(application) {

    private var transferService: TransferService? = null
    private val _isServiceBound = MutableStateFlow(false)
    val isServiceBound: StateFlow<Boolean> = _isServiceBound.asStateFlow()

    private val _transferState = MutableStateFlow<TransferState>(TransferState.Idle)
    val transferState: StateFlow<TransferState> = _transferState.asStateFlow()

    private val _receiveMetaDataJson = MutableStateFlow<String?>(null)
    val receiveMetaDataJson: StateFlow<String?> = _receiveMetaDataJson.asStateFlow()

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as TransferService.LocalBinder
            transferService = binder.getService()
            _isServiceBound.value = true
            
            viewModelScope.launch {
                transferService?.transferState?.collect {
                    _transferState.value = it
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            transferService = null
            _isServiceBound.value = false
        }
    }

    init {
        bindTransferService()
    }

    private fun bindTransferService() {
        val intent = Intent(getApplication(), TransferService::class.java)
        getApplication<Application>().bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    fun startReceiving() {
        viewModelScope.launch {
            // Ожидаем привязки сервиса
            var attempts = 0
            while (transferService == null && attempts < 15) {
                delay(200)
                attempts++
            }
            
            if (transferService == null) {
                _transferState.value = TransferState.Error("Сервис переноса недоступен")
                return@launch
            }

            val token = UUID.randomUUID().toString().take(8)
            val ip = TransferUtils.getLocalIpAddress() ?: "0.0.0.0"
            
            if (ip == "0.0.0.0") {
                _transferState.value = TransferState.Error("Wi-Fi не подключен или нет IP-адреса")
                return@launch
            }

            val metaData = TransferMetaData(
                ipAddress = ip,
                port = 8888, // Обновленный порт
                authByToken = token,
                appVersion = 1,
                dbVersion = 9,
                totalFilesSize = 0
            )
            
            _receiveMetaDataJson.value = Json.encodeToString(metaData)
            // Передаем и токен, и IP для привязки сервера
            transferService?.startAsReceiver(token, ip)
        }
    }

    fun startSending(scannedData: String) {
        viewModelScope.launch {
            if (transferService == null) {
                delay(500)
            }
            
            try {
                val metaData = Json.decodeFromString<TransferMetaData>(scannedData)
                transferService?.startAsSender(metaData)
            } catch (e: Exception) {
                _transferState.value = TransferState.Error("Ошибка QR-кода: ${e.message}")
            }
        }
    }

    fun resetState() {
        _transferState.value = TransferState.Idle
        _receiveMetaDataJson.value = null
        transferService?.stopServer()
    }

    override fun onCleared() {
        super.onCleared()
        transferService?.stopServer()
        if (_isServiceBound.value) {
            getApplication<Application>().unbindService(serviceConnection)
        }
    }
}
