package com.luma.studio

import android.app.Application
import com.luma.studio.di.AppGraph

class LumaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
    }
}
