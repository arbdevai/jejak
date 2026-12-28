package com.arbdevai.jejak.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arbdevai.jejak.data.ArchivedMessage
import com.arbdevai.jejak.data.DebugLog
import com.arbdevai.jejak.data.JejakRepository
import com.arbdevai.jejak.data.StoryItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class JejakViewModel(app: Application) : AndroidViewModel(app) {
    val repo = JejakRepository(app)

    val query = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val messages: StateFlow<List<ArchivedMessage>> = query
        .flatMapLatest { repo.messages(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stories: StateFlow<List<StoryItem>> = repo.stories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val debugLogs: StateFlow<List<DebugLog>> = repo.debugLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deletedMessageCount: StateFlow<Int> = repo.deletedMessageCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun deleteMessage(id: Long) = viewModelScope.launch { repo.deleteMessage(id) }
    fun deleteStory(item: StoryItem) = viewModelScope.launch { repo.deleteStory(item) }
    fun clearLogs() = viewModelScope.launch { repo.clearLogs() }
}
