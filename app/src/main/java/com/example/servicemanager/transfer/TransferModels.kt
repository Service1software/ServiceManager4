package com.example.servicemanager.transfer

import kotlinx.serialization.Serializable

@Serializable
data class TransferMetaData(
    val ipAddress: String,
    val port: Int,
    val authByToken: String,
    val appVersion: Int,
    val dbVersion: Int,
    val totalFilesSize: Long,
    val archiveSha256: String = ""
)

sealed class TransferState {
    object Idle : TransferState()
    object Preparing : TransferState()
    data class Connecting(val message: String) : TransferState()
    data class Transferring(
        val progress: Float,
        val speedMbps: Double,
        val remainingTimeSeconds: Long,
        val processedBytes: Long,
        val totalBytes: Long
    ) : TransferState()
    object Success : TransferState()
    data class Error(val message: String) : TransferState()
}
