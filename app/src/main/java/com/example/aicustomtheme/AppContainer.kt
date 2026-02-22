package com.example.aicustomtheme

import android.content.Context

// Manual Dependency Injection Container
class AppContainer(private val context: Context) {
    val backgroundRepository: BackgroundRepository by lazy {
        BackgroundRepository(context)
    }
}