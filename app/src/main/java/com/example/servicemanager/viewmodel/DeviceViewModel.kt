package com.example.servicemanager.viewmodel

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.servicemanager.NotificationReceiver
import com.example.servicemanager.database.AppDatabase
import com.example.servicemanager.database.ConsumableEntity
import com.example.servicemanager.database.DeviceEntity
import com.example.servicemanager.repository.DeviceRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToLong

enum class DeviceFilter {
    ALL, DELIVERED, UNDELIVERED
}

class DeviceViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: DeviceRepository
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _selectedFilter = MutableStateFlow(DeviceFilter.ALL)
    val selectedFilter: StateFlow<DeviceFilter> = _selectedFilter

    private val _consumableSearchQuery = MutableStateFlow("")
    val consumableSearchQuery: StateFlow<String> = _consumableSearchQuery

    // Custom Range for Report
    private val _customStartDate = MutableStateFlow<Long?>(null)
    val customStartDate: StateFlow<Long?> = _customStartDate

    private val _customEndDate = MutableStateFlow<Long?>(null)
    val customEndDate: StateFlow<Long?> = _customEndDate

    init {
        val deviceDao = AppDatabase.getDatabase(application).deviceDao()
        repository = DeviceRepository(deviceDao)
    }

    /**
     * Расчет стоимости с учетом активной метки (Pin).
     * Результат возвращается как Long для исключения дробных частей и ошибок точности.
     */
    private fun getEffectivePrice(device: DeviceEntity): Long {
        val basePrice = device.repairPrice.toDoubleOrNull() ?: 0.0
        if (!device.isPinned) return basePrice.roundToLong()
        
        val price = when (device.pinAction) {
            1 -> 0.0 // Не считать сумму
            2 -> basePrice * (device.pinValue / 100.0) // Процент от суммы
            else -> basePrice
        }
        return price.roundToLong()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val devices: StateFlow<List<DeviceEntity>> = combine(
        repository.allDevices,
        _searchQuery,
        _selectedFilter
    ) { allDevices, query, filter ->
        allDevices.filter { device ->
            val matchesQuery = if (query.isEmpty()) {
                true
            } else {
                device.deviceName.contains(query, ignoreCase = true) ||
                        device.receiptNumber.contains(query, ignoreCase = true) ||
                        device.problemDescription.contains(query, ignoreCase = true)
            }
            
            val matchesFilter = when (filter) {
                DeviceFilter.ALL -> true
                DeviceFilter.DELIVERED -> device.isDelivered
                DeviceFilter.UNDELIVERED -> !device.isDelivered
            }
            
            matchesQuery && matchesFilter
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val consumables: StateFlow<List<ConsumableEntity>> = _consumableSearchQuery
        .flatMapLatest { query ->
            if (query.isEmpty()) {
                repository.allConsumables
            } else {
                repository.searchConsumables(query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val undeliveredCount: StateFlow<Int> = repository.allDevices
        .map { list -> list.count { !it.isDelivered } }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val deliveredCount: StateFlow<Int> = repository.allDevices
        .map { list -> list.count { it.isDelivered } }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val allCount: StateFlow<Int> = repository.allDevices
        .map { list -> list.size }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val totalSalary: StateFlow<Long> = repository.allDevices
        .map { list ->
            list.filter { it.isDelivered }.sumOf { getEffectivePrice(it) }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0L)

    val customRangeSalary: StateFlow<Long> = combine(
        repository.allDevices,
        _customStartDate,
        _customEndDate
    ) { list, start, end ->
        if (start == null || end == null) return@combine 0L
        val endCal = Calendar.getInstance().apply { 
            timeInMillis = end
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        val startCal = Calendar.getInstance().apply {
            timeInMillis = start
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        
        list.filter { 
            it.isDelivered && it.createdDate >= startCal.timeInMillis && it.createdDate <= endCal.timeInMillis 
        }.sumOf { getEffectivePrice(it) }
    }.stateIn(viewModelScope, SharingStarted.Lazily, 0L)

    val monthlySalaries: StateFlow<List<Pair<String, Long>>> = repository.allDevices
        .map { list ->
            val monthFormat = SimpleDateFormat("MMMM yyyy", Locale("ru"))
            val monthYearMap = list.filter { it.isDelivered }.groupBy {
                val cal = Calendar.getInstance()
                cal.timeInMillis = it.createdDate
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }.mapValues { entry ->
                entry.value.sumOf { getEffectivePrice(it) }
            }
            
            monthYearMap.entries
                .sortedByDescending { it.key }
                .map { 
                    monthFormat.format(Date(it.key)).replaceFirstChar { char -> char.uppercase() } to it.value 
                }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val totalConsumables: StateFlow<Long> = repository.allConsumables
        .map { list ->
            list.sumOf { it.consumablePrice.toDoubleOrNull()?.roundToLong() ?: 0L }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0L)

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: DeviceFilter) {
        _selectedFilter.value = filter
    }

    fun setConsumableSearchQuery(query: String) {
        _consumableSearchQuery.value = query
    }

    fun setCustomRange(start: Long?, end: Long?) {
        _customStartDate.value = start
        _customEndDate.value = end
    }

    // Pin Logic
    fun togglePin(device: DeviceEntity) {
        viewModelScope.launch {
            repository.update(device.copy(isPinned = !device.isPinned))
        }
    }

    fun updatePinAction(device: DeviceEntity, action: Int, value: Double) {
        viewModelScope.launch {
            repository.update(device.copy(pinAction = action, pinValue = value, isPinned = true))
        }
    }

    fun addDevice(
        name: String,
        receipt: String,
        description: String,
        status: String,
        price: String,
        date: String,
        imageUris: List<String>,
        wifi: Boolean,
        camera: Boolean,
        sound: Boolean,
        microphone: Boolean,
        faceId: Boolean,
        flashlight: Boolean,
        network: Boolean,
        vibration: Boolean,
        sensors: Boolean,
        buttons: Boolean,
        deadlineDate: Long? = null,
        isDelivered: Boolean = false
    ) {
        viewModelScope.launch {
            val sdf = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            val dateMillis = try {
                sdf.parse(date)?.time ?: System.currentTimeMillis()
            } catch (e: Exception) {
                System.currentTimeMillis()
            }

            val device = DeviceEntity(
                deviceName = name,
                receiptNumber = receipt,
                problemDescription = description,
                status = status,
                repairPrice = price,
                imageUri = imageUris.firstOrNull() ?: "",
                imageUris = imageUris.joinToString("|"),
                createdDate = dateMillis,
                deadlineDate = deadlineDate,
                isDelivered = isDelivered,
                checkWifi = wifi,
                checkCamera = camera,
                checkSound = sound,
                checkMicrophone = microphone,
                checkFaceId = faceId,
                checkFlashlight = flashlight,
                checkNetwork = network,
                checkVibration = vibration,
                checkSensors = sensors,
                checkButtons = buttons
            )
            val newId = repository.insert(device)
            
            deadlineDate?.let {
                scheduleDeadlineNotification(newId, name, receipt, it)
            }
        }
    }

    fun updateDevice(device: DeviceEntity) {
        viewModelScope.launch {
            repository.update(device)
            if (device.deadlineDate != null) {
                scheduleDeadlineNotification(device.id, device.deviceName, device.receiptNumber, device.deadlineDate)
            } else {
                cancelNotification(device.id, device.receiptNumber)
            }
        }
    }

    private fun scheduleDeadlineNotification(id: Long, deviceName: String, receiptNumber: String, timestamp: Long) {
        val intent = Intent(getApplication(), NotificationReceiver::class.java).apply {
            putExtra("deviceName", deviceName)
            putExtra("receiptNumber", receiptNumber)
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            getApplication(),
            id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = getApplication<Application>().getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        if (timestamp > System.currentTimeMillis()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    timestamp,
                    pendingIntent
                )
            } catch (e: SecurityException) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, timestamp, pendingIntent)
            }
        }
    }

    private fun cancelNotification(id: Long, receiptNumber: String) {
        val intent = Intent(getApplication(), NotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            getApplication(),
            id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = getApplication<Application>().getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
    }

    fun deleteDevice(device: DeviceEntity) {
        viewModelScope.launch {
            cancelNotification(device.id, device.receiptNumber)
            repository.delete(device)
        }
    }

    fun getDeviceById(id: Long): Flow<DeviceEntity?> {
        return repository.allDevices.map { list -> list.find { it.id == id } }
    }

    // Consumables Logic
    fun addConsumable(
        deviceName: String,
        receiptNumber: String,
        price: String,
        date: String,
        consumableName: String,
        imageUris: List<String>
    ) {
        viewModelScope.launch {
            val consumable = ConsumableEntity(
                deviceName = deviceName,
                receiptNumber = receiptNumber,
                consumablePrice = price,
                dateAccepted = date,
                consumableName = consumableName,
                imageUri = imageUris.firstOrNull() ?: "",
                imageUris = imageUris.joinToString("|")
            )
            repository.insertConsumable(consumable)
        }
    }

    fun updateConsumable(consumable: ConsumableEntity) {
        viewModelScope.launch {
            repository.updateConsumable(consumable)
        }
    }

    fun deleteConsumable(consumable: ConsumableEntity) {
        viewModelScope.launch {
            repository.deleteConsumable(consumable)
        }
    }

    fun getConsumableById(id: Long): Flow<ConsumableEntity?> {
        return consumables.map { list -> list.find { it.id == id } }
    }
}
