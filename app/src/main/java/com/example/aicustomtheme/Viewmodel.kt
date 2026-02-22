package com.example.aicustomtheme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(
    private val backgroundRepository: BackgroundRepository
) : ViewModel() {

    val backgroundState: StateFlow<AppBackground> = backgroundRepository.backgroundFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppBackground.SolidColor(0xFF1E1E1E) // Initial fallback
        )

    fun setBackground(background: AppBackground) {
        viewModelScope.launch {
            backgroundRepository.saveBackground(background)
        }
    }

    // Manual Factory implementation
    companion object {
        fun provideFactory(repository: BackgroundRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(AppViewModel::class.java)) {
                        return AppViewModel(repository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class")
                }
            }
    }
}