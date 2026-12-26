package com.example.data.pack

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.repo.DictionaryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

private const val TAG = "DictionaryPackManager"
private const val PACK_DIR_NAME = "dictionary_packs"
private const val ACTIVE_PACK_FILE = "dict_full.db"
private const val CONNECT_TIMEOUT_MS = 15_000
private const val READ_TIMEOUT_MS = 30_000
private const val BUFFER_BYTES = 64 * 1024

data class PackDescriptor(
    val packVersion: String,
    val schemaVersion: Int,
    val entryCount: Int,
    val inflectionCount: Int,
    val compressedBytes: Long,
    val uncompressedBytes: Long,
    val sha256: String,
    val downloadUrl: String,
    val sourceSummary: String,
)

sealed interface PackInstallState {
    data object Starter : PackInstallState
    data class Installed(val meta: PackMeta) : PackInstallState
    data object CheckingManifest : PackInstallState
    data class Downloading(val downloadedBytes: Long, val totalBytes: Long) : PackInstallState
    data object Verifying : PackInstallState
    data object Installing : PackInstallState
    data class Error(val message: String) : PackInstallState
}

/**
 * Manages optional downloadable or locally imported 90k+ offline SQLite packs.
 * Stores packs exclusively in app-private noBackupFilesDir (zero storage permissions,
 * excluded from cloud backup), verifies SHA-256 + SQLite integrity, and atomically
 * swaps into DictionaryRepository without touching user bookmarks or history.
 */
class DictionaryPackManager(
    private val appContext: Context,
    private val dictionaryRepository: DictionaryRepository,
) {
    private val packDir: File by lazy {
        File(appContext.noBackupFilesDir, PACK_DIR_NAME).apply { mkdirs() }
    }

    val activePackFile: File
        get() = File(packDir, ACTIVE_PACK_FILE)

    private val _state = MutableStateFlow<PackInstallState>(PackInstallState.Starter)
    val state: StateFlow<PackInstallState> = _state.asStateFlow()

    init {
        refreshInstalledState()
    }

    fun refreshInstalledState() {
        val currentMeta = dictionaryRepository.activePackMeta()
        _state.value = if (currentMeta != null) {
            PackInstallState.Installed(currentMeta)
        } else {
            PackInstallState.Starter
        }
    }

    /**
     * Loads any previously installed full pack into [DictionaryRepository] on startup.
     * Safe fallback to Starter seed if the file is missing or unreadable.
     */
    suspend fun attachExistingPackIfPresent() {
        withContext(Dispatchers.IO) {
            if (!activePackFile.exists()) {
                _state.value = PackInstallState.Starter
                return@withContext
            }
            runCatching {
                val meta = dictionaryRepository.attachExternalPack(activePackFile)
                _state.value = PackInstallState.Installed(meta)
            }.onFailure { e ->
                Log.e(TAG, "Failed to open existing pack; reverting to starter seed", e)
                runCatching { activePackFile.delete() }
                _state.value = PackInstallState.Starter
            }
        }
    }

    /**
     * Downloads the built-in default Kamus offline pack directly from the configured
     * GitHub Release HTTPS asset without requiring manual URL entry.
     */
    suspend fun downloadDefaultPack(pack: PackDescriptor = DEFAULT_PACK) {
        val downloadTmp = File(packDir, "download.tmp")
        val unpackedTmp = File(packDir, "unpacked.tmp")
        withContext(Dispatchers.IO) {
            try {
                if (!pack.downloadUrl.startsWith("https://", ignoreCase = true)) {
                    throw IllegalArgumentException("Pack downloadUrl must use https://")
                }
                downloadVerifyAndInstall(
                    downloadUrl = pack.downloadUrl,
                    expectedSha = pack.sha256.trim().lowercase(),
                    expectedTotal = pack.compressedBytes,
                    downloadTmp = downloadTmp,
                    unpackedTmp = unpackedTmp,
                )
            } catch (e: CancellationException) {
                cleanupTemp(downloadTmp, unpackedTmp)
                refreshInstalledState()
                throw e
            } catch (e: Exception) {
                cleanupTemp(downloadTmp, unpackedTmp)
                Log.e(TAG, "Default pack download failed", e)
                _state.value = PackInstallState.Error(
                    e.localizedMessage ?: "Failed to download offline dictionary pack.",
                )
            }
        }
    }

    /**
     * Downloads a remote `manifest.json`, streams `downloadUrl` (.db.gz or .db), verifies
     * SHA-256 digest, unpacks using Android's built-in GZIPInputStream (0 KB APK bloat),
     * validates SQLite schema & integrity, and atomically activates the pack.
     */
    suspend fun downloadFromManifest(manifestUrlRaw: String) {
        val manifestUrl = manifestUrlRaw.trim()
        if (!manifestUrl.startsWith("https://", ignoreCase = true)) {
            _state.value = PackInstallState.Error("Manifest URL must start with https://")
            return
        }

        val downloadTmp = File(packDir, "download.tmp")
        val unpackedTmp = File(packDir, "unpacked.tmp")
        withContext(Dispatchers.IO) {
            try {
                _state.value = PackInstallState.CheckingManifest
                val manifestText = fetchText(manifestUrl)
                val manifest = JSONObject(manifestText)

                val downloadUrl = manifest.optString("downloadUrl").trim()
                if (!downloadUrl.startsWith("https://", ignoreCase = true)) {
                    throw IllegalArgumentException("Manifest downloadUrl must use https://")
                }
                val expectedSha = manifest.optString("sha256").trim().lowercase()
                val expectedTotal = manifest.optLong("compressedBytes", -1L)

                downloadVerifyAndInstall(
                    downloadUrl = downloadUrl,
                    expectedSha = expectedSha,
                    expectedTotal = expectedTotal,
                    downloadTmp = downloadTmp,
                    unpackedTmp = unpackedTmp,
                )
            } catch (e: CancellationException) {
                cleanupTemp(downloadTmp, unpackedTmp)
                refreshInstalledState()
                throw e
            } catch (e: Exception) {
                cleanupTemp(downloadTmp, unpackedTmp)
                Log.e(TAG, "Pack download failed", e)
                _state.value = PackInstallState.Error(
                    e.localizedMessage ?: "Failed to download offline dictionary pack.",
                )
            }
        }
    }

    private suspend fun downloadVerifyAndInstall(
        downloadUrl: String,
        expectedSha: String,
        expectedTotal: Long,
        downloadTmp: File,
        unpackedTmp: File,
    ) {
        downloadToFile(downloadUrl, downloadTmp, expectedTotal)

        _state.value = PackInstallState.Verifying
        if (expectedSha.isNotEmpty()) {
            val actualSha = sha256(downloadTmp)
            if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                throw IllegalArgumentException("SHA-256 mismatch. Download may be corrupted or tampered.")
            }
        }

        prepareAndInstall(downloadTmp, unpackedTmp)
    }

    companion object {
        val DEFAULT_PACK = PackDescriptor(
            packVersion = "2.0.0",
            schemaVersion = 1,
            entryCount = 90_497,
            inflectionCount = 104_212,
            compressedBytes = 31_728_483L,
            uncompressedBytes = 75_796_480L,
            sha256 = "2c0d580288b64e85f91ae34703f3265b6dddfdef51963a397bae256c92de54e6",
            downloadUrl = "https://github.com/rhdev-studio/kamus/releases/download/v1.0.0/dict_full.db.gz",
            sourceSummary = "Kaikki/Wiktionary (CC BY-SA 4.0), FreeDict (GPL/CC BY-SA), WordNet Bahasa I/B (MIT), Custom slang & domain CSV",
        )
    }

    /**
     * Imports a user-selected local `.db` or `.db.gz` dictionary pack via Android's
     * zero-permission Document Picker (`OpenDocument`).
     */
    suspend fun importFromUri(uri: Uri) {
        val sourceTmp = File(packDir, "import.tmp")
        val unpackedTmp = File(packDir, "unpacked.tmp")
        withContext(Dispatchers.IO) {
            try {
                _state.value = PackInstallState.Verifying
                val input = appContext.contentResolver.openInputStream(uri)
                    ?: throw IllegalArgumentException("Could not open the selected file.")
                input.use { stream ->
                    FileOutputStream(sourceTmp).use { out ->
                        val buf = ByteArray(BUFFER_BYTES)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = stream.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                        }
                    }
                }
                prepareAndInstall(sourceTmp, unpackedTmp)
            } catch (e: CancellationException) {
                cleanupTemp(sourceTmp, unpackedTmp)
                refreshInstalledState()
                throw e
            } catch (e: Exception) {
                cleanupTemp(sourceTmp, unpackedTmp)
                Log.e(TAG, "Pack import failed", e)
                _state.value = PackInstallState.Error(
                    e.localizedMessage ?: "Could not import the selected pack file.",
                )
            }
        }
    }

    /**
     * Removes the active full pack and reverts seamlessly to the starter seed.
     * User bookmarks and search history in `user_data.db` are never touched.
     */
    suspend fun removeInstalledPack() {
        withContext(Dispatchers.IO) {
            dictionaryRepository.detachExternalPackAndDelete(activePackFile)
            _state.value = PackInstallState.Starter
        }
    }

    private suspend fun prepareAndInstall(sourceFile: File, unpackedTmp: File) {
        _state.value = PackInstallState.Installing
        val isGzip = hasGzipMagic(sourceFile)
        val candidateDb = if (isGzip) {
            BufferedInputStream(FileInputStream(sourceFile)).use { raw ->
                GZIPInputStream(raw, BUFFER_BYTES).use { gz ->
                    FileOutputStream(unpackedTmp).use { out ->
                        val buf = ByteArray(BUFFER_BYTES)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = gz.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                        }
                    }
                }
            }
            sourceFile.delete()
            unpackedTmp
        } else {
            sourceFile
        }

        // Validate integrity & required tables BEFORE touching the active pack
        val testHandle = ExternalPackDatabase.openValidated(candidateDb)
        testHandle.close()

        val meta = dictionaryRepository.installExternalPackAtomically(
            stagedDb = candidateDb,
            targetFile = activePackFile,
        )
        _state.value = PackInstallState.Installed(meta)
    }

    private fun fetchText(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            requestMethod = "GET"
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Manifest server returned HTTP $code")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun downloadToFile(urlString: String, target: File, hintedTotal: Long) {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            requestMethod = "GET"
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Download server returned HTTP $code")
            }
            val total = if (conn.contentLengthLong > 0L) conn.contentLengthLong else hintedTotal
            var downloaded = 0L
            var lastReported = 0L
            _state.value = PackInstallState.Downloading(0L, total)

            conn.inputStream.use { input ->
                FileOutputStream(target).use { out ->
                    val buf = ByteArray(BUFFER_BYTES)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        downloaded += n
                        if (downloaded - lastReported >= 128 * 1024 || downloaded == total) {
                            lastReported = downloaded
                            _state.value = PackInstallState.Downloading(downloaded, total)
                        }
                    }
                }
            }
            _state.value = PackInstallState.Downloading(downloaded, if (total > 0L) total else downloaded)
        } finally {
            conn.disconnect()
        }
    }

    private fun hasGzipMagic(file: File): Boolean {
        if (!file.exists() || file.length() < 2L) return false
        return FileInputStream(file).use { input ->
            val b0 = input.read()
            val b1 = input.read()
            b0 == 0x1F && b1 == 0x8B
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(BUFFER_BYTES)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun cleanupTemp(vararg files: File) {
        files.forEach { f ->
            if (f.exists()) runCatching { f.delete() }
        }
    }
}
