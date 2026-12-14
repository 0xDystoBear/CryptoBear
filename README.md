<p align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" width="140" alt="CryptoBear Logo" />
</p>

# CryptoBear
**Autor: 0xDystoBear (2026)**

[ESP](#es---español) | [ENG](#eng---english)

---

## ENG - English

**CryptoBear** is a portable digital privacy, applied cryptography, and basic forensic analysis suite for Android, engineered to work **100% offline** (`INTERNET` permission is explicitly removed from `AndroidManifest.xml`). No files, keys, passwords, or telemetry ever leave your device.

### ✨ Features
1. **EXIF Sanitizer**: Inspects and strips hidden metadata (GPS coordinates, camera model, software, timestamps, authorship) from images (`JPG`, `JPEG`, `PNG`, `WEBP`) and videos (`MP4`, `MOV`, `M4V`, `3GP`, `MKV`, `WEBM`) without re-encoding video/audio streams.
2. **Binary Scanner**: Audits the binary structure of files (`JPG`, `PNG`, `WEBP`, `GIF`, `MP4`, `MOV`, `M4V`, `MKV`, `WEBM`, `MP3`, `WAV`, `PDF`) to detect, extract, or clean hidden payloads appended after the official End-of-File (`EOF`) marker.
3. **Steganography (Dual-Slot & Plausible Deniability)**: Embeds encrypted text messages or files after the `EOF` marker of carrier media. Supports a dual-slot architecture with an optional decoy password for plausible deniability.
4. **Encrypted Vault**: Creates and manages a hidden, encrypted folder in internal storage with on-demand transparent decryption (`256-bit` random master key) and automatic lock on device shutdown/reboot.
5. **Universal Locker**: Encrypts single files or entire directory trees (preserving empty subfolders) into portable `.cbear` packages.
6. **My Keys (`.kbear`)**: Generates, exports, and manages portable cryptographic identities (via text, `.kbear` file, or QR code) to exchange encrypted files with third parties.
7. **Cryptographic Engines & App Disguise**: Supports `AES-256-GCM`, `ChaCha20-Poly1305`, `AES-256-CTR + HMAC-SHA512`, `AES-256-CBC + HMAC-SHA256`, Dual/Triple Cascading ciphers, custom `PBKDF2` schemes (`150k–600k` iterations), and 25 system icon/name disguises.

### 📲 Download & Updates
* **Direct APK**: Download the latest signed APK from GitHub Releases: https://github.com/0xDystoBear/CryptoBear/releases
* **Obtainium**: Add `https://github.com/0xDystoBear/CryptoBear` directly in Obtainium to install and receive automatic updates directly from GitHub.

### 🛠️ How to Build from Source
1. Clone the repository:
   ```bash
   git clone https://github.com/0xDystoBear/CryptoBear.git
   ```
2. Open the project in **Android Studio** (Ladybug or newer recommended).
3. Wait for Gradle to sync dependencies.
4. Build the debug or release APK via **Build > Build Bundle(s) / APK(s) > Build APK(s)** or from the terminal:
   ```bash
   ./gradlew assembleRelease
   ```

### 📜 License
This project is free software licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See the `LICENSE` file for details.

---

## ES - Español

**CryptoBear** es una suite portátil de privacidad digital, criptografía aplicada y análisis forense básico para Android diseñada para funcionar **100 % sin conexión a internet** (el permiso `INTERNET` está eliminado explícitamente del `AndroidManifest.xml`). Ningún archivo, clave, contraseña o telemetría sale jamás de tu dispositivo.

### ✨ Herramientas incluidas
1. **Limpiador EXIF**: Analiza y elimina metadatos ocultos (ubicación GPS, cámara, software, fecha/hora y autoría) en imágenes (`JPG`, `JPEG`, `PNG`, `WEBP`) y vídeos (`MP4`, `MOV`, `M4V`, `3GP`, `MKV`, `WEBM`) sin recodificar vídeo ni audio.
2. **Escáner Binario**: Inspecciona la estructura binaria de archivos (`JPG`, `PNG`, `WEBP`, `GIF`, `MP4`, `MOV`, `M4V`, `MKV`, `WEBM`, `MP3`, `WAV`, `PDF`) para detectar, extraer o limpiar datos ocultos tras la marca oficial de fin de archivo (`EOF`).
3. **Esteganografía (Doble Ranura y Negación Plausible)**: Oculta mensajes de texto o archivos cifrados tras el `EOF` de un archivo portador. Incluye arquitectura de doble ranura con contraseña señuelo opcional para negación plausible.
4. **Bóveda Cifrada**: Crea y gestiona una carpeta oculta y cifrada en el almacenamiento interno con descifrado transparente bajo demanda (clave maestra aleatoria de `256 bits`) y bloqueo automático al apagar o reiniciar el teléfono.
5. **Cifrador Universal**: Cifra archivos sueltos o carpetas completas (incluyendo subcarpetas vacías) generando paquetes portátiles `.cbear`.
6. **Mis Llaves (`.kbear`)**: Genera, comparte y gestiona identidades criptográficas portátiles (mediante texto, archivo `.kbear` o código QR) para cifrar archivos para terceros.
7. **Motores Criptográficos y Camuflaje**: Soporta `AES-256-GCM`, `ChaCha20-Poly1305`, `AES-256-CTR + HMAC-SHA512`, `AES-256-CBC + HMAC-SHA256`, cifrado en cascada doble/triple, esquemas personalizados `PBKDF2` (`150k–600k` iteraciones) y 25 disfraces de icono y nombre del sistema.

### 📲 Descarga y actualizaciones
* **APK directo**: Descarga la última versión firmada desde GitHub Releases: https://github.com/0xDystoBear/CryptoBear/releases
* **Obtainium**: Añade `https://github.com/0xDystoBear/CryptoBear` directamente en Obtainium para instalar la app y recibir actualizaciones automáticas desde GitHub.

### 🛠️ Cómo compilar desde el código fuente
1. Clona el repositorio:
   ```bash
   git clone https://github.com/0xDystoBear/CryptoBear.git
   ```
2. Abre el proyecto en **Android Studio**.
3. Espera a que Gradle sincronice las dependencias.
4. Compila el APK desde **Build > Build Bundle(s) / APK(s) > Build APK(s)** o desde la terminal:
   ```bash
   ./gradlew assembleRelease
   ```

### 📜 Licencia
Este proyecto es software libre bajo la licencia **GNU General Public License v3.0 (GPL-3.0)**. Consulta el archivo `LICENSE` para más información.
