package com.example.servicemanager.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

fun isValidDate(dateStr: String): Boolean {
    return try {
        val sdf = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        sdf.isLenient = false
        sdf.parse(dateStr)
        true
    } catch (e: Exception) {
        false
    }
}

/**
 * Оптимизированное сохранение изображений:
 * - Масштабирование до 1920px по длинной стороне
 * - Сжатие JPEG 80%
 * - Исправление ориентации (EXIF)
 */
fun saveImageToInternalStorage(context: Context, uri: Uri): String? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val originalBitmap = BitmapFactory.decodeStream(inputStream) ?: return null
        
        // 1. Исправляем ориентацию (если есть)
        val rotatedBitmap = try {
            val exifInputStream = context.contentResolver.openInputStream(uri)
            val orientation = if (exifInputStream != null) {
                val exif = ExifInterface(exifInputStream)
                exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } else ExifInterface.ORIENTATION_NORMAL
            rotateBitmap(originalBitmap, orientation)
        } catch (e: Exception) {
            originalBitmap
        }

        // 2. Масштабируем до 1920px (требование 1)
        val scaledBitmap = scaleBitmapIfNeeded(rotatedBitmap, 1920)

        // 3. Сохраняем как JPEG 80% (требование 1)
        val fileName = "img_${System.currentTimeMillis()}.jpg"
        val file = File(context.filesDir, fileName)
        val outputStream = FileOutputStream(file)
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        
        outputStream.flush()
        outputStream.close()
        
        // Очищаем ресурсы
        if (scaledBitmap != rotatedBitmap) scaledBitmap.recycle()
        if (rotatedBitmap != originalBitmap) rotatedBitmap.recycle()
        originalBitmap.recycle()

        Uri.fromFile(file).toString()
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxSide: Int): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    
    if (width <= maxSide && height <= maxSide) return bitmap
    
    val ratio = width.toFloat() / height.toFloat()
    val newWidth: Int
    val newHeight: Int
    
    if (width > height) {
        newWidth = maxSide
        newHeight = (maxSide / ratio).toInt()
    } else {
        newHeight = maxSide
        newWidth = (maxSide * ratio).toInt()
    }
    
    return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
}

private fun rotateBitmap(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        else -> return bitmap
    }
    return try {
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        bitmap.recycle()
        rotated
    } catch (e: OutOfMemoryError) {
        bitmap
    }
}

@Composable
fun InputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isMultiline: Boolean = false
) {
    Column(modifier = Modifier.padding(vertical = 10.dp)) {
        Text(
            text = label,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = if (isMultiline) {
                Modifier.fillMaxWidth().height(120.dp)
            } else {
                Modifier.fillMaxWidth().height(54.dp)
            },
            shape = if (isMultiline) RoundedCornerShape(20.dp) else CircleShape,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                focusedLabelColor = MaterialTheme.colorScheme.primary
            ),
            singleLine = !isMultiline
        )
    }
}
