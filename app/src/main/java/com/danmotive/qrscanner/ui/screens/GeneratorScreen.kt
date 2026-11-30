package com.danmotive.qrscanner.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.danmotive.qrscanner.R
import com.danmotive.qrscanner.ui.core.bitMatrixToBitmap
import com.danmotive.qrscanner.ui.core.encodeBarcode
import com.danmotive.qrscanner.ui.core.generatableBarcodeFormats
import com.danmotive.qrscanner.ui.core.saveBarcodeToCache
import com.danmotive.qrscanner.ui.core.saveBarcodeToGallery
import com.google.zxing.BarcodeFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun GeneratorScreen(
    onHistoryClick: () -> Unit,
    onGenerated: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var text by rememberSaveable { mutableStateOf("") }
    var selectedFormat by rememberSaveable { mutableStateOf(BarcodeFormat.QR_CODE) }
    var formatMenuExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val errorGallery = stringResource(R.string.save_error)
    val savedGallery = stringResource(R.string.save_success)
    val shareTitle = stringResource(R.string.share_via)
    val historyTitle = stringResource(R.string.history_title)
    val invalidBarcodeMessage = stringResource(R.string.barcode_invalid_input)
    val (width, height) = when (selectedFormat) {
        BarcodeFormat.QR_CODE,
        BarcodeFormat.DATA_MATRIX,
        BarcodeFormat.AZTEC -> 512 to 512

        BarcodeFormat.PDF_417 -> 768 to 384
        else -> 1024 to 320
    }
    var barcodeBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var generatedKey by remember { mutableStateOf<Pair<String, BarcodeFormat>?>(null) }
    LaunchedEffect(text, selectedFormat) {
        val key = text to selectedFormat
        delay(120)
        val result = withContext(Dispatchers.Default) {
            encodeBarcode(key.first, key.second, width, height)?.let(::bitMatrixToBitmap)
        }
        generatedKey = key
        barcodeBitmap = result
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onHistoryClick) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(historyTitle)
            }
            Box {
                TextButton(onClick = { formatMenuExpanded = true }) {
                    Text(stringResource(selectedFormat.labelResource()))
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
                        // Выпадающее меню с выбором типа кода
                DropdownMenu(
                    expanded = formatMenuExpanded,
                    onDismissRequest = { formatMenuExpanded = false }
                ) {
                    generatableBarcodeFormats.forEach { format ->
                        DropdownMenuItem(
                            modifier = Modifier.height(32.dp),
                            text = { Text(stringResource(format.labelResource())) },
                            trailingIcon = if (format == selectedFormat) {
                                { Icon(Icons.Default.Check, contentDescription = null) }
                            } else {
                                null
                            },
                            contentPadding = PaddingValues(
                                horizontal = 12.dp,
                                vertical = 0.dp
                            ),
                            onClick = {
                                selectedFormat = format
                                formatMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }
            // Текстовое поле
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(stringResource(R.string.generator_hint)) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        val currentBitmap = barcodeBitmap
        if (currentBitmap != null) {
            val isReady = generatedKey == (text to selectedFormat)
            val preview = remember(currentBitmap) { currentBitmap.asImageBitmap() }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(currentBitmap.width.toFloat() / currentBitmap.height),
                color = Color.White,
                shape = MaterialTheme.shapes.medium
            ) {
                Image(
                    bitmap = preview,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Кнопка сейва в галерею
                Button(
                    onClick = {
                        val uri = saveBarcodeToGallery(context, currentBitmap)
                        if (uri != null) onGenerated(text)
                        Toast.makeText(
                            context, if (uri != null) savedGallery else errorGallery, Toast.LENGTH_SHORT
                        ).show()
                    },
                    enabled = isReady,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(R.string.save))
                }
                // Кнопка поделиться
                FilledTonalButton(
                    onClick = {
                        val uri = saveBarcodeToCache(context, currentBitmap)
                        if (uri != null) {
                            onGenerated(text)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, shareTitle))
                        } else {
                            Toast.makeText(context, errorGallery, Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = isReady,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(R.string.share))
                }
            }
        } else if (text.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                Text(
                    text = stringResource(R.string.generator_placeholder_description),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                Text(
                    text = invalidBarcodeMessage,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@StringRes
private fun BarcodeFormat.labelResource(): Int = when (this) {
    BarcodeFormat.QR_CODE -> R.string.barcode_format_qr
    BarcodeFormat.DATA_MATRIX -> R.string.barcode_format_data_matrix
    BarcodeFormat.AZTEC -> R.string.barcode_format_aztec
    BarcodeFormat.PDF_417 -> R.string.barcode_format_pdf417
    BarcodeFormat.EAN_13 -> R.string.barcode_format_ean13
    BarcodeFormat.EAN_8 -> R.string.barcode_format_ean8
    BarcodeFormat.UPC_A -> R.string.barcode_format_upca
    BarcodeFormat.UPC_E -> R.string.barcode_format_upce
    BarcodeFormat.CODE_128 -> R.string.barcode_format_code128
    BarcodeFormat.CODE_39 -> R.string.barcode_format_code39
    BarcodeFormat.CODE_93 -> R.string.barcode_format_code93
    BarcodeFormat.ITF -> R.string.barcode_format_itf
    BarcodeFormat.CODABAR -> R.string.barcode_format_codabar
    else -> R.string.barcode_format_qr
}
