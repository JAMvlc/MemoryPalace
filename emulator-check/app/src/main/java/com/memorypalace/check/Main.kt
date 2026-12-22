package com.memorypalace.check

import com.memorypalace.check.ui.CheckHub
import com.memorypalace.check.ui.GestureScene
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.Stage

const val ROOM_STAGE_ID = "RoomStage"

fun mainApp(scope: SpatialAppScope) =
    with(scope) {
        DefaultWindowContainer { PicoTheme { CheckHub() } }
        Stage(id = ROOM_STAGE_ID) { PicoTheme { GestureScene(place = "stage") } }
    }
