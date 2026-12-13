# Privacy Policy — CryptoBear

**Last updated:** 2026  
**Developer:** 0xDystoBear  
**Contact:** `0xDystoBear@proton.me`

---

## ENG - English

**CryptoBear** is designed from the ground up to respect user privacy and operate **100% offline**.

### 1. Zero Data Collection & Zero Network Access
* **No Internet Permission:** The `android.permission.INTERNET` permission is explicitly omitted from `AndroidManifest.xml`. The application is technically incapable of transmitting or receiving data over the internet.
* **No Personal Data Collected:** CryptoBear does not collect, store, transmit, or share any personal information, usage analytics, crash reports, advertising identifiers, or telemetry.
* **No Third-Party SDKs with Tracking:** The application contains no analytics, advertising, or cloud synchronization libraries.

### 2. Local Processing & Device Permissions
All cryptographic operations, metadata sanitization, binary scanning, and file management occur exclusively on your device:
* **Storage Access (`MANAGE_EXTERNAL_STORAGE` / Media Permissions):** Used solely at the user's explicit request to inspect, sanitize EXIF metadata, scan EOF structures, encrypt/decrypt `.cbear` archives, and manage files inside the local Encrypted Vault.
* **Camera (`CAMERA`):** Used strictly on-demand when the user chooses to scan a `.kbear` public key QR code. No images or video frames are saved or transmitted.
* **Biometrics (`USE_BIOMETRIC`):** Handled locally by the Android system API to unlock the Encrypted Vault. Biometric data never leaves the device's secure hardware.

### 3. Open Source Verification
CryptoBear is free software licensed under the **GNU General Public License v3.0 (GPL-3.0)**. Anyone can audit the complete source code at:  
`https://github.com/0xDystoBear/Cryptobear.git`

---

## ES - Español

**CryptoBear** está diseñada desde su base para respetar la privacidad del usuario y funcionar **100 % sin conexión a internet**.

### 1. Cero recopilación de datos y cero acceso a la red
* **Sin permiso de Internet:** El permiso `android.permission.INTERNET` está omitido explícitamente en el `AndroidManifest.xml`. La aplicación es técnicamente incapaz de enviar o recibir datos por internet.
* **Sin recopilación de datos personales:** CryptoBear no recopila, almacena, transmite ni comparte información personal, analíticas de uso, informes de fallos, identificadores publicitarios ni telemetría.
* **Sin rastreadores de terceros:** La aplicación no incluye librerías de publicidad, analítica ni sincronización en la nube.

### 2. Procesamiento local y permisos del dispositivo
Todas las operaciones criptográficas, limpieza de metadatos, escaneo binario y gestión de archivos se realizan exclusivamente en tu teléfono:
* **Acceso al almacenamiento (`MANAGE_EXTERNAL_STORAGE` / Permisos multimedia):** Se utiliza únicamente bajo acción explícita del usuario para analizar y eliminar metadatos EXIF, inspeccionar estructuras binarias, cifrar/descifrar archivos `.cbear` y gestionar la Bóveda Cifrada local.
* **Cámara (`CAMERA`):** Se utiliza exclusivamente bajo demanda cuando el usuario decide escanear un código QR de llave `.kbear`. No se guarda ni transmite ninguna imagen.
* **Biometría (`USE_BIOMETRIC`):** Gestionada localmente por la API del sistema Android para desbloquear la Bóveda Cifrada. Los datos biométricos nunca salen del hardware seguro del dispositivo.

### 3. Verificación de código abierto
CryptoBear es software libre bajo la licencia **GNU General Public License v3.0 (GPL-3.0)**. Cualquier persona puede auditar el código fuente completo en:  
`https://github.com/0xDystoBear/Cryptobear.git`
