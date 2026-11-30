@file:UseSerializers(UUIDSerializer::class)

package com.github.damontecres.wholphin.services

import android.content.Context
import com.github.damontecres.wholphin.ui.toServerString
import com.github.damontecres.wholphin.util.MemoryCache
import com.github.damontecres.wholphin.util.WholphinDispatchers
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.serializer.UUIDSerializer
import timber.log.Timber
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class CachedSuggestions(
    val ids: List<UUID>,
)

@Singleton
class SuggestionsCache
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        private val cacheDir: File
            get() = File(context.cacheDir, "suggestions")
        private val json = Json { ignoreUnknownKeys = true }
        private val mutex = Mutex()

        // One entry per library, an entry is a handful of ids
        private val memoryCache = MemoryCache<String, CachedSuggestions>(maxSize = 64)

        private fun cacheKey(
            userId: UUID,
            libraryId: UUID,
            itemKind: BaseItemKind,
        ) = "${userId.toServerString()}_${libraryId.toServerString()}_${itemKind.serialName}"

        @OptIn(ExperimentalSerializationApi::class)
        suspend fun get(
            userId: UUID,
            libraryId: UUID,
            itemKind: BaseItemKind,
        ): CachedSuggestions? {
            val key = cacheKey(userId, libraryId, itemKind)
            return memoryCache.getOrPut(key) {
                withContext(WholphinDispatchers.IO) {
                    mutex.withLock {
                        try {
                            val cacheFile = File(cacheDir, "$key.json")
                            if (!cacheFile.exists()) {
                                return@withLock null
                            }

                            cacheFile.inputStream().use {
                                json.decodeFromStream<CachedSuggestions>(it)
                            }
                        } catch (ex: Exception) {
                            Timber.e(ex, "Exception reading from disk cache")
                            null
                        }
                    }
                }
            }
        }

        @OptIn(ExperimentalSerializationApi::class)
        suspend fun put(
            userId: UUID,
            libraryId: UUID,
            itemKind: BaseItemKind,
            ids: List<UUID>,
        ) {
            val key = cacheKey(userId, libraryId, itemKind)
            val suggestions = CachedSuggestions(ids)
            memoryCache.put(key, suggestions)
            try {
                cacheDir.mkdirs()
                mutex.withLock {
                    File(cacheDir, "$key.json").outputStream().use {
                        json.encodeToStream(suggestions, it)
                    }
                }
            } catch (ex: Exception) {
                Timber.e(ex, "Exception writing to disk cache")
            }
        }
    }
