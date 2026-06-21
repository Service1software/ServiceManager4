package com.example.servicemanager.ui

import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.servicemanager.database.DeviceEntity
import com.example.servicemanager.viewmodel.DeviceFilter
import com.example.servicemanager.viewmodel.DeviceViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: DeviceViewModel,
    onAddDeviceClick: () -> Unit,
    onDeviceClick: (Long) -> Unit,
    onTransferClick: () -> Unit
) {
    val devices by viewModel.devices.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    
    val allCount by viewModel.allCount.collectAsState()
    val deliveredCount by viewModel.deliveredCount.collectAsState()
    val undeliveredCount by viewModel.undeliveredCount.collectAsState()

    var deviceToDelete by remember { mutableStateOf<DeviceEntity?>(null) }
    var pinSettingsDevice by remember { mutableStateOf<DeviceEntity?>(null) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    
    var showAddDeviceSheet by remember { mutableStateOf(false) }
    val addSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    var previewImageUris by remember { mutableStateOf<List<String>>(emptyList()) }
    var initialPreviewIndex by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Bar - EXACTLY same as ConsumablesScreen
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 25.dp) 
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Service Manager",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Меню",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DropdownMenuItem(
                            text = { Text("Перенос данных") },
                            onClick = {
                                showMenu = false
                                onTransferClick()
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.Sync, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Политика конфиденциальности") },
                            onClick = {
                                showMenu = false
                                showPrivacyPolicy = true
                            },
                            leadingIcon = {
                                Icon(Icons.Default.PrivacyTip, contentDescription = null)
                            }
                        )
                    }
                }
            }
            
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { viewModel.setSearchQuery(it) },
                                singleLine = true,
                                textStyle = TextStyle(fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface),
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                decorationBox = { innerTextField ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (searchQuery.isEmpty()) {
                                            Text("Поиск", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.width(12.dp))
                    
                    Box(
                        modifier = Modifier
                            .size(43.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { showAddDeviceSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.NoteAlt,
                            contentDescription = "Add",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    FilterTab(
                        label = "Все",
                        count = allCount,
                        isSelected = selectedFilter == DeviceFilter.ALL,
                        onClick = { viewModel.setFilter(DeviceFilter.ALL) }
                    )
                    FilterTab(
                        label = "Выданы",
                        count = deliveredCount,
                        isSelected = selectedFilter == DeviceFilter.DELIVERED,
                        onClick = { viewModel.setFilter(DeviceFilter.DELIVERED) }
                    )
                    FilterTab(
                        label = "Не выданы",
                        count = undeliveredCount,
                        isSelected = selectedFilter == DeviceFilter.UNDELIVERED,
                        onClick = { viewModel.setFilter(DeviceFilter.UNDELIVERED) }
                    )
                }
            }
            
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
        }

        // List
        Box(modifier = Modifier.weight(1f)) {
            if (devices.isEmpty() && searchQuery.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (selectedFilter == DeviceFilter.ALL) "Нет добавленных устройств" else "Нет устройств в этой категории",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 16.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(devices, key = { it.id }) { device ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    deviceToDelete = device
                                }
                                false
                            }
                        )

                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = false,
                            backgroundContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(end = 12.dp)
                                            .size(43.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { deviceToDelete = device },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = Color(0xFFFF3B30),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        ) {
                            DeviceCard(
                                device = device,
                                onClick = { onDeviceClick(device.id) },
                                onImageClick = { index ->
                                    previewImageUris = device.imageUris.split("|").filter { it.isNotEmpty() }
                                    initialPreviewIndex = index
                                },
                                onPinClick = { viewModel.togglePin(device) },
                                onPinLongClick = { pinSettingsDevice = device }
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (deviceToDelete != null) {
        AlertDialog(
            onDismissRequest = { deviceToDelete = null },
            title = { Text("Удалить заявку", color = MaterialTheme.colorScheme.onSurface) },
            text = { Text("Вы уверены, что хотите удалить заявку на ${deviceToDelete?.deviceName}?", color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deviceToDelete?.let { viewModel.deleteDevice(it) }
                        deviceToDelete = null
                    }
                ) {
                    Text("Удалить", color = Color(0xFFFF3B30), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deviceToDelete = null }) {
                    Text("Отмена", color = MaterialTheme.colorScheme.onSurface)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp)
        )
    }

    if (pinSettingsDevice != null) {
        PinActionDialog(
            device = pinSettingsDevice!!,
            onDismiss = { pinSettingsDevice = null },
            onConfirm = { action, value ->
                viewModel.updatePinAction(pinSettingsDevice!!, action, value)
                pinSettingsDevice = null
            }
        )
    }

    if (showAddDeviceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddDeviceSheet = false },
            sheetState = addSheetState,
            containerColor = MaterialTheme.colorScheme.background,
            dragHandle = null,
            modifier = Modifier.fillMaxSize()
        ) {
            AddDeviceScreen(
                viewModel = viewModel,
                onNavigateBack = { showAddDeviceSheet = false }
            )
        }
    }

    if (showPrivacyPolicy) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicy = false },
            title = { Text("Политика конфиденциальности", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Данное приложение \"Service Manager\" не собирает, не передает и не хранит ваши персональные данные на внешних серверах. \n\nВсе введенные вами данные хранятся исключительно локально на вашем мобильном устройстве в защищенном хранилище приложения.\n\nПеренос данных осуществляется напрямую между вашими устройствами по локальной сети Wi-Fi. Приложение не использует облачные хранилища или промежуточные серверы для передачи вашей базы данных и фотографий. Данные передаются в зашифрованном виде и не сохраняются нигде, кроме целевого устройства.\n\nПриложение запрашивает разрешение на использование камеры только для создания фотографий принимаемых устройств, расходных материалов и сканирования кодов для переноса данных. Эти фотографии также сохраняются только в памяти вашего телефона. \n\nУдаление приложения приведет к безвозвратному удалению всей локальной базы данных и связанных с ней фотографий.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyPolicy = false }) {
                    Text("Понятно", fontWeight = FontWeight.Bold)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp)
        )
    }
    
    if (previewImageUris.isNotEmpty()) {
        ZoomableImageDialog(
            imageUris = previewImageUris,
            initialIndex = initialPreviewIndex,
            onDismiss = { previewImageUris = emptyList() }
        )
    }
}

@Composable
fun PinActionDialog(
    device: DeviceEntity,
    onDismiss: () -> Unit,
    onConfirm: (Int, Double) -> Unit
) {
    var selectedAction by remember { mutableIntStateOf(device.pinAction) }
    var percentValue by remember { 
        mutableStateOf(if (device.pinValue % 1 == 0.0) device.pinValue.toInt().toString() else device.pinValue.toString()) 
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Настройка метки", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) },
        containerColor = MaterialTheme.colorScheme.surface,
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Выберите действие:", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { selectedAction = 0 }) {
                    RadioButton(selected = selectedAction == 0, onClick = { selectedAction = 0 })
                    Text("Считать как обычно", color = MaterialTheme.colorScheme.onSurface)
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { selectedAction = 1 }) {
                    RadioButton(selected = selectedAction == 1, onClick = { selectedAction = 1 })
                    Text("Не считать в сумму (0р)", color = MaterialTheme.colorScheme.onSurface)
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { selectedAction = 2 }) {
                    RadioButton(selected = selectedAction == 2, onClick = { selectedAction = 2 })
                    Text("Считать процент (%)", color = MaterialTheme.colorScheme.onSurface)
                }
                if (selectedAction == 2) {
                    OutlinedTextField(
                        value = percentValue,
                        onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 3) percentValue = it },
                        label = { Text("Укажите %") },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedAction, percentValue.toDoubleOrNull() ?: 100.0) }) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun FilterTab(
    label: String,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
    
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
            .clickable(onClick = onClick)
            .width(IntrinsicSize.Max),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "$label:$count",
            fontSize = 15.sp,
            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
            color = if (isSelected) activeColor else inactiveColor,
            modifier = Modifier.padding(bottom = 8.dp),
            maxLines = 1,
            softWrap = false
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(
                    if (isSelected) activeColor else Color.Transparent,
                    RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                )
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DeviceCard(
    device: DeviceEntity,
    onClick: () -> Unit,
    onImageClick: (Int) -> Unit,
    onPinClick: () -> Unit,
    onPinLongClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Icon(
                imageVector = if (device.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                contentDescription = "Pin",
                tint = if (device.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(20.dp)
                    .combinedClickable(
                        onClick = onPinClick,
                        onLongClick = onPinLongClick
                    )
            )

            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (device.imageUri.isNotEmpty()) {
                    AsyncImage(
                        model = device.imageUri,
                        contentDescription = null,
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onImageClick(0) },
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.deviceName,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(end = 24.dp)
                    )
                    Text(
                        text = "№${device.receiptNumber}",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val sdf = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                    Text(
                        text = sdf.format(Date(device.createdDate)),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Text(
                        text = device.problemDescription,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val displayPrice = if (device.isPinned && device.pinAction != 0) {
                             if (device.pinAction == 1) "0р (метка)" else "${((device.repairPrice.toDoubleOrNull() ?: 0.0) * (device.pinValue / 100.0)).toLong()}р (${device.pinValue.toInt()}%)"
                        } else {
                            "${device.repairPrice}р"
                        }
                        Text(
                            text = displayPrice,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = if (device.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        val deliveredText = if (device.isDelivered) "выдан" else "не выдан"
                        val deliveredColor = if (device.isDelivered) Color(0xFF4CAF50) else Color(0xFFFF5252)
                        Text(
                            text = deliveredText,
                            color = deliveredColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
