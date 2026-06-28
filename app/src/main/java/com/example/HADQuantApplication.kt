package com.example

import android.app.Application
import com.example.di.DependencyContainer

class HADQuantApplication : Application() {

    lateinit var container: DependencyContainer

    override fun onCreate() {
        super.onCreate()
        container = DependencyContainer(this)
    }
}
