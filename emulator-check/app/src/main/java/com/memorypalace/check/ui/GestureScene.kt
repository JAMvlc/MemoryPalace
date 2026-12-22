package com.memorypalace.check.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.memorypalace.check.checks.CheckLog
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture

private const val CUBE_SIZE = 0.15f

/** One cube to pinch and drag. [place] is "window" or "stage", so results stay separate. */
@Composable
fun GestureScene(place: String, modifier: Modifier = Modifier.fillMaxSize()) {
    val context = LocalContext.current
    val material = remember { UnlitMaterial.create().apply { setBaseColor(Color4.GREEN) } }
    // In a stage the origin is on the floor at the user's feet, so lift the cube to eye level.
    val position = if (place == "stage") Vector3(0f, 1.3f, -1.2f) else Vector3(0f, 0f, 0.1f)

    SpatialView(
        modifier = modifier
            .pointerInput(Unit) {
                detectSpatialTapGesture(context, TargetEntity.any()) {
                    material.setBaseColor(Color4.RED)
                    CheckLog.pass("tap-$place", "pinch hit the cube")
                }
            }
            .pointerInput(Unit) {
                detectSpatialDragGesture(context = context, targetedToEntity = TargetEntity.any()) {
                    CheckLog.pass("drag-$place", "drag moved by ${it.dragAmount}")
                }
            },
    ) { content, _ ->
        val size = Vector3(CUBE_SIZE, CUBE_SIZE, CUBE_SIZE)
        val cube = ModelEntity(mesh = MeshResource.createBox(size), material = material)
        cube.components[TransformComponent::class.java]?.setPosition(position)
        // Both components are required before an entity receives gestures.
        cube.components.set(InteractableComponent())
        cube.components.set(
            CollisionComponent(
                collisionShape = listOf(ShapeResource.createBox(size)),
                physicsMaterial = PhysicsMaterialResource(),
            )
        )
        content.addEntity(cube)
        CheckLog.pass("render-$place", "3D cube created")
    }
}
