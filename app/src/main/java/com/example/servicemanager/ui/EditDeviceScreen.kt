package com.example.servicemanager.ui

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.servicemanager.database.DeviceEntity
import com.example.servicemanager.viewmodel.DeviceViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDeviceScreen(
    deviceId: Long,
    viewModel: DeviceViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val deviceState by viewModel.getDeviceById(deviceId).collectAsState(initial = null)
    
    var deviceName by remember { mutableStateOf("") }
    var receiptNumber by remember { mutableStateOf("") }
    var repairPrice by remember { mutableStateOf("") }
    var dateReceived by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val selectedImageUris = remember { mutableStateListOf<Uri>() }

    var deadlineDateStr by remember { mutableStateOf("") }
    var deadlineTimestamp by remember { mutableStateOf<Long?>(null) }
    var isDelivered by remember { mutableStateOf(false) }

    var checkWifi by remember { mutableStateOf(false) }
    var checkCamera by remember { mutableStateOf(false) }
    var checkSound by remember { mutableStateOf(false) }
    var checkMicrophone by remember { mutableStateOf(false) }
    var checkFaceId by remember { mutableStateOf(false) }
    var checkFlashlight by remember { mutableStateOf(false) }
    var checkNetwork by remember { mutableStateOf(false) }
    var checkVibration by remember { mutableStateOf(false) }
    var checkSensors by remember { mutableStateOf(false) }
    var checkButtons by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    var showPermissionDialog by remember { mutableStateOf(false) }
    
    var previewImageUris by remember { mutableStateOf<List<String>>(emptyList()) }
    var initialPreviewIndex by remember { mutableIntStateOf(0) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        val remaining = 5 - selectedImageUris.size
        if (remaining > 0) {
            selectedImageUris.addAll(uris.take(remaining))
        }
    }

    var tempImageUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempImageUri != null) {
            if (selectedImageUris.size < 5) {
                selectedImageUris.add(tempImageUri!!)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val file = File(context.cacheDir, "edit_cam_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            tempImageUri = uri
            cameraLauncher.launch(uri)
        } else {
            showPermissionDialog = true
        }
    }

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = { Text("Разрешение на камеру") },
            text = { Text("Необходимо разрешить доступ к камере в настройках устройства, чтобы сделать фото.") },
            confirmButton = {
                TextButton(onClick = {
                    showPermissionDialog = false
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                }) {
                    Text("В настройки", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    LaunchedEffect(deviceState) {
        deviceState?.let { device ->
            if (deviceName.isEmpty()) {
                deviceName = device.deviceName
                receiptNumber = device.receiptNumber
                repairPrice = device.repairPrice
                description = device.problemDescription
                val sdf = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                dateReceived = sdf.format(Date(device.createdDate))
                
                device.deadlineDate?.let {
                    deadlineTimestamp = it
                    deadlineDateStr = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(it))
                }
                
                isDelivered = device.isDelivered
                checkWifi = device.checkWifi
                checkCamera = device.checkCamera
                checkSound = device.checkSound
                checkMicrophone = device.checkMicrophone
                checkFaceId = device.checkFaceId
                checkFlashlight = device.checkFlashlight
                checkNetwork = device.checkNetwork
                checkVibration = device.checkVibration
                checkSensors = device.checkSensors
                checkButtons = device.checkButtons

                if (selectedImageUris.isEmpty()) {
                    val uris = device.imageUris.split("|").filter { it.isNotEmpty() }.map { Uri.parse(it) }
                    selectedImageUris.addAll(uris)
                }
            }
        }
    }

    val calendar = Calendar.getInstance()
    
    val timePickerDialog = TimePickerDialog(
        context,
        { _, hourOfDay, minute ->
            val selectedCalendar = Calendar.getInstance()
            deadlineTimestamp?.let { selectedCalendar.timeInMillis = it }
            selectedCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
            selectedCalendar.set(Calendar.MINUTE, minute)
            selectedCalendar.set(Calendar.SECOND, 0)
            
            deadlineTimestamp = selectedCalendar.timeInMillis
            deadlineDateStr = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(selectedCalendar.time)
        },
        calendar.get(Calendar.HOUR_OF_DAY),
        calendar.get(Calendar.MINUTE),
        true
    )

    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val selectedCalendar = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, dayOfMonth)
            }
            deadlineTimestamp = selectedCalendar.timeInMillis
            timePickerDialog.show()
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, start = 20.dp, end = 20.dp) // Lifted up to match MainScreen
                    .height(56.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        if (deviceName.isNotBlank() && receiptNumber.isNotBlank()) {
                            val savedUris = selectedImageUris.map { uri ->
                                if (uri.toString().startsWith("file://")) uri.toString()
                                else saveImageToInternalStorage(context, uri) ?: ""
                            }.filter { it.isNotEmpty() }

                            val sdf = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                            val finalTime = try {
                                if (isValidDate(dateReceived)) {
                                    sdf.parse(dateReceived)?.time ?: System.currentTimeMillis()
                                } else {
                                    System.currentTimeMillis()
                                }
                            } catch (e: Exception) {
                                System.currentTimeMillis()
                            }

                            deviceState?.let { original ->
                                val updatedDevice = original.copy(
                                    deviceName = deviceName,
                                    receiptNumber = receiptNumber,
                                    repairPrice = repairPrice,
                                    problemDescription = description,
                                    imageUri = savedUris.firstOrNull() ?: "",
                                    imageUris = savedUris.joinToString("|"),
                                    createdDate = finalTime,
                                    deadlineDate = deadlineTimestamp,
                                    isDelivered = isDelivered,
                                    checkWifi = checkWifi,
                                    checkCamera = checkCamera,
                                    checkSound = checkSound,
                                    checkMicrophone = checkMicrophone,
                                    checkFaceId = checkFaceId,
                                    checkFlashlight = checkFlashlight,
                                    checkNetwork = checkNetwork,
                                    checkVibration = checkVibration,
                                    checkSensors = checkSensors,
                                    checkButtons = checkButtons
                                )
                                viewModel.updateDevice(updatedDevice)
                            }
                            onNavigateBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.width(100.dp).height(32.dp).clip(RoundedCornerShape(14.dp)),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("Сохранить", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Button(
                    onClick = onNavigateBack,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.width(90.dp).height(32.dp).clip(RoundedCornerShape(14.dp)),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("Отмена", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp)
                .verticalScroll(scrollState)
        ) {
            InputField(label = "Название устройства", value = deviceName, onValueChange = { deviceName = it })
            InputField(label = "Номер квитанции", value = receiptNumber, onValueChange = { receiptNumber = it })
            InputField(label = "Сумма ремонта", value = repairPrice, onValueChange = { repairPrice = it })
            InputField(label = "Дата приемки", value = dateReceived, onValueChange = { dateReceived = it })
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { isDelivered = !isDelivered }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Устройство выдано",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = isDelivered,
                    onCheckedChange = { isDelivered = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF4CAF50),
                        checkedTrackColor = Color(0xFF4CAF50).copy(alpha = 0.5f)
                    )
                )
            }

            Column(modifier = Modifier.padding(vertical = 10.dp)) {
                Text(
                    text = "Срок ремонта (уведомление)",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
                )
                OutlinedTextField(
                    value = deadlineDateStr,
                    onValueChange = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(CircleShape)
                        .clickable { datePickerDialog.show() },
                    enabled = false,
                    readOnly = true,
                    shape = CircleShape,
                    placeholder = { Text("Выберите дату и время", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    trailingIcon = {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }

            InputField(label = "Описание", value = description, onValueChange = { description = it }, isMultiline = true)

            Spacer(modifier = Modifier.height(24.dp))
            Text("Чек-лист проверки:", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
            Spacer(modifier = Modifier.height(16.dp))

            val checklist = listOf(
                "Wi-Fi" to checkWifi, "Камера" to checkCamera, "Звук" to checkSound,
                "Микрофоны" to checkMicrophone, "Face ID" to checkFaceId, "Фонарик" to checkFlashlight,
                "Сеть" to checkNetwork, "Вибрация" to checkVibration, "Датчики" to checkSensors, "Кнопки" to checkButtons
            )

            checklist.chunked(2).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    row.forEach { (label, checked) ->
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    when (label) {
                                        "Wi-Fi" -> checkWifi = !checkWifi
                                        "Камера" -> checkCamera = !checkCamera
                                        "Звук" -> checkSound = !checkSound
                                        "Микрофоны" -> checkMicrophone = !checkMicrophone
                                        "Face ID" -> checkFaceId = !checkFaceId
                                        "Фонарик" -> checkFlashlight = !checkFlashlight
                                        "Сеть" -> checkNetwork = !checkNetwork
                                        "Вибрация" -> checkVibration = !checkVibration
                                        "Датчики" -> checkSensors = !checkSensors
                                        "Кнопки" -> checkButtons = !checkButtons
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    when (label) {
                                        "Wi-Fi" -> checkWifi = isChecked
                                        "Камера" -> checkCamera = isChecked
                                        "Звук" -> checkSound = isChecked
                                        "Микрофоны" -> checkMicrophone = isChecked
                                        "Face ID" -> checkFaceId = isChecked
                                        "Фонарик" -> checkFlashlight = isChecked
                                        "Сеть" -> checkNetwork = isChecked
                                        "Вибрация" -> checkVibration = isChecked
                                        "Датчики" -> checkSensors = isChecked
                                        "Кнопки" -> checkButtons = isChecked
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary, uncheckedColor = MaterialTheme.colorScheme.outlineVariant)
                            )
                            Text(text = label, fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                    if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("Фото (до 5 шт.):", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
            Spacer(modifier = Modifier.height(12.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(selectedImageUris) { index, uri ->
                    Box(modifier = Modifier.size(100.dp)) {
                        AsyncImage(
                            model = uri,
                            contentDescription = null,
                            modifier = Modifier
                                .size(100.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    previewImageUris = selectedImageUris.map { it.toString() }
                                    initialPreviewIndex = index
                                },
                            contentScale = ContentScale.Crop
                        )
                        IconButton(
                            onClick = { selectedImageUris.remove(uri) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.5f))
                        ) {
                            Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                
                if (selectedImageUris.size < 5) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                modifier = Modifier
                                    .size(100.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                            val file = File(context.cacheDir, "edit_cam_${System.currentTimeMillis()}.jpg")
                                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                            tempImageUri = uri
                                            cameraLauncher.launch(uri)
                                        } else {
                                            permissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.AddAPhoto, null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Камера", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            
                            Surface(
                                modifier = Modifier
                                    .size(100.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { galleryLauncher.launch("image/*") },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.PhotoLibrary, null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Галерея", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
        
        if (previewImageUris.isNotEmpty()) {
            ZoomableImageDialog(
                imageUris = previewImageUris,
                initialIndex = initialPreviewIndex,
                onDismiss = { previewImageUris = emptyList() }
            )
        }
    }
}
