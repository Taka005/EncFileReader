package com.taka.encfilereader.manager

import android.content.Context
import com.taka.encfilereader.service.StorageService
import com.taka.encfilereader.model.Manifest
import com.taka.encfilereader.service.ContentCacheService
import com.taka.encfilereader.service.ManifestCacheService
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class StorageManager(context: Context){
    val historyManager = HistoryManager(context)
    private val settingsManager = SettingsManager(context)
    private var _storage: StorageService? = null
    private var _password: String? = null
    private var _displayColumns: Int = DEFAULT_DISPLAY_COLUMNS
    private val inFlightRequests = ConcurrentHashMap<String, Deferred<Result<ByteArray>>>()
    val manifestCacheService = ManifestCacheService(context.cacheDir)
    val contentCacheService = ContentCacheService(context.cacheDir)

    val storage: StorageService?
        get() = _storage

    val password: String?
        get() = _password

    val displayColumns: Int
        get() = _displayColumns

    val maxRequests: Int
        get() = storage?.maxRequests ?: DEFAULT_MAX_REQUESTS

    suspend fun updateDisplayColumns(value: Int) {
        if (value <= 0) return

        _displayColumns = value

        settingsManager.setValue(settingsManager.displayColumnsKey, value.toString())
    }

    suspend fun updateMaxRequests(value: Int) {
        if (value <= 0) return

        settingsManager.setValue(settingsManager.maxRequestsKey, value.toString())

        storage?.maxRequests = value
        storage?.resetApiClient()
    }

    suspend fun setCredentials(baseUrl: String, password: String) {
        settingsManager.setValue(settingsManager.baseUrlKey, baseUrl)
        settingsManager.setValue(settingsManager.passwordKey, password)

        _storage = StorageService(baseUrl,maxRequests)
        _password = password
    }

    suspend fun loadCredentials(): Boolean {
        val baseUrl = settingsManager.getValue(settingsManager.baseUrlKey)
        val password = settingsManager.getValue(settingsManager.passwordKey)

        updateDisplayColumns(settingsManager.getValue(settingsManager.displayColumnsKey)?.toInt() ?: displayColumns)
        updateMaxRequests(settingsManager.getValue(settingsManager.maxRequestsKey)?.toInt() ?: maxRequests)

        return if (
            baseUrl != null &&
            password != null
        ) {
            _storage = StorageService(baseUrl,maxRequests)
            _password = password

            true
        } else {
            false
        }
    }

    suspend fun loadManifest(index: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val currentStorage = storage ?: return@withContext Result.failure(Exception("ストレージが初期化されていません"))
        val password = _password ?: return@withContext Result.failure(Exception("パスワードが設定されていません"))

        val manifest = currentStorage.getManifest(index).getOrElse { return@withContext Result.failure(it) }

        val cachedData = manifestCacheService.get(manifest.dirName)

        val data = if (cachedData != null) {
            cachedData
        } else {
            val downloaded = currentStorage.fetchRawManifestData(manifest.dirName).getOrElse {
                return@withContext Result.failure(it)
            }

            manifestCacheService.save(manifest.dirName, downloaded)

            downloaded
        }

        return@withContext manifest.setBuffer(data, password)
    }

    suspend fun checkValidPassword(password: String): Result<Unit> = withContext(Dispatchers.IO) {
        val storage = storage ?: return@withContext Result.failure(Exception("ストレージが初期化されていません"))

        val manifest = storage.getManifest(0).getOrElse {
            return@withContext Result.failure(it)
        }

        val copyManifest = Manifest(manifest.dirName)

        val cachedData = manifestCacheService.get(copyManifest.dirName)

        val data = if (cachedData != null) {
            cachedData
        } else {
            val downloaded = storage.fetchRawManifestData(copyManifest.dirName).getOrElse {
                return@withContext Result.failure(it)
            }

            downloaded
        }

        return@withContext copyManifest.setBuffer(data, password)
    }

    suspend fun resetCredentials(){
        settingsManager.reset()
        historyManager.reset()

        _storage = null
        _password = null

        updateDisplayColumns(DEFAULT_DISPLAY_COLUMNS)
        updateMaxRequests(DEFAULT_MAX_REQUESTS)
    }

    suspend fun getContentData(
        manifestIndex: Int,
        fileIndex: Int,
        contentIndex: Int,
        isDiskCache: Boolean = true
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        val currentStorage = storage ?: return@withContext Result.failure(Exception("ストレージが初期化されていません"))

        val cacheKey = "${manifestIndex}_${fileIndex}_${contentIndex}"

        contentCacheService.get(cacheKey)?.let {
            return@withContext Result.success(it)
        }

        val deferred = synchronized(inFlightRequests) {
            contentCacheService.get(cacheKey)?.let {
                return@withContext Result.success(it)
            }

            inFlightRequests.getOrPut(cacheKey) {
                async(Dispatchers.IO) {
                    try {
                        val data = currentStorage.getContentData(manifestIndex, fileIndex, contentIndex).getOrElse { error ->
                            return@async Result.failure(error)
                        }

                        contentCacheService.save(cacheKey, data, isDiskCache)
                        Result.success(data)
                    } finally {
                        synchronized(inFlightRequests) {
                            inFlightRequests.remove(cacheKey)
                        }
                    }
                }
            }
        }

        deferred.await()
    }

    fun close(){
        contentCacheService.close()
        manifestCacheService.close()
    }

    companion object {
        private const val DEFAULT_DISPLAY_COLUMNS = 2
        private const val DEFAULT_MAX_REQUESTS = 50
    }
}