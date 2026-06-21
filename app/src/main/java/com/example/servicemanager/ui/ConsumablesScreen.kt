package com.example.servicemanager.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.outlined.Sync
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.servicemanager.database.ConsumableEntity
import com.example.servicemanager.viewmodel.DeviceViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsumablesScreen(
    viewModel: DeviceViewModel,
    onAddConsumableClick: () -> Unit,
    onConsumableClick: (Long) -> Unit,
    onMainClick: () -> Unit,
    onReportClick: () -> Unit,
    onTransferClick: () -> Unit
) {
    BackHandler {
        onMainClick()
    }

    val consumables by viewModel.consumables.collectAsState()
    val searchQuery by viewModel.consumableSearchQuery.collectAsState()
    var consumableToDelete by remember { mutableStateOf<ConsumableEntity?>(null) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    var showAddConsumableSheet by remember { mutableStateOf(false) }
    val addSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    var previewImageUris by remember { mutableStateOf<List<String>>(emptyList()) }
    var initialPreviewIndex by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Bar - EXACTLY same as MainScreen
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 25.dp) // Reverted to 48.dp to match MainScreen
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
                                onValueChange = { viewModel.setConsumableSearchQuery(it) },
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
                            .clickable { showAddConsumableSheet = true },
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
            }
            
            // To match MainScreen spacing (Tabs area height + Spacers)
            Spacer(modifier = Modifier.height(20.dp))
            Spacer(modifier = Modifier.height(28.dp)) 

            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            if (consumables.isEmpty() && searchQuery.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Нет добавленных расходников", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(consumables, key = { it.id }) { consumable ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    consumableToDelete = consumable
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
                                            .clickable { consumableToDelete = consumable },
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
                            ConsumableCard(
                                consumable = consumable,
                                onClick = { onConsumableClick(consumable.id) },
                                onImageClick = { index ->
                                    previewImageUris = consumable.imageUris.split("|").filter { it.isNotEmpty() }
                                    initialPreviewIndex = index
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (consumableToDelete != null) {
        AlertDialog(
            onDismissRequest = { consumableToDelete = null },
            title = { Text("Удалить расходник", color = MaterialTheme.colorScheme.onSurface) },
            text = { Text("Вы уверены, что хотите удалить этот расходник?", color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                TextButton(
                    onClick = {
                        consumableToDelete?.let { viewModel.deleteConsumable(it) }
                        consumableToDelete = null
                    }
                ) {
                    Text("Удалить", color = Color(0xFFFF3B30), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { consumableToDelete = null }) {
                    Text("Отмена", color = MaterialTheme.colorScheme.onSurface)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp)
        )
    }

    if (showAddConsumableSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddConsumableSheet = false },
            sheetState = addSheetState,
            containerColor = MaterialTheme.colorScheme.background,
            dragHandle = null,
            modifier = Modifier.fillMaxSize()
        ) {
            AddConsumableScreen(
                viewModel = viewModel,
                onNavigateBack = { showAddConsumableSheet = false }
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
                        text = "Данное приложение \"Service Manager\" не собирает, не передает и не хранит ваши персональные данные на внешних серверах. " +
                                "\n\nВсе введенные вами данные (названия устройств, номера квитанций, фотографии и описания неисправностей) хранятся исключительно локально на вашем мобильном устройстве в защищенном хранилище приложения." +
                                "\n\nПеренос данных осуществляется напрямую между вашими устройствами по локальной сети Wi-Fi. Приложение не использует облачные хранилища или промежуточные серверы для передачи вашей базы данных и фотографий. Данные передаются в зашифрованном виде и не сохраняются нигде, кроме целевого устройства." +
                                "\n\nПриложение запрашивает разрешение на использование камеры только для создания фотографий принимаемых устройств, расходных материалов и сканирования кодов для переноса данных. Эти фотографии также сохраняются только в памяти вашего телефона. " +
                                "\n\nУдаление приложения приведет к безвозвратному удалению всей локальной базы данных и связанных с ней фотографий.",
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
fun ConsumableCard(
    consumable: ConsumableEntity,
    onClick: () -> Unit,
    onImageClick: (Int) -> Unit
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
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (consumable.imageUri.isNotEmpty()) {
                AsyncImage(
                    model = consumable.imageUri,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = consumable.deviceName,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "№${consumable.receiptNumber}",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${consumable.consumablePrice}р",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = consumable.dateAccepted,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
                
                Text(
                    text = consumable.consumableName,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                    lineHeight = 16.sp
                )
            }
        }
    }
}
