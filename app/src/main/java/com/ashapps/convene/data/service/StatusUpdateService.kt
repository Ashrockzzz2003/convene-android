package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.*
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface StatusUpdateService {
    suspend fun list(target: StatusTarget): List<StatusUpdateEntry>
    suspend fun create(entry: StatusUpdateEntry)
    suspend fun update(entry: StatusUpdateEntry)
    suspend fun delete(id: UUID, target: StatusTarget)
}

@Singleton
class MockStatusUpdateService @Inject constructor() : StatusUpdateService {
    private val lock = Mutex()
    private val entries = mutableListOf<StatusUpdateEntry>()
    override suspend fun list(target: StatusTarget) = lock.withLock {
        DebugMockLatency.maybeDelay(160)
        entries.filter { it.target == target }.sortedByDescending { it.createdAt }
    }
    override suspend fun create(entry: StatusUpdateEntry) = lock.withLock {
        DebugMockLatency.maybeDelay(160); entries += entry
    }
    override suspend fun update(entry: StatusUpdateEntry) = lock.withLock {
        require(entry.source == StatusSource.MANUAL) { "AI-generated summaries cannot be edited manually." }
        val index = entries.indexOfFirst { it.id == entry.id }
        check(index >= 0) { "Status update not found." }
        entries[index] = entry
    }
    override suspend fun delete(id: UUID, target: StatusTarget) = lock.withLock {
        val entry = entries.firstOrNull { it.id == id && it.target == target } ?: error("Status update not found.")
        require(entry.source == StatusSource.MANUAL) { "AI-generated summaries cannot be edited manually." }
        entries.remove(entry)
        Unit
    }
}
