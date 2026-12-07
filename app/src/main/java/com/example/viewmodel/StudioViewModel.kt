package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.CutoutEntity
import com.example.data.local.SavedProjectSummary
import com.example.data.local.StudioRepository
import com.example.data.remote.OnlineTemplateService
import com.example.data.templates.DesignTemplate
import com.example.data.templates.TemplateCatalog
import com.example.model.DesignCategory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "StudioViewModel"

sealed interface OnlineTemplatesUiState {
    data object Idle : OnlineTemplatesUiState
    data object Loading : OnlineTemplatesUiState
    data class Success(val templates: List<DesignTemplate>) : OnlineTemplatesUiState
    data class Error(val message: String) : OnlineTemplatesUiState
}

class StudioViewModel(
    private val repository: StudioRepository
) : ViewModel() {

    val savedProjects: StateFlow<List<SavedProjectSummary>> = repository.savedProjects
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val savedCutouts: StateFlow<List<CutoutEntity>> = repository.savedCutouts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _onlineTemplatesState = MutableStateFlow<OnlineTemplatesUiState>(OnlineTemplatesUiState.Idle)
    val onlineTemplatesState: StateFlow<OnlineTemplatesUiState> = _onlineTemplatesState.asStateFlow()

    fun fetchOnlineTemplates(
        category: DesignCategory? = null,
        themeFilter: String = ""
    ) {
        if (_onlineTemplatesState.value is OnlineTemplatesUiState.Loading) return
        viewModelScope.launch {
            _onlineTemplatesState.value = OnlineTemplatesUiState.Loading
            try {
                val fetched = OnlineTemplateService.fetchOnlineTemplates(category, themeFilter)
                if (fetched.isEmpty()) {
                    _onlineTemplatesState.value = OnlineTemplatesUiState.Error(
                        "No matching online templates found. Try another style or refresh."
                    )
                } else {
                    TemplateCatalog.registerOnlineTemplates(fetched)
                    _onlineTemplatesState.value = OnlineTemplatesUiState.Success(fetched)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Online template fetch timed out", e)
                _onlineTemplatesState.value = OnlineTemplatesUiState.Error(
                    "Connection timed out while fetching online templates. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch online templates", e)
                _onlineTemplatesState.value = OnlineTemplatesUiState.Error(
                    e.localizedMessage ?: "Unable to connect to the online template gallery."
                )
            }
        }
    }

    fun ensureOnlineTemplatesLoaded(category: DesignCategory? = null) {
        if (_onlineTemplatesState.value is OnlineTemplatesUiState.Idle) {
            fetchOnlineTemplates(category = category)
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            repository.deleteProject(id)
        }
    }

    fun duplicateProject(summary: SavedProjectSummary) {
        viewModelScope.launch {
            repository.duplicateProject(summary)
        }
    }

    fun deleteCutout(cutout: CutoutEntity) {
        viewModelScope.launch {
            repository.deleteCutout(cutout)
        }
    }

    companion object {
        fun provideFactory(repository: StudioRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { StudioViewModel(repository) }
            }
    }
}
