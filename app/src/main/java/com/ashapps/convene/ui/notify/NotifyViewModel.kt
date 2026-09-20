package com.ashapps.convene.ui.notify

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.data.model.NotificationDraft
import com.ashapps.convene.data.model.NotificationScope
import com.ashapps.convene.data.model.SentNotificationRecord
import com.ashapps.convene.data.service.NotifyService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel class NotifyViewModel @Inject constructor(private val service: NotifyService) : ViewModel() {
    private val _records = MutableStateFlow<List<SentNotificationRecord>>(emptyList()); val records = _records.asStateFlow()
    fun load(scope: NotificationScope) = viewModelScope.launch { _records.value = service.sentNotifications(scope) }
    fun send(draft: NotificationDraft, scope: NotificationScope) = viewModelScope.launch {
        service.send(draft, scope, "Convene desk"); _records.value = service.sentNotifications(scope)
    }
}
