package com.example.servicemanager.ui

import android.Manifest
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
import com.example.servicemanager.viewmodel.DeviceViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditConsumableScreen(
    consumableId: Long,
    viewModel: DeviceViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val consumableState by viewModel.getConsumableById(consumableId).collectAsState(initial = null)

    var deviceName by remember { mutableStateOf("") }
    var receiptNumber by remember { mutableStateOf("") }
    var consumablePrice by remember { mutableStateOf("") }
    var dateAccepted by remember { mutableStateOf("") }
    var consumableName by remember { mutableStateOf("") }
    val selectedImageUris = remember { mutableStateListOf<Uri>() }

    val scrollState = rememberScrollState()
    var showPermissionDialog by remember { mutableStateOf(false) }
    
    var previewImageUris by remember { mutableStateOf<List<String>>(emptyList()) }
    var initialPreviewIndex by remember { mutableIntStateOf(0) }

    // Gallery Launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        val remaining = 5 - selectedImageUris.size
        if (remaining > 0) {
            selectedImageUris.addAll(uris.take(remaining))
        }
    }

    // Camera Launcher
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
            val file = File(context.cacheDir, "edit_cons_cam_${System.currentTimeMillis()}.jpg")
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

    LaunchedEffect(consumableState) {
        consumableState?.let { consumable ->
            if (deviceName.isEmpty()) {
                deviceName = consumable.deviceName
                receiptNumber = consumable.receiptNumber
                consumablePrice = consumable.consumablePrice
                dateAccepted = consumable.dateAccepted
                consumableName = consumable.consumableName
                
                if (selectedImageUris.isEmpty()) {
                    val uris = consumable.imageUris.split("|").filter { it.isNotEmpty() }.map { Uri.parse(it) }
                    selectedImageUris.addAll(uris)
                }
            }
        }
    }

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

                            consumableState?.let { original ->
                                val updatedConsumable = original.copy(
                                    deviceName = deviceName,
                                    receiptNumber = receiptNumber,
                                    consumablePrice = consumablePrice,
                                    dateAccepted = dateAccepted,
                                    consumableName = consumableName,
                                    imageUri = savedUris.firstOrNull() ?: "",
                                    imageUris = savedUris.joinToString("|")
                                )
                                viewModel.updateConsumable(updatedConsumable)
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
            InputField(label = "Сумма расходника", value = consumablePrice, onValueChange = { consumablePrice = it })
            InputField(label = "Дата принятия", value = dateAccepted, onValueChange = { dateAccepted = it })
            InputField(label = "Название расходника", value = consumableName, onValueChange = { consumableName = it })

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
                                            val file = File(context.cacheDir, "edit_cons_cam_${System.currentTimeMillis()}.jpg")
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
