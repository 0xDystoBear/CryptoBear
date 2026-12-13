package com.dystobear.cryptobear.tools

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import android.view.TextureView
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dystobear.cryptobear.BearFilePickerDialog
import com.dystobear.cryptobear.i18n.BearStrings
import com.dystobear.cryptobear.queryFileName
import com.dystobear.cryptobear.saveToDownloads
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader

@Composable
fun KeysScreen(colors: ColorScheme) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var keysList by remember { mutableStateOf(BearKeyManager.loadKeys(context)) }
    var newKeyName by remember { mutableStateOf("") }
    var importInput by remember { mutableStateOf("") }
    var showThirdPartyTab by remember { mutableStateOf(false) }
    var showImportPicker by remember { mutableStateOf(false) }
    var showInlineQrScanner by remember { mutableStateOf(false) }
    var waitingForCameraPerm by remember { mutableStateOf(false) }
    var qrKeyToShow by remember { mutableStateOf<CbearKeyItem?>(null) }
    var keyToDelete by remember { mutableStateOf<CbearKeyItem?>(null) }

    fun importRawPayload(raw: String, clearField: Boolean = false) {
        val parsed = BearKeyManager.parseImportedPayload(raw)
        if (parsed != null) {
            val item = CbearKeyItem(
                id = "k_${System.nanoTime()}",
                name = parsed.first,
                keyCode = parsed.second,
                createdLocally = false,
                isMine = false
            )
            keysList = BearKeyManager.addKey(context, item)
            if (clearField) importInput = ""
            showThirdPartyTab = true
            Toast.makeText(context, "${BearStrings.tr("keys_toast_imported")}: ${parsed.first}", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, BearStrings.tr("keys_err_not_kbear"), Toast.LENGTH_LONG).show()
        }
    }

    fun requestCameraPermissionSafe() {
        val activity = context as? Activity
        if (activity != null) {
            waitingForCameraPerm = true
            ActivityCompat.requestPermissions(activity, arrayOf(Manifest.permission.CAMERA), 1001)
        } else {
            Toast.makeText(context, BearStrings.tr("keys_err_camera_perm"), Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(lifecycleOwner, waitingForCameraPerm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && waitingForCameraPerm) {
                waitingForCameraPerm = false
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                if (granted) showInlineQrScanner = true
                else Toast.makeText(context, BearStrings.tr("keys_err_camera_perm"), Toast.LENGTH_SHORT).show()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = BearStrings.tr("desc_keys_sub"),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            color = colors.onSurface.copy(alpha = 0.8f)
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(BearStrings.tr("keys_gen_title"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = colors.primary)
                OutlinedTextField(
                    value = newKeyName,
                    onValueChange = { newKeyName = it },
                    label = { Text(BearStrings.tr("keys_name_label"), fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val generated = BearKeyManager.generateNewKey(newKeyName)
                        keysList = BearKeyManager.addKey(context, generated)
                        newKeyName = ""
                        Toast.makeText(context, BearStrings.tr("keys_toast_created"), Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Icon(Icons.Default.VpnKey, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(BearStrings.tr("btn_create_key"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(BearStrings.tr("keys_import_title"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = colors.primary)
                OutlinedTextField(
                    value = importInput,
                    onValueChange = { importInput = it },
                    label = { Text(BearStrings.tr("keys_import_hint"), fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { importRawPayload(importInput, clearField = true) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(BearStrings.tr("btn_import_key"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showImportPicker = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(BearStrings.tr("btn_import_file_kbear"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                            if (granted) showInlineQrScanner = true
                            else requestCameraPermissionSafe()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(BearStrings.tr("btn_import_qr"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
            shape = RoundedCornerShape(8.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showThirdPartyTab = false },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (!showThirdPartyTab) colors.primary else colors.outline.copy(alpha = 0.4f))
                    ) {
                        Text(BearStrings.tr("auth_mykeys_mine"), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { showThirdPartyTab = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (showThirdPartyTab) colors.primary else colors.outline.copy(alpha = 0.4f))
                    ) {
                        Text(BearStrings.tr("auth_mykeys_third"), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                }

                val filtered = keysList.filter { it.isMine == !showThirdPartyTab }
                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 95.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = BearStrings.tr("auth_mykeys_empty"),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            color = colors.onSurface.copy(alpha = 0.55f)
                        )
                    }
                } else {
                    filtered.forEach { keyItem ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = colors.surfaceVariant,
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(keyItem.name, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.onSurface)
                                    Text(
                                        text = "${keyItem.keyCode.take(14)}...",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = colors.primary
                                    )
                                }
                                IconButton(onClick = { qrKeyToShow = keyItem }) {
                                    Icon(Icons.Default.QrCode2, contentDescription = null, tint = colors.primary)
                                }
                                IconButton(onClick = {
                                    val safeFileName = keyItem.name.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifEmpty { "key" }
                                    saveToDownloads(context, "$safeFileName.kbear", keyItem.toExportPayload().toByteArray(Charsets.UTF_8))
                                    Toast.makeText(context, "${BearStrings.tr("keys_toast_exported")}: $safeFileName.kbear", Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Default.SaveAlt, contentDescription = null, tint = colors.primary)
                                }
                                IconButton(onClick = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("CryptoBear Key", keyItem.toExportPayload()))
                                    Toast.makeText(context, BearStrings.tr("keys_toast_copied"), Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = colors.primary)
                                }
                                IconButton(onClick = { keyToDelete = keyItem }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = colors.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showImportPicker) {
        BearFilePickerDialog(colors = colors, onDismiss = { showImportPicker = false }) { uri ->
            val fileName = queryFileName(context, uri).lowercase()
            if (fileName.endsWith(".png") || fileName.endsWith(".jpg") || fileName.endsWith(".jpeg") || fileName.endsWith(".webp")) {
                val decoded = decodeQrFromUri(context, uri)
                if (decoded != null) importRawPayload(decoded)
                else Toast.makeText(context, BearStrings.tr("keys_err_qr_invalid"), Toast.LENGTH_LONG).show()
            } else if (fileName.endsWith(".kbear")) {
                val rawText = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
                importRawPayload(rawText)
            } else {
                Toast.makeText(context, BearStrings.tr("keys_err_not_kbear"), Toast.LENGTH_LONG).show()
            }
        }
    }

    qrKeyToShow?.let { item ->
        val bmp = remember(item.keyCode) { BearKeyManager.generateQrBitmap(item.toExportPayload()) }
        AlertDialog(
            onDismissRequest = { qrKeyToShow = null },
            title = { Text(item.name, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    bmp?.let {
                        Image(bitmap = it.asImageBitmap(), contentDescription = null, modifier = Modifier.size(220.dp))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { qrKeyToShow = null }) {
                    Text(BearStrings.tr("btn_close"), fontFamily = FontFamily.Monospace)
                }
            }
        )
    }

    keyToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { keyToDelete = null },
            title = { Text(BearStrings.tr("confirm_title"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            text = { Text("${BearStrings.tr("keys_confirm_delete")} (${item.name})", fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
            confirmButton = {
                Button(onClick = {
                    keysList = BearKeyManager.deleteKey(context, item.id)
                    keyToDelete = null
                }) { Text(BearStrings.tr("btn_confirm"), fontFamily = FontFamily.Monospace) }
            },
            dismissButton = {
                TextButton(onClick = { keyToDelete = null }) { Text(BearStrings.tr("btn_cancel"), fontFamily = FontFamily.Monospace) }
            }
        )
    }

    if (showInlineQrScanner) {
        BearInlineQrScannerDialog(
            colors = colors,
            onDismiss = { showInlineQrScanner = false },
            onQrDetected = { decoded ->
                showInlineQrScanner = false
                importRawPayload(decoded)
            }
        )
    }
}
@SuppressLint("MissingPermission")
@Composable
private fun BearInlineQrScannerDialog(
    colors: ColorScheme,
    onDismiss: () -> Unit,
    onQrDetected: (String) -> Unit
) {
    val context = LocalContext.current
    var alreadyDetected by remember { mutableStateOf(false) }
    var lastScanMs by remember { mutableLongStateOf(0L) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.primary)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = BearStrings.tr("btn_import_qr"),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = colors.primary
                )

                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    factory = { ctx ->
                        val tv = TextureView(ctx)
                        var cameraDevice: CameraDevice? = null
                        var captureSession: CameraCaptureSession? = null
                        val bgThread = HandlerThread("QrCamThread").apply { start() }
                        val bgHandler = Handler(bgThread.looper)

                        tv.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                                try {
                                    val manager = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                                    val camId = manager.cameraIdList.firstOrNull { id ->
                                        val chars = manager.getCameraCharacteristics(id)
                                        chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                                    } ?: manager.cameraIdList.firstOrNull() ?: return

                                    st.setDefaultBufferSize(640, 480)
                                    val previewSurface = Surface(st)

                                    manager.openCamera(camId, object : CameraDevice.StateCallback() {
                                        override fun onOpened(cam: CameraDevice) {
                                            cameraDevice = cam
                                            try {
                                                val req = cam.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                                    addTarget(previewSurface)
                                                }
                                                @Suppress("DEPRECATION")
                                                cam.createCaptureSession(listOf(previewSurface), object : CameraCaptureSession.StateCallback() {
                                                    override fun onConfigured(session: CameraCaptureSession) {
                                                        captureSession = session
                                                        runCatching { session.setRepeatingRequest(req.build(), null, bgHandler) }
                                                    }
                                                    override fun onConfigureFailed(session: CameraCaptureSession) {}
                                                }, bgHandler)
                                            } catch (e: Exception) {
                                                tv.post {
                                                    Toast.makeText(context, "Camera error: ${e.message}", Toast.LENGTH_LONG).show()
                                                    onDismiss()
                                                }
                                            }
                                        }
                                        override fun onDisconnected(cam: CameraDevice) {
                                            runCatching { cam.close() }
                                        }
                                        override fun onError(cam: CameraDevice, error: Int) {
                                            runCatching { cam.close() }
                                            tv.post {
                                                Toast.makeText(context, "Camera error ($error)", Toast.LENGTH_LONG).show()
                                                onDismiss()
                                            }
                                        }
                                    }, bgHandler)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "QR init error: ${e.message}", Toast.LENGTH_LONG).show()
                                    onDismiss()
                                }
                            }

                            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}

                            override fun onSurfaceTextureUpdated(st: SurfaceTexture) {
                                if (alreadyDetected) return
                                val now = System.currentTimeMillis()
                                if (now - lastScanMs < 450L) return
                                lastScanMs = now

                                runCatching {
                                    val frame = tv.getBitmap(320, 240) ?: return
                                    val decoded = decodeQrFromBitmap(frame)
                                    frame.recycle()
                                    if (!decoded.isNullOrBlank()) {
                                        alreadyDetected = true
                                        onQrDetected(decoded)
                                    }
                                }
                            }

                            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                runCatching { captureSession?.close() }
                                runCatching { cameraDevice?.close() }
                                runCatching { bgThread.quitSafely() }
                                return true
                            }
                        }
                        tv
                    }
                )

                TextButton(onClick = onDismiss) {
                    Text(BearStrings.tr("btn_cancel"), fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

private fun decodeQrFromUri(context: Context, uri: Uri): String? {
    return try {
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        decodeQrFromBitmap(bmp).also { bmp.recycle() }
    } catch (_: Exception) {
        null
    }
}

private fun decodeQrFromBitmap(rawBmp: Bitmap): String? {
    return try {
        val softBmp = if (rawBmp.config != Bitmap.Config.ARGB_8888) {
            rawBmp.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            rawBmp
        }
        val w = softBmp.width
        val h = softBmp.height
        val pixels = IntArray(w * h)
        softBmp.getPixels(pixels, 0, w, 0, 0, w, h)
        if (softBmp !== rawBmp) softBmp.recycle()

        val source = RGBLuminanceSource(w, h, pixels)
        val hints = mapOf(DecodeHintType.TRY_HARDER to true)
        runCatching {
            QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source)), hints).text
        }.getOrElse {
            QRCodeReader().decode(BinaryBitmap(GlobalHistogramBinarizer(source)), hints).text
        }
    } catch (_: Exception) {
        null
    }
}
