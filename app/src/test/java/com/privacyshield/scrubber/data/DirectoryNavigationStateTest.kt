package com.privacyshield.scrubber.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectoryNavigationStateTest {

    @Test
    fun navigationStack_movesBetweenDirectoriesAndBackUp() {
        val root = DirectoryNavigationState().openRoot("primary:DCIM", "DCIM")
        assertEquals("DCIM", root.current?.name)
        assertFalse(root.canGoUp)

        val camera = root.enterDirectory(GalleryDirectoryItem("primary:DCIM/Camera", "Camera"))
        assertEquals("Camera", camera.current?.name)
        assertTrue(camera.canGoUp)
        assertEquals(2, camera.stack.size)

        val trips = camera.enterDirectory(GalleryDirectoryItem("primary:DCIM/Camera/Trips", "Trips"))
        assertEquals("Trips", trips.current?.name)
        assertEquals(3, trips.stack.size)

        val backToCamera = trips.navigateUp()
        assertEquals("Camera", backToCamera.current?.name)
        assertEquals(2, backToCamera.stack.size)

        val backToRoot = trips.navigateToIndex(0)
        assertEquals("DCIM", backToRoot.current?.name)
        assertFalse(backToRoot.canGoUp)

        // Navigating up at root is a safe no-op
        assertEquals(backToRoot, backToRoot.navigateUp())
        // Out-of-bounds index is a safe no-op
        assertEquals(trips, trips.navigateToIndex(99))
    }
}
