package com.memorypalace.check.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import com.memorypalace.check.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
