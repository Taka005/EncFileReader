package com.taka.encfilereader.service

import com.jakewharton.disklrucache.DiskLruCache
import java.io.File
import java.security.MessageDigest

class ManifestCacheService(private val cacheDir: File) {
    val maxDiskCache = 50 * 1024 * 1024
    private var diskCache = openDiskCache()

    val diskCacheSize: Int
        get() = diskCache.size().toInt()

    private fun openDiskCache(): DiskLruCache {
        return DiskLruCache.open(
            File(cacheDir, "manifest_cache"),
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

    fun get(dirName: String): ByteArray? {
        val key = hashKey(dirName)
        return try {
            diskCache.get(key)?.use { snapshot ->
                snapshot.getInputStream(0).readBytes()
            }
        } catch (_: Exception) {
            null
        }
    }

    fun save(dirName: String, data: ByteArray) {
        val key = hashKey(dirName)
        try {
            diskCache.edit(key)?.apply {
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
            diskCache.delete()
            diskCache = openDiskCache()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun close() {
        try {
            diskCache.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}