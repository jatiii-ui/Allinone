package com.example.allinone.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.allinone.data.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class InfoViewModel(private val dao: InfoDao) : ViewModel() {
    val entries = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(text: String, uri: String?) = viewModelScope.launch {
        if (text.isNotBlank() || uri != null) {
            dao.insert(InfoEntry(text = text.trim(), imageUri = uri))
        }
    }

    fun delete(entry: InfoEntry) = viewModelScope.launch { dao.delete(entry) }

    companion object {
        fun factory(dao: InfoDao) = viewModelFactory { initializer { InfoViewModel(dao) } }
    }
}

class TaskViewModel(private val dao: TaskDao) : ViewModel() {
    val tasks = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(title: String) = viewModelScope.launch {
        if (title.isNotBlank()) dao.insert(TaskItem(title = title.trim()))
    }

    fun delete(task: TaskItem) = viewModelScope.launch { dao.delete(task) }

    companion object {
        fun factory(dao: TaskDao) = viewModelFactory { initializer { TaskViewModel(dao) } }
    }
}
