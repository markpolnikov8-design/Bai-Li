package com.example

import android.app.Application
import com.example.di.LiBaiAppContainer

class LiBaiApplication : Application() {
    lateinit var container: LiBaiAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = LiBaiAppContainer(this)
    }
}
