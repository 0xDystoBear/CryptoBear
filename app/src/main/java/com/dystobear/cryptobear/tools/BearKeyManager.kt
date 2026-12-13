package com.dystobear.cryptobear.tools

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import androidx.core.content.edit
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import androidx.core.graphics.createBitmap
import androidx.core.graphics.set

data class CbearKeyItem(
    val id: String,
    val name: String,
    val keyCode: String,
    val createdLocally: Boolean,
    val isMine: Boolean
) {
    fun rawKeyBytes(): ByteArray {
        val clean = keyCode.removePrefix("kbear1").removePrefix("cbear1")
        return try {
            Base64.decode(clean, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        } catch (_: Exception) {
            keyCode.toByteArray(Charsets.UTF_8)
        }
    }

    fun toExportPayload(): String {
        return JSONObject().apply {
            put("app", "CryptoBear")
            put("name", name)
            put("key", keyCode)
        }.toString()
    }
}

object BearKeyManager {
    private const val PREFS_NAME = "cryptobear_keys_vault"
    private const val KEY_LIST = "keys_json"

    fun generateNewKey(name: String): CbearKeyItem {
        val randomBytes = ByteArray(32)
        SecureRandom().nextBytes(randomBytes)
        val encoded = Base64.encodeToString(randomBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        return CbearKeyItem(
            id = "k_${System.nanoTime()}",
            name = name.trim().ifEmpty { "kbear_key" },
            keyCode = "kbear1$encoded",
            createdLocally = true,
            isMine = true
        )
    }

    fun parseImportedPayload(raw: String): Pair<String, String>? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return try {
            val obj = JSONObject(trimmed)
            val key = obj.optString("key", "")
            val name = obj.optString("name", "kbear_key")
            if ((key.startsWith("kbear1") || key.startsWith("cbear1")) && key.length >= 20) name to key else null
        } catch (_: Exception) {
            if ((trimmed.startsWith("kbear1") || trimmed.startsWith("cbear1")) && trimmed.length >= 20) {
                "kbear_key" to trimmed
            } else null
        }
    }
    fun loadKeys(context: Context): List<CbearKeyItem> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val jsonStr = prefs.getString(KEY_LIST, "[]") ?: "[]"
        val list = mutableListOf<CbearKeyItem>()
        try {
            val arr = JSONArray(jsonStr)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    CbearKeyItem(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        keyCode = o.getString("keyCode"),
                        createdLocally = o.optBoolean("createdLocally", false),
                        isMine = o.optBoolean("isMine", true)
                    )
                )
            }
        } catch (_: Exception) {}
        return list
    }

    private fun saveKeys(context: Context, list: List<CbearKeyItem>) {
        val arr = JSONArray()
        list.forEach { k ->
            arr.put(JSONObject().apply {
                put("id", k.id)
                put("name", k.name)
                put("keyCode", k.keyCode)
                put("createdLocally", k.createdLocally)
                put("isMine", k.isMine)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_LIST, arr.toString())
        }
    }

    fun addKey(context: Context, item: CbearKeyItem): List<CbearKeyItem> {
        val current = loadKeys(context).toMutableList()
        current.add(0, item)
        saveKeys(context, current)
        return current
    }

    fun deleteKey(context: Context, id: String): List<CbearKeyItem> {
        val updated = loadKeys(context).filterNot { it.id == id }
        saveKeys(context, updated)
        return updated
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        return try {
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
            val bmp = createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp[x, y] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            bmp
        } catch (_: Exception) {
            null
        }
    }
}
