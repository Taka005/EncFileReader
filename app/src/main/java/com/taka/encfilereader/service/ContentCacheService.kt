package com.taka.encfilereader.service

import android.util.LruCache
import com.jakewharton.disklrucache.DiskLruCache
import java.io.File
import java.security.MessageDigest

class ContentCacheService(private val cacheDir: File){
    val maxMemoryCache = 100 * 1024 * 1024
    val maxDiskCache = 500 * 1024 * 1024

    private var diskCache = openDiskCache()

    private val memoryCache = object : LruCache<String, ByteArray>(maxMemoryCache) {
        override fun sizeOf(key: String, value: ByteArray): Int {
            return value.size
        }
    }

    val diskCacheSize: Int
        get() = diskCache.size().toInt()

    val memoryCacheSize: Int
        get() = memoryCache.size()

    private fun openDiskCache(): DiskLruCache {
        return DiskLruCache.open(
            File(cacheDir, "content_cache"),
            1,
            1,
            maxDiskCache.toLong()
        )
    }

    private fun hashKey(key: String): String {
        val bytes = MessageDigest.getInstance("MD5").digest(key.toByteArray())
        val result = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val b = bytes[i].toInt() and 0xFF
            result[i * 2] = HEX_CHARS[b ushr 4]
            result[i * 2 + 1] = HEX_CHARS[b and 0x0F]
        }
        return String(result)
    }

    fun get(key: String): ByteArray?{
        val hashedKey = hashKey(key)

        memoryCache.get(hashedKey)?.let {
            return it
        }

        return try {
            diskCache.get(hashedKey)?.use { snapshot ->
                snapshot.getInputStream(0).readBytes()
            }?.also {
                memoryCache.put(hashedKey, it)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun save(
        key: String,
        data: ByteArray,
        isDiskCache: Boolean = true
    ){
        val hashedKey = hashKey(key)

        memoryCache.put(hashedKey, data)

        if(!isDiskCache) return

        try {
            diskCache.edit(hashedKey)?.apply {
                newOutputStream(0).use { it.write(data) }

                commit()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    companion object {
        private val HEX_CHARS = "0123456789abcdef".toCharArray()
    }

    @Synchronized
    fun clearAll() {
        try {
            diskCache.close()

            memoryCache.evictAll()

            diskCache.delete()

            diskCache = openDiskCache()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun close(){
        try {
            diskCache.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}