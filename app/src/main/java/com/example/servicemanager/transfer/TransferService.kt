package com.example.servicemanager.transfer

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.servicemanager.MainActivity
import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.util.cio.*
import io.ktor.utils.io.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

class TransferService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var transferJob: Job? = null

    private val _transferState = MutableStateFlow<TransferState>(TransferState.Idle)
    val transferState: StateFlow<TransferState> = _transferState

    private var server: NettyApplicationEngine? = null
    private val binder = LocalBinder()

    inner class LocalBinder : Binder() {
        fun getService(): TransferService = this@TransferService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private suspend fun stopCurrentJobAndServer() {
        val oldJob = transferJob
        transferJob = null
        oldJob?.cancelAndJoin()

        withContext(Dispatchers.IO) {
            try {
                server?.stop(100, 200)
                server = null
            } catch (e: Exception) {
                Log.e("TransferService", "Error stopping server", e)
            }
        }
    }

    // ИСПРАВЛЕНО: Теперь метод корректно завершает работу сервиса и убирает уведомление
    fun stopServer() {
        serviceScope.launch {
            stopCurrentJobAndServer()
            _transferState.value = TransferState.Idle

            // Убираем сервис из режима Foreground
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
            // Полностью останавливаем сервис
            stopSelf()
        }
    }

    fun startAsReceiver(token: String, hostIp: String) {
        serviceScope.launch {
            stopCurrentJobAndServer()
            transferJob = coroutineContext[Job]

            _transferState.value = TransferState.Preparing
            val notification = createNotification("Ожидание подключения...")
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                } else {
                    @Suppress("DEPRECATION")
                    startForeground(NOTIFICATION_ID, notification)
                }
            } catch (e: Exception) { }

            try {
                server = embeddedServer(Netty, port = 8888, host = "0.0.0.0") {
                    routing {
                        post("/transfer") {
                            withContext(Dispatchers.IO) {
                                val authHeader = call.request.headers["Authorization"]
                                if (authHeader != "Bearer $token") {
                                    call.respond(HttpStatusCode.Unauthorized, "Неверный токен")
                                    return@withContext
                                }

                                val totalSize = call.request.headers["X-File-Size"]?.toLong() ?: 0L
                                val tempFile = File(cacheDir, "received_backup.zip")

                                val targetBytesPerSec = 35L * 1024 * 1024

                                try {
                                    val channel = call.receiveChannel()
                                    val startTime = System.currentTimeMillis()
                                    var lastUpdate = 0L
                                    var bytesProcessed = 0L
                                    var smoothedSpeed = 0.0
                                    var lastProgress = 0f

                                    BufferedOutputStream(FileOutputStream(tempFile), 1024 * 512).use { output ->
                                        val buffer = ByteArray(1024 * 128)
                                        while (!channel.isClosedForRead) {
                                            val read = channel.readAvailable(buffer)
                                            if (read == -1) break
                                            if (read > 0) {
                                                output.write(buffer, 0, read)
                                                bytesProcessed += read

                                                val now = System.currentTimeMillis()
                                                val elapsed = now - startTime
                                                val expectedTime = if (bytesProcessed > 0) (bytesProcessed * 1000) / targetBytesPerSec else 0L

                                                if (elapsed < expectedTime) {
                                                    delay(expectedTime - elapsed)
                                                }

                                                val currentNow = System.currentTimeMillis()
                                                if (currentNow - lastUpdate > 500 || bytesProcessed == totalSize) {
                                                    val progress = if (totalSize > 0) (bytesProcessed.toFloat() / totalSize).coerceIn(lastProgress, 1f) else 0f
                                                    lastProgress = progress

                                                    val duration = (currentNow - startTime) / 1000.0
                                                    val instantSpeed = if (duration > 0.1) (bytesProcessed.toDouble() / 1024 / 1024) / duration else 0.0
                                                    smoothedSpeed = if (smoothedSpeed == 0.0) instantSpeed else smoothedSpeed * 0.98 + instantSpeed * 0.02

                                                    _transferState.value = TransferState.Transferring(
                                                        progress, smoothedSpeed,
                                                        if (smoothedSpeed > 0.5) ((totalSize - bytesProcessed).toDouble() / 1024 / 1024 / (smoothedSpeed.coerceAtLeast(0.1))).toLong() else 0L,
                                                        bytesProcessed, totalSize
                                                    )
                                                    lastUpdate = currentNow
                                                }
                                            }
                                        }
                                        output.flush()
                                    }

                                    if (totalSize > 0 && bytesProcessed < totalSize) {
                                        throw Exception("Передача прервана")
                                    }

                                    TransferUtils.setNeedsRestore(applicationContext, true)
                                    _transferState.value = TransferState.Success
                                    call.respond(HttpStatusCode.OK, "Success")
                                } catch (e: Exception) {
                                    if (e !is kotlin.coroutines.cancellation.CancellationException) {
                                        _transferState.value = TransferState.Error("Ошибка приема: ${e.message}")
                                        try { call.respond(HttpStatusCode.InternalServerError, "Error") } catch (ex: Exception) {}
                                    }
                                }
                            }
                        }
                    }
                }

                server?.start(wait = false)
                _transferState.value = TransferState.Connecting("Готов к приему на $hostIp")
            } catch (e: Exception) {
                if (e !is kotlin.coroutines.cancellation.CancellationException) {
                    _transferState.value = TransferState.Error("Ошибка запуска: ${e.message}")
                }
            }
        }
    }

    fun startAsSender(metaData: TransferMetaData) {
        serviceScope.launch {
            stopCurrentJobAndServer()
            transferJob = coroutineContext[Job]

            _transferState.value = TransferState.Preparing
            val notification = createNotification("Подготовка архива...")
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                } else {
                    @Suppress("DEPRECATION")
                    startForeground(NOTIFICATION_ID, notification)
                }
            } catch (e: Exception) { }

            try {
                val backupFile = File(cacheDir, "send_backup.zip")
                withContext(Dispatchers.IO) {
                    TransferUtils.createBackupZip(applicationContext, backupFile)
                }

                ensureActive()
                val fileSize = backupFile.length()

                val client = HttpClient(OkHttp) {
                    engine {
                        config {
                            writeTimeout(0, TimeUnit.MILLISECONDS)
                            connectTimeout(30, TimeUnit.SECONDS)
                        }
                    }
                    install(HttpTimeout) {
                        requestTimeoutMillis = 1800000
                        connectTimeoutMillis = 30000
                    }
                }

                var response: HttpResponse? = null
                var lastException: Exception? = null

                for (i in 1..2) {
                    ensureActive()
                    val requestStartTime = System.currentTimeMillis()
                    var lastProgressUpdate = 0L
                    var smoothedSpeed = 0.0
                    var lastProgress = 0f

                    _transferState.value = TransferState.Connecting("Отправка...")
                    try {
                        response = client.post("http://${metaData.ipAddress}:${metaData.port}/transfer") {
                            header("Authorization", "Bearer ${metaData.authByToken}")
                            header("X-File-Size", fileSize.toString())
                            header(HttpHeaders.ContentLength, fileSize.toString())
                            contentType(ContentType.Application.OctetStream)

                            val channel: ByteReadChannel = backupFile.readChannel()
                            setBody(channel)

                            onUpload { bytesSent, _ ->
                                val now = System.currentTimeMillis()
                                if (now - lastProgressUpdate > 500 || bytesSent == fileSize) {
                                    val duration = (now - requestStartTime) / 1000.0
                                    val instantSpeed = if (duration > 0.1) (bytesSent.toDouble() / 1024 / 1024) / duration else 0.0
                                    smoothedSpeed = if (smoothedSpeed == 0.0) instantSpeed else smoothedSpeed * 0.98 + instantSpeed * 0.02

                                    val progress = if (fileSize > 0) (bytesSent.toFloat() / fileSize).coerceIn(lastProgress, 1f) else 0f
                                    lastProgress = progress

                                    val remaining = if (smoothedSpeed > 0.5) ((fileSize - bytesSent).toDouble() / 1024 / 1024 / (smoothedSpeed.coerceAtLeast(0.1))).toLong() else 0L

                                    _transferState.value = TransferState.Transferring(
                                        progress, smoothedSpeed, remaining, bytesSent, fileSize
                                    )
                                    lastProgressUpdate = now
                                }
                            }
                        }
                        if (response.status == HttpStatusCode.OK) break
                    } catch (e: Exception) {
                        if (e is kotlin.coroutines.cancellation.CancellationException) throw e
                        lastException = e
                        if (i < 2) delay(1000)
                    }
                }

                if (response?.status == HttpStatusCode.OK) {
                    _transferState.value = TransferState.Success
                } else {
                    _transferState.value = TransferState.Error("Ошибка передачи")
                }
                backupFile.delete()
            } catch (e: Exception) {
                if (e !is CancellationException) {
                    _transferState.value = TransferState.Error("Ошибка: ${e.message}")
                }
            } finally {
                delay(3000)
                stopServer() // Используем единый метод остановки
            }
        }
    }

    private fun createNotification(contentText: String): Notification {
        val channelId = CHANNEL_ID
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Перенос данных")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Data Transfer", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        stopServer()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "transfer_channel"
        const val NOTIFICATION_ID = 1001
    }
}