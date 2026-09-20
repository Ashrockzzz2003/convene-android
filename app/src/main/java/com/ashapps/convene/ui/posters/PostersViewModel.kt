package com.ashapps.convene.ui.posters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.data.model.Poster
import com.ashapps.convene.data.model.PosterDraft
import com.ashapps.convene.data.service.PosterService
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class PostersViewModel @Inject constructor(
    private val service: PosterService,
) : ViewModel() {
    private val _posters = MutableStateFlow<List<Poster>>(emptyList())
    val posters = _posters.asStateFlow()

    init { load() }

    fun load() = viewModelScope.launch { _posters.value = service.fetchPosters() }

    fun create(draft: PosterDraft) = viewModelScope.launch {
        service.createPoster(draft, "PR desk")
        load()
    }

    fun update(id: UUID, draft: PosterDraft) = viewModelScope.launch {
        service.updatePoster(id, draft)
        load()
    }

    fun submit(id: UUID) = viewModelScope.launch { service.submitPoster(id); load() }
    fun approve(id: UUID) = viewModelScope.launch { service.approvePoster(id); load() }
    fun reject(id: UUID, reason: String = "") = viewModelScope.launch { service.rejectPoster(id, reason); load() }
    fun cancel(id: UUID) = viewModelScope.launch { service.cancelPoster(id); load() }

    fun addComment(id: UUID, body: String) = viewModelScope.launch {
        service.addComment(id, body, "You")
        load()
    }
}
