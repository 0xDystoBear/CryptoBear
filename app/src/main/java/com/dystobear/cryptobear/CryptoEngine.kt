package com.dystobear.cryptobear

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

enum class BearCipherAlgo(val id: Byte, val label: String, val description: String) {
    AES_GCM(
        0x01,
        "AES-256-GCM (Estándar AEAD)",
        "Cifrado por bloques de 256 bits en modo Galois/Counter con etiqueta de autenticación GMAC de 128 bits. Acelerado por hardware ARMv8-CE, inmune a manipulación de texto cifrado (chosen-ciphertext)."
    ),
    CHACHA20(
        0x02,
        "ChaCha20-Poly1305 (RFC 8439)",
        "Cifrado de flujo ARX (Add-Rotate-XOR) de 256 bits con 20 rondas combinado con autenticador MAC Poly1305 de 128 bits. Rendimiento constante sin tablas de búsqueda, inmune a ataques de canal lateral por caché."
    ),
    AES_CTR_HMAC(
        0x03,
        "AES-256-CTR + HMAC-SHA512",
        "Esquema Encrypt-then-MAC con claves independientes de 256 + 512 bits: cifrado de flujo determinista AES-CTR de 256 bits autenticado mediante firma HMAC-SHA512 en tiempo constante contra falsificación."
    ),
    AES_CBC_HMAC(
        0x04,
        "AES-256-CBC + HMAC-SHA256",
        "Encadenamiento de bloques Cipher Block Chaining (PKCS#7) de 256 bits protegido bajo paradigma Encrypt-then-MAC con HMAC-SHA256 para evitar ataques Padding Oracle y garantizar integridad estricta."
    ),
    CASCADE(
        0x05,
        "Doble Cascada (AES-256-GCM + ChaCha20)",
        "Cifrado híbrido secuencial en dos capas independientes (512 bits derivados vía PBKDF2-SHA512): primera capa AES-256-GCM y segunda capa ChaCha20-Poly1305. Si un primitivo cae, el segundo mantiene la confidencialidad."
    ),
    TRIPLE_CASCADE(
        0x06,
        "Triple Cascada (CTR-HMAC + ChaCha20 + GCM)",
        "Blindaje multicapa de 1024 bits derivados: capa 1 AES-256-CTR-HMAC512, capa 2 ChaCha20-Poly1305 y capa 3 AES-256-GCM con subclaves ortogonales por etapa, inspirado en cadenas multi-algoritmo de grado forense."
    ),
    CUSTOM(
        0x07,
        "Esquema Personalizado",
        "Cadena criptográfica definida por el usuario con KDF, número de iteraciones y secuencia de primitivas propia."
    )
}

data class CustomCipherScheme(
    val name: String,
    val useSha512Kdf: Boolean = true,
    val iterations: Int = 300_000,
    val layers: List<BearCipherAlgo> = listOf(BearCipherAlgo.AES_GCM, BearCipherAlgo.CHACHA20)
) {
    fun encodeMask(): Byte {
        var mask = if (useSha512Kdf) 0x80 else 0x00
        val iterCode = when {
            iterations >= 600_000 -> 2
            iterations >= 300_000 -> 1
            else -> 0
        }
        mask = mask or (iterCode shl 5)
        if (layers.contains(BearCipherAlgo.AES_GCM)) mask = mask or 0x01
        if (layers.contains(BearCipherAlgo.CHACHA20)) mask = mask or 0x02
        if (layers.contains(BearCipherAlgo.AES_CTR_HMAC)) mask = mask or 0x04
        if (layers.contains(BearCipherAlgo.AES_CBC_HMAC)) mask = mask or 0x08
        return mask.toByte()
    }

    companion object {
        fun fromMask(maskByte: Byte): CustomCipherScheme {
            val m = maskByte.toInt() and 0xFF
            val sha512 = (m and 0x80) != 0
            val iters = when ((m shr 5) and 0x03) {
                2 -> 600_000
                1 -> 300_000
                else -> 150_000
            }
            val list = mutableListOf<BearCipherAlgo>()
            if ((m and 0x01) != 0) list.add(BearCipherAlgo.AES_GCM)
            if ((m and 0x02) != 0) list.add(BearCipherAlgo.CHACHA20)
            if ((m and 0x04) != 0) list.add(BearCipherAlgo.AES_CTR_HMAC)
            if ((m and 0x08) != 0) list.add(BearCipherAlgo.AES_CBC_HMAC)
            if (list.isEmpty()) list.add(BearCipherAlgo.AES_GCM)
            return CustomCipherScheme("Personalizado", sha512, iters, list)
        }
    }
}
object CryptoEngine {
    private const val KEYSTORE_ALIAS = "CryptoBear_Biometric_MasterKey"
    private val MAGIC_HEADER = byteArrayOf(0x43, 0x42, 0x45, 0x41) // "CBEA"

    var activeAlgorithm: BearCipherAlgo = BearCipherAlgo.AES_GCM
    var customScheme: CustomCipherScheme? = null
    var pbkdf2Iterations: Int = 150_000

    private fun deriveKey(
        password: String,
        salt: ByteArray,
        keyLengthBits: Int = 256,
        useSha512: Boolean = true,
        iterations: Int = pbkdf2Iterations
    ): ByteArray {
        val algoName = if (useSha512) "PBKDF2WithHmacSHA512" else "PBKDF2WithHmacSHA256"
        val factory = SecretKeyFactory.getInstance(algoName)
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, keyLengthBits)
        return factory.generateSecret(spec).encoded
    }

    fun encryptWithUsbKey(plainData: ByteArray, usbKeyBytes: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA512")
        mac.init(SecretKeySpec("CryptoBear-USB-Key-Salt".toByteArray(), "HmacSHA512"))
        val derivedHex = mac.doFinal(usbKeyBytes).joinToString("") { "%02x".format(it) }
        return encryptWithPassword(plainData, derivedHex)
    }

    fun decryptWithUsbKey(encryptedPackage: ByteArray, usbKeyBytes: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA512")
        mac.init(SecretKeySpec("CryptoBear-USB-Key-Salt".toByteArray(), "HmacSHA512"))
        val derivedHex = mac.doFinal(usbKeyBytes).joinToString("") { "%02x".format(it) }
        return decryptWithPassword(encryptedPackage, derivedHex)
    }

    private fun encryptSingleLayer(data: ByteArray, keyMaterial: ByteArray, iv12: ByteArray, layer: BearCipherAlgo): ByteArray {
        return when (layer) {
            BearCipherAlgo.AES_GCM -> {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyMaterial.copyOfRange(0, 32), "AES"), GCMParameterSpec(128, iv12))
                cipher.doFinal(data)
            }
            BearCipherAlgo.CHACHA20 -> {
                val cipher = Cipher.getInstance("ChaCha20-Poly1305")
                cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyMaterial.copyOfRange(0, 32), "ChaCha20"), IvParameterSpec(iv12))
                cipher.doFinal(data)
            }
            BearCipherAlgo.AES_CTR_HMAC -> {
                val iv16 = iv12 + byteArrayOf(0x00, 0x00, 0x00, 0x01)
                val cipher = Cipher.getInstance("AES/CTR/NoPadding")
                cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyMaterial.copyOfRange(0, 32), "AES"), IvParameterSpec(iv16))
                val ct = cipher.doFinal(data)
                val mac = Mac.getInstance("HmacSHA512")
                mac.init(SecretKeySpec(keyMaterial.copyOfRange(32, 64), "HmacSHA512"))
                val tag = mac.doFinal(iv16 + ct)
                tag + ct
            }
            BearCipherAlgo.AES_CBC_HMAC -> {
                val iv16 = iv12 + byteArrayOf(0x00, 0x00, 0x00, 0x02)
                val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
                cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyMaterial.copyOfRange(0, 32), "AES"), IvParameterSpec(iv16))
                val ct = cipher.doFinal(data)
                val mac = Mac.getInstance("HmacSHA256")
                mac.init(SecretKeySpec(keyMaterial.copyOfRange(32, 64), "HmacSHA256"))
                val tag = mac.doFinal(iv16 + ct)
                tag + ct
            }
            else -> data
        }
    }
    private fun decryptSingleLayer(data: ByteArray, keyMaterial: ByteArray, iv12: ByteArray, layer: BearCipherAlgo): ByteArray {
        return when (layer) {
            BearCipherAlgo.AES_GCM -> {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyMaterial.copyOfRange(0, 32), "AES"), GCMParameterSpec(128, iv12))
                cipher.doFinal(data)
            }
            BearCipherAlgo.CHACHA20 -> {
                val cipher = Cipher.getInstance("ChaCha20-Poly1305")
                cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyMaterial.copyOfRange(0, 32), "ChaCha20"), IvParameterSpec(iv12))
                cipher.doFinal(data)
            }
            BearCipherAlgo.AES_CTR_HMAC -> {
                require(data.size > 64) { "Paquete CTR-HMAC corrupto." }
                val tag = data.copyOfRange(0, 64)
                val ct = data.copyOfRange(64, data.size)
                val iv16 = iv12 + byteArrayOf(0x00, 0x00, 0x00, 0x01)
                val mac = Mac.getInstance("HmacSHA512")
                mac.init(SecretKeySpec(keyMaterial.copyOfRange(32, 64), "HmacSHA512"))
                require(MessageDigest.isEqual(tag, mac.doFinal(iv16 + ct))) { "Firma HMAC-SHA512 inválida." }
                val cipher = Cipher.getInstance("AES/CTR/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyMaterial.copyOfRange(0, 32), "AES"), IvParameterSpec(iv16))
                cipher.doFinal(ct)
            }
            BearCipherAlgo.AES_CBC_HMAC -> {
                require(data.size > 32) { "Paquete CBC-HMAC corrupto." }
                val tag = data.copyOfRange(0, 32)
                val ct = data.copyOfRange(32, data.size)
                val iv16 = iv12 + byteArrayOf(0x00, 0x00, 0x00, 0x02)
                val mac = Mac.getInstance("HmacSHA256")
                mac.init(SecretKeySpec(keyMaterial.copyOfRange(32, 64), "HmacSHA256"))
                require(MessageDigest.isEqual(tag, mac.doFinal(iv16 + ct))) { "Firma HMAC-SHA256 inválida." }
                val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
                cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyMaterial.copyOfRange(0, 32), "AES"), IvParameterSpec(iv16))
                cipher.doFinal(ct)
            }
            else -> data
        }
    }

    fun encryptWithPassword(plainData: ByteArray, password: String, algo: BearCipherAlgo = activeAlgorithm): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(16).apply { random.nextBytes(this) }
        val iv = ByteArray(12).apply { random.nextBytes(this) }

        val scheme = if (algo == BearCipherAlgo.CUSTOM) {
            customScheme ?: CustomCipherScheme("Personalizado")
        } else null

        val layers = when (algo) {
            BearCipherAlgo.CASCADE -> listOf(BearCipherAlgo.AES_GCM, BearCipherAlgo.CHACHA20)
            BearCipherAlgo.TRIPLE_CASCADE -> listOf(BearCipherAlgo.AES_CTR_HMAC, BearCipherAlgo.CHACHA20, BearCipherAlgo.AES_GCM)
            BearCipherAlgo.CUSTOM -> scheme!!.layers
            else -> listOf(algo)
        }

        val useSha512 = scheme?.useSha512Kdf ?: true
        val iters = scheme?.iterations ?: pbkdf2Iterations
        val master = deriveKey(password, salt, layers.size * 512, useSha512, iters)

        var buffer = plainData
        layers.forEachIndexed { idx, layer ->
            val subKey = master.copyOfRange(idx * 64, (idx + 1) * 64)
            buffer = encryptSingleLayer(buffer, subKey, iv, layer)
        }

        val maskByte = scheme?.encodeMask() ?: 0x00.toByte()
        return MAGIC_HEADER + byteArrayOf(algo.id, maskByte) + salt + iv + buffer
    }

    fun decryptWithPassword(encryptedPackage: ByteArray, password: String): ByteArray {
        require(encryptedPackage.size > 34) { "Archivo dañado o demasiado corto." }
        val header = encryptedPackage.copyOfRange(0, 4)
        require(header.contentEquals(MAGIC_HEADER)) { "Formato no reconocido por CryptoBear." }

        val algoId = encryptedPackage[4]
        val maskByte = encryptedPackage[5]
        val algo = BearCipherAlgo.entries.find { it.id == algoId }
            ?: throw IllegalArgumentException("Algoritmo desconocido en la cabecera.")

        val salt = encryptedPackage.copyOfRange(6, 22)
        val iv = encryptedPackage.copyOfRange(22, 34)
        val cipherBytes = encryptedPackage.copyOfRange(34, encryptedPackage.size)

        val scheme = if (algo == BearCipherAlgo.CUSTOM) CustomCipherScheme.fromMask(maskByte) else null
        val layers = when (algo) {
            BearCipherAlgo.CASCADE -> listOf(BearCipherAlgo.AES_GCM, BearCipherAlgo.CHACHA20)
            BearCipherAlgo.TRIPLE_CASCADE -> listOf(BearCipherAlgo.AES_CTR_HMAC, BearCipherAlgo.CHACHA20, BearCipherAlgo.AES_GCM)
            BearCipherAlgo.CUSTOM -> scheme!!.layers
            else -> listOf(algo)
        }

        val useSha512 = scheme?.useSha512Kdf ?: true
        val iters = scheme?.iterations ?: pbkdf2Iterations
        val master = deriveKey(password, salt, layers.size * 512, useSha512, iters)

        var buffer = cipherBytes
        for (idx in layers.indices.reversed()) {
            val subKey = master.copyOfRange(idx * 64, (idx + 1) * 64)
            buffer = decryptSingleLayer(buffer, subKey, iv, layers[idx])
        }
        return buffer
    }

    private fun getOrCreateBiometricKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        keyStore.getKey(KEYSTORE_ALIAS, null)?.let { return it as SecretKey }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun authenticateAndRunBiometric(
        activity: FragmentActivity,
        title: String,
        isEncrypt: Boolean,
        inputData: ByteArray,
        onSuccess: (ByteArray) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            val secretKey = getOrCreateBiometricKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val payload: ByteArray
            val iv: ByteArray

            if (isEncrypt) {
                cipher.init(Cipher.ENCRYPT_MODE, secretKey)
                iv = cipher.iv
                payload = inputData
            } else {
                require(inputData.size > 17 && inputData[4] == 0x10.toByte()) { "Este archivo no fue cifrado con biometría." }
                iv = inputData.copyOfRange(5, 17)
                payload = inputData.copyOfRange(17, inputData.size)
                cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
            }

            val executor = ContextCompat.getMainExecutor(activity)
            val prompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    try {
                        val authedCipher = result.cryptoObject?.cipher ?: cipher
                        val processed = authedCipher.doFinal(payload)
                        val finalOut = if (isEncrypt) {
                            MAGIC_HEADER + byteArrayOf(0x10) + iv + processed
                        } else {
                            processed
                        }
                        onSuccess(finalOut)
                    } catch (e: Exception) {
                        onError("Error criptográfico tras autenticación: ${e.message}")
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onError(errString.toString())
                }
            })

            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle("Verifica tu identidad para desbloquear la clave")
                .setNegativeButtonText("Cancelar")
                .build()

            prompt.authenticate(info, BiometricPrompt.CryptoObject(cipher))
        } catch (e: Exception) {
            onError("Biometría no disponible o sin configurar en el dispositivo: ${e.message}")
        }
    }
}
