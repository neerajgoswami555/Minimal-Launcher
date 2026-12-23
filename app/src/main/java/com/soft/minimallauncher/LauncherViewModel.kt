package com.soft.minimallauncher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LauncherState(
    val apps: List<AppInfo> = emptyList(),
    val homeKeys: List<String> = emptyList(),
    val query: String = "",
    val drawerOpen: Boolean = false,
    val isDefault: Boolean = true,
) {
    val homeApps: List<AppInfo> = homeKeys.mapNotNull { key -> apps.find { it.key == key } }
    val results: List<AppInfo> = filterApps(apps, query)
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val _state = MutableStateFlow(LauncherState(homeKeys = repository.loadHomeKeys()))
    val state: StateFlow<LauncherState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private val stopObserving = repository.observeChanges(::reload)

    init {
        reload()
    }

    private fun reload() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) { repository.loadApps() }
            _state.update { it.copy(apps = apps) }
        }
    }

    fun openDrawer() = _state.update { it.copy(drawerOpen = true, query = "") }

    fun closeDrawer() = _state.update { it.copy(drawerOpen = false, query = "") }

    fun search(query: String) = _state.update { it.copy(query = query) }

    fun setDefault(isDefault: Boolean) = _state.update { it.copy(isDefault = isDefault) }

    fun open(app: AppInfo): Boolean = repository.open(app)

    fun openAppInfo(app: AppInfo): Boolean = repository.openAppInfo(app)

    /** Adds or removes a home app. Returns false when the home screen is full. */
    fun toggleHome(app: AppInfo): Boolean {
        val current = _state.value
        val keys = when {
            app.key in current.homeKeys -> current.homeKeys - app.key
            current.homeApps.size >= MAX_HOME_APPS -> return false
            else -> current.homeKeys + app.key
        }
        repository.saveHomeKeys(keys)
        _state.update { it.copy(homeKeys = keys) }
        return true
    }

    override fun onCleared() = stopObserving()

    companion object {
        const val MAX_HOME_APPS = 7
    }
}
