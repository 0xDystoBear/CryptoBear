package com.dystobear.cryptobear

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.exifinterface.media.ExifInterface
import androidx.fragment.app.FragmentActivity
import com.dystobear.cryptobear.i18n.BearStrings
import com.dystobear.cryptobear.tools.CbearKeyItem
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

object BearAuthHelper {
    fun encrypt(
        context: Context,
        method: BearAuthMethod,
        plainData: ByteArray,
        password: String,
        usbKeyBytes: ByteArray?,
        cbearKey: CbearKeyItem?,
        algo: BearCipherAlgo,
        onSuccess: (ByteArray) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            when (method) {
                BearAuthMethod.PASSWORD -> {
                    require(password.isNotEmpty()) { BearStrings.tr("err_enter_pass") }
                    onSuccess(CryptoEngine.encryptWithPassword(plainData, password, algo))
                }
                BearAuthMethod.USB_KEY -> {
                    require(usbKeyBytes != null && usbKeyBytes.isNotEmpty()) { BearStrings.tr("err_load_usb") }
                    onSuccess(CryptoEngine.encryptWithUsbKey(plainData, usbKeyBytes))
                }
                BearAuthMethod.MY_KEYS -> {
                    require(cbearKey != null) { BearStrings.tr("err_select_key") }
                    onSuccess(CryptoEngine.encryptWithUsbKey(plainData, cbearKey.rawKeyBytes()))
                }
                BearAuthMethod.BIOMETRIC -> {
                    val act = context as? FragmentActivity ?: throw IllegalStateException(BearStrings.tr("err_bio_unsupported"))
                    CryptoEngine.authenticateAndRunBiometric(
                        activity = act,
                        title = "CryptoBear",
                        isEncrypt = true,
                        inputData = plainData,
                        onSuccess = onSuccess,
                        onError = onError
                    )
                }
            }
        } catch (e: Exception) {
            onError(e.message ?: BearStrings.tr("err_encrypt_generic"))
        }
    }

    fun decrypt(
        context: Context,
        method: BearAuthMethod,
        cipherData: ByteArray,
        password: String,
        usbKeyBytes: ByteArray?,
        cbearKey: CbearKeyItem?,
        onSuccess: (ByteArray) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            when (method) {
                BearAuthMethod.PASSWORD -> {
                    require(password.isNotEmpty()) { BearStrings.tr("err_enter_pass") }
                    onSuccess(CryptoEngine.decryptWithPassword(cipherData, password))
                }
                BearAuthMethod.USB_KEY -> {
                    require(usbKeyBytes != null && usbKeyBytes.isNotEmpty()) { BearStrings.tr("err_load_usb") }
                    onSuccess(CryptoEngine.decryptWithUsbKey(cipherData, usbKeyBytes))
                }
                BearAuthMethod.MY_KEYS -> {
                    require(cbearKey != null) { BearStrings.tr("err_select_key") }
                    onSuccess(CryptoEngine.decryptWithUsbKey(cipherData, cbearKey.rawKeyBytes()))
                }
                BearAuthMethod.BIOMETRIC -> {
                    val act = context as? FragmentActivity ?: throw IllegalStateException(BearStrings.tr("err_bio_unsupported"))
                    CryptoEngine.authenticateAndRunBiometric(
                        activity = act,
                        title = "CryptoBear",
                        isEncrypt = false,
                        inputData = cipherData,
                        onSuccess = onSuccess,
                        onError = onError
                    )
                }
            }
        } catch (e: Exception) {
            onError(e.message ?: BearStrings.tr("err_decrypt_generic"))
        }
    }
}
object ExifSanitizer {
    fun inspectMetadata(bytes: ByteArray, fileName: String): List<Pair<String, String>> {
        val list = mutableListOf<Pair<String, String>>()
        list.add(BearStrings.tr("exif_lbl_file") to fileName)
        list.add(BearStrings.tr("exif_lbl_size") to "${bytes.size / 1024} KB")
        val lower = fileName.lowercase()

        when {
            lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".m4v") || lower.endsWith(".3gp") -> {
                inspectIsoBmffMetadata(bytes, list)
            }
            lower.endsWith(".mkv") || lower.endsWith(".webm") -> {
                inspectMkvMetadata(bytes, list)
            }
            else -> {
                try {
                    val exif = ExifInterface(ByteArrayInputStream(bytes))
                    val tags = listOf(
                        ExifInterface.TAG_MAKE to BearStrings.tr("exif_lbl_make"),
                        ExifInterface.TAG_MODEL to BearStrings.tr("exif_lbl_model"),
                        ExifInterface.TAG_DATETIME to BearStrings.tr("exif_lbl_datetime"),
                        ExifInterface.TAG_DATETIME_ORIGINAL to BearStrings.tr("exif_lbl_datetime"),
                        ExifInterface.TAG_GPS_LATITUDE to BearStrings.tr("exif_lbl_gps_lat"),
                        ExifInterface.TAG_GPS_LONGITUDE to BearStrings.tr("exif_lbl_gps_lon"),
                        ExifInterface.TAG_GPS_ALTITUDE to "GPS Altitud",
                        ExifInterface.TAG_SOFTWARE to BearStrings.tr("exif_lbl_software"),
                        ExifInterface.TAG_ARTIST to "Autor / Artista",
                        ExifInterface.TAG_COPYRIGHT to "Copyright"
                    )
                    tags.forEach { (tag, label) ->
                        val v = exif.getAttribute(tag)
                        if (!v.isNullOrBlank() && list.none { it.first == label && it.second == v }) {
                            list.add(label to v)
                        }
                    }
                } catch (_: Exception) {}
            }
        }

        if (list.size == 2) list.add(BearStrings.tr("exif_lbl_meta") to BearStrings.tr("exif_val_none"))
        return list
    }

    fun stripAllMetadata(bytes: ByteArray, fileName: String): ByteArray {
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp") -> {
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return bytes
                val out = ByteArrayOutputStream()
                val fmt = when {
                    lower.endsWith(".png") -> Bitmap.CompressFormat.PNG
                    lower.endsWith(".webp") -> @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
                    else -> Bitmap.CompressFormat.JPEG
                }
                bmp.compress(fmt, 96, out)
                out.toByteArray()
            }
            lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".m4v") || lower.endsWith(".3gp") -> {
                stripIsoBmffBoxes(bytes)
            }
            lower.endsWith(".mkv") || lower.endsWith(".webm") -> {
                stripMkvTags(bytes)
            }
            else -> bytes
        }
    }

    private fun inspectIsoBmffMetadata(data: ByteArray, out: MutableList<Pair<String, String>>) {
        val ascii = String(data, Charsets.ISO_8859_1)
        val gpsMatch = Regex("""([+-]\d+\.\d+[+-]\d+\.\d+(?:[+-]\d+\.\d+)?)""").find(ascii)
        if (gpsMatch != null) {
            out.add(BearStrings.tr("exif_lbl_gps_lat") + " / " + BearStrings.tr("exif_lbl_gps_lon") to gpsMatch.value)
        }
        val metaAtoms = listOf("©nam", "©ART", "©day", "©too", "©mak", "©mod", "©swr", "udta", "meta", "XMP_")
        val foundAtoms = metaAtoms.filter { ascii.contains(it) }
        if (foundAtoms.isNotEmpty()) {
            out.add(BearStrings.tr("exif_lbl_meta") to "Contenedor MP4/MOV (${foundAtoms.joinToString(", ")})")
        }
    }

    private fun inspectMkvMetadata(data: ByteArray, out: MutableList<Pair<String, String>>) {
        val tagsMarker = byteArrayOf(0x12, 0x54, 0xC3.toByte(), 0x67)
        for (i in 0..data.size - 4) {
            if (data[i] == tagsMarker[0] && data[i + 1] == tagsMarker[1] &&
                data[i + 2] == tagsMarker[2] && data[i + 3] == tagsMarker[3]
            ) {
                out.add(BearStrings.tr("exif_lbl_meta") to "Bloque EBML Tags (MKV/WEBM)")
                break
            }
        }
    }

    private fun stripIsoBmffBoxes(data: ByteArray): ByteArray {
        val dropTypes = setOf("udta", "meta", "XMP_", "uuid")
        val out = ByteArrayOutputStream()
        var offset = 0
        while (offset + 8 <= data.size) {
            val boxSize = ((data[offset].toLong() and 0xFF) shl 24) or
                    ((data[offset + 1].toLong() and 0xFF) shl 16) or
                    ((data[offset + 2].toLong() and 0xFF) shl 8) or
                    (data[offset + 3].toLong() and 0xFF)
            val type = String(data, offset + 4, 4, Charsets.ISO_8859_1)
            if (boxSize < 8L || offset + boxSize > data.size) {
                out.write(data, offset, data.size - offset)
                break
            }
            val sizeInt = boxSize.toInt()
            if (type == "moov") {
                val cleanedMoov = stripMoovChildren(data, offset + 8, offset + sizeInt, dropTypes)
                val newSize = cleanedMoov.size + 8
                out.write((newSize shr 24) and 0xFF)
                out.write((newSize shr 16) and 0xFF)
                out.write((newSize shr 8) and 0xFF)
                out.write(newSize and 0xFF)
                out.write("moov".toByteArray(Charsets.ISO_8859_1))
                out.write(cleanedMoov)
            } else if (type !in dropTypes) {
                out.write(data, offset, sizeInt)
            }
            offset += sizeInt
        }
        return out.toByteArray()
    }

    private fun stripMoovChildren(data: ByteArray, start: Int, end: Int, dropTypes: Set<String>): ByteArray {
        val out = ByteArrayOutputStream()
        var offset = start
        while (offset + 8 <= end) {
            val boxSize = ((data[offset].toLong() and 0xFF) shl 24) or
                    ((data[offset + 1].toLong() and 0xFF) shl 16) or
                    ((data[offset + 2].toLong() and 0xFF) shl 8) or
                    (data[offset + 3].toLong() and 0xFF)
            val type = String(data, offset + 4, 4, Charsets.ISO_8859_1)
            if (boxSize < 8L || offset + boxSize > end) {
                out.write(data, offset, end - offset)
                break
            }
            val sizeInt = boxSize.toInt()
            if (type !in dropTypes) {
                out.write(data, offset, sizeInt)
            }
            offset += sizeInt
        }
        return out.toByteArray()
    }

    private fun stripMkvTags(data: ByteArray): ByteArray {
        val copy = data.copyOf()
        val tagsMarker = byteArrayOf(0x12, 0x54, 0xC3.toByte(), 0x67)
        var i = 0
        while (i + 8 < copy.size) {
            if (copy[i] == tagsMarker[0] && copy[i + 1] == tagsMarker[1] &&
                copy[i + 2] == tagsMarker[2] && copy[i + 3] == tagsMarker[3]
            ) {
                val firstByte = copy[i + 4].toInt() and 0xFF
                if (firstByte != 0) {
                    var lenBytes = 1
                    var mask = 0x80
                    while ((firstByte and mask) == 0 && lenBytes < 8) {
                        mask = mask shr 1
                        lenBytes++
                    }
                    if (i + 4 + lenBytes <= copy.size) {
                        var payloadSize = (firstByte and (mask - 1)).toLong()
                        for (b in 1 until lenBytes) {
                            payloadSize = (payloadSize shl 8) or (copy[i + 4 + b].toLong() and 0xFF)
                        }
                        val totalElement = 4 + lenBytes + payloadSize.toInt()
                        if (payloadSize > 0 && i + totalElement <= copy.size) {
                            // Reemplaza ID de Tags (4 bytes) por Void EBML (0xEC + 3 bytes Void) y rellena con ceros
                            copy[i] = 0xEC.toByte()
                            copy[i + 1] = 0x82.toByte()
                            copy[i + 2] = 0x00
                            copy[i + 3] = 0x00
                            for (z in (i + 4 + lenBytes) until (i + totalElement)) {
                                copy[z] = 0x00
                            }
                            i += totalElement
                            continue
                        }
                    }
                }
            }
            i++
        }
        return copy
    }
}


object BinaryScanner {
    fun scanEofPayload(bytes: ByteArray, fileName: String): Pair<String, ByteArray?> {
        val lower = fileName.lowercase()
        val eofOffset = when {
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") ->
                findLastMarker(bytes, byteArrayOf(0xFF.toByte(), 0xD9.toByte()))
            lower.endsWith(".png") ->
                findLastMarker(bytes, byteArrayOf(0x49, 0x45, 0x4E, 0x44, 0xAE.toByte(), 0x42, 0x60, 0x82.toByte()))
            lower.endsWith(".webp") || lower.endsWith(".wav") ->
                parseRiffEnd(bytes)
            lower.endsWith(".gif") ->
                findLastMarker(bytes, byteArrayOf(0x3B))
            lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".m4v") ->
                parseIsoBmffEnd(bytes)
            lower.endsWith(".mkv") || lower.endsWith(".webm") ->
                parseMkvEnd(bytes)
            lower.endsWith(".mp3") ->
                parseMp3End(bytes)
            lower.endsWith(".pdf") ->
                parsePdfEnd(bytes)
            else -> findStegoMagicOffset(bytes)
        }
        return if (eofOffset in 1 until bytes.size) {
            val extra = bytes.copyOfRange(eofOffset, bytes.size)
            BearStrings.tr("scanner_res_detected").replace("{bytes}", extra.size.toString()) to extra
        } else {
            BearStrings.tr("scanner_res_clean") to null
        }
    }

    private fun parseRiffEnd(data: ByteArray): Int {
        if (data.size < 12) return -1
        if (data[0] != 0x52.toByte() || data[1] != 0x49.toByte() || data[2] != 0x46.toByte() || data[3] != 0x46.toByte()) return -1
        val chunkSize = (data[4].toInt() and 0xFF) or
                ((data[5].toInt() and 0xFF) shl 8) or
                ((data[6].toInt() and 0xFF) shl 16) or
                ((data[7].toInt() and 0xFF) shl 24)
        val total = chunkSize + 8
        return if (total in 12..data.size) total else -1
    }

    private fun parseIsoBmffEnd(data: ByteArray): Int {
        var offset = 0L
        while (offset + 8 <= data.size) {
            val idx = offset.toInt()
            var boxSize = ((data[idx].toLong() and 0xFF) shl 24) or
                    ((data[idx + 1].toLong() and 0xFF) shl 16) or
                    ((data[idx + 2].toLong() and 0xFF) shl 8) or
                    (data[idx + 3].toLong() and 0xFF)
            val isAsciiType = (4..7).all { data[idx + it] in 0x20..0x7E }
            if (!isAsciiType) break
            if (boxSize == 1L && offset + 16 <= data.size) {
                boxSize = 0L
                for (b in 0..7) boxSize = (boxSize shl 8) or (data[idx + 8 + b].toLong() and 0xFF)
            }
            if (boxSize < 8L || offset + boxSize > data.size) break
            offset += boxSize
        }
        return if (offset in 8L..data.size.toLong()) offset.toInt() else -1
    }

    private fun parseMkvEnd(data: ByteArray): Int {
        if (data.size < 16) return -1
        if (data[0] != 0x1A.toByte() || data[1] != 0x45.toByte() || data[2] != 0xDF.toByte() || data[3] != 0xA3.toByte()) return -1
        val segMarker = byteArrayOf(0x18, 0x53, 0x80.toByte(), 0x67)
        for (i in 4 until minOf(data.size - 12, 256)) {
            if (data[i] == segMarker[0] && data[i + 1] == segMarker[1] && data[i + 2] == segMarker[2] && data[i + 3] == segMarker[3]) {
                val firstByte = data[i + 4].toInt() and 0xFF
                if (firstByte == 0) return -1
                var lenBytes = 1
                var mask = 0x80
                while ((firstByte and mask) == 0 && lenBytes < 8) {
                    mask = mask shr 1
                    lenBytes++
                }
                if (i + 4 + lenBytes > data.size) return -1
                var segSize = (firstByte and (mask - 1)).toLong()
                for (b in 1 until lenBytes) {
                    segSize = (segSize shl 8) or (data[i + 4 + b].toLong() and 0xFF)
                }
                val end = i + 4 + lenBytes + segSize
                return if (end in 16L..data.size.toLong()) end.toInt() else -1
            }
        }
        return -1
    }

    private fun parseMp3End(data: ByteArray): Int {
        if (data.size < 10) return -1
        var offset = 0
        if (data[0] == 0x49.toByte() && data[1] == 0x44.toByte() && data[2] == 0x33.toByte()) {
            val tagSize = ((data[6].toInt() and 0x7F) shl 21) or
                    ((data[7].toInt() and 0x7F) shl 14) or
                    ((data[8].toInt() and 0x7F) shl 7) or
                    (data[9].toInt() and 0x7F)
            offset = 10 + tagSize
        }
        val bitratesV1L3 = intArrayOf(0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 0)
        val bitratesV2L3 = intArrayOf(0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160, 0)
        val sampleRates = arrayOf(
            intArrayOf(11025, 12000, 8000),
            intArrayOf(0, 0, 0),
            intArrayOf(22050, 24000, 16000),
            intArrayOf(44100, 48000, 32000)
        )
        var framesFound = 0
        while (offset + 4 <= data.size) {
            val b0 = data[offset].toInt() and 0xFF
            val b1 = data[offset + 1].toInt() and 0xFF
            val b2 = data[offset + 2].toInt() and 0xFF
            if (b0 != 0xFF || (b1 and 0xE0) != 0xE0) break
            val ver = (b1 shr 3) and 0x03
            val layer = (b1 shr 1) and 0x03
            val brIdx = (b2 shr 4) and 0x0F
            val srIdx = (b2 shr 2) and 0x03
            val pad = (b2 shr 1) and 0x01
            if (ver == 1 || layer != 1 || brIdx == 0 || brIdx == 15 || srIdx == 3) break
            val bitrate = (if (ver == 3) bitratesV1L3[brIdx] else bitratesV2L3[brIdx]) * 1000
            val sampleRate = sampleRates[ver][srIdx]
            if (bitrate == 0 || sampleRate == 0) break
            val frameLen = ((if (ver == 3) 144 else 72) * bitrate / sampleRate) + pad
            if (frameLen < 4 || offset + frameLen > data.size) break
            offset += frameLen
            framesFound++
        }
        if (framesFound == 0) return -1
        if (offset + 128 <= data.size &&
            data[offset] == 0x54.toByte() && data[offset + 1] == 0x41.toByte() && data[offset + 2] == 0x47.toByte()
        ) {
            offset += 128
        }
        return offset
    }

    private fun parsePdfEnd(data: ByteArray): Int {
        val marker = "%%EOF".toByteArray(Charsets.US_ASCII)
        var end = findLastMarker(data, marker)
        if (end <= 0) return -1
        while (end < data.size && (data[end] == 0x0D.toByte() || data[end] == 0x0A.toByte())) {
            end++
        }
        return end
    }

    private fun findStegoMagicOffset(data: ByteArray): Int {
        val magic = "CBEAR_STEGO_V2".toByteArray(Charsets.UTF_8)
        for (i in 0..data.size - magic.size) {
            var match = true
            for (j in magic.indices) {
                if (data[i + j] != magic[j]) { match = false; break }
            }
            if (match) return i
        }
        return -1
    }

    private fun findLastMarker(data: ByteArray, marker: ByteArray): Int {
        for (i in data.size - marker.size downTo 0) {
            var match = true
            for (j in marker.indices) {
                if (data[i + j] != marker[j]) { match = false; break }
            }
            if (match) return i + marker.size
        }
        return -1
    }
}

object StegoEngine {
    private val STEGO_MAGIC = "CBEAR_STEGO_V2".toByteArray(Charsets.UTF_8)

    fun embedData(carrierBytes: ByteArray, secretPayload: ByteArray): ByteArray {
        val cleanCarrier = stripExistingStego(carrierBytes)
        val lenBytes = ByteBuffer.allocate(4).putInt(secretPayload.size).array()
        return cleanCarrier + STEGO_MAGIC + secretPayload + lenBytes + STEGO_MAGIC
    }

    fun extractData(carrierBytes: ByteArray): ByteArray {
        val magicLen = STEGO_MAGIC.size
        require(carrierBytes.size > magicLen * 2 + 4) { BearStrings.tr("stego_err_no_data") }
        val tailMagic = carrierBytes.copyOfRange(carrierBytes.size - magicLen, carrierBytes.size)
        require(tailMagic.contentEquals(STEGO_MAGIC)) { BearStrings.tr("stego_err_no_container") }

        val lenOffset = carrierBytes.size - magicLen - 4
        val payloadLen = ByteBuffer.wrap(carrierBytes, lenOffset, 4).int
        val payloadStart = lenOffset - payloadLen
        require(payloadStart >= magicLen) { BearStrings.tr("stego_err_corrupt") }

        val headMagic = carrierBytes.copyOfRange(payloadStart - magicLen, payloadStart)
        require(headMagic.contentEquals(STEGO_MAGIC)) { BearStrings.tr("stego_err_bad_header") }

        return carrierBytes.copyOfRange(payloadStart, lenOffset)
    }

    private fun stripExistingStego(bytes: ByteArray): ByteArray {
        val magicLen = STEGO_MAGIC.size
        if (bytes.size <= magicLen * 2 + 4) return bytes
        val tailMagic = bytes.copyOfRange(bytes.size - magicLen, bytes.size)
        if (!tailMagic.contentEquals(STEGO_MAGIC)) return bytes
        val lenOffset = bytes.size - magicLen - 4
        val payloadLen = ByteBuffer.wrap(bytes, lenOffset, 4).int
        val start = lenOffset - payloadLen - magicLen
        return if (start > 0) bytes.copyOfRange(0, start) else bytes
    }
}
