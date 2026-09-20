package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.*
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface NotifyService {
    suspend fun sentNotifications(scope: NotificationScope): List<SentNotificationRecord>
    suspend fun send(draft: NotificationDraft, scope: NotificationScope, senderName: String)
}

@Singleton
class MockNotifyService @Inject constructor() : NotifyService {
    private val lock = Mutex()
    private val records = mutableListOf<SentNotificationRecord>()
    override suspend fun sentNotifications(scope: NotificationScope) = lock.withLock {
        DebugMockLatency.maybeDelay(140); records.filter { it.scope == scope }.sortedByDescending { it.sentAt }
    }
    override suspend fun send(draft: NotificationDraft, scope: NotificationScope, senderName: String) = lock.withLock {
        DebugMockLatency.maybeDelay(300)
        require(draft.subject.isNotBlank() && draft.message.isNotBlank()) { "Enter a subject and message before sending." }
        records += SentNotificationRecord(scope = scope, subject = draft.subject.trim(), message = draft.message.trim(), to = draft.to, cc = draft.cc, senderName = senderName)
    }
}
