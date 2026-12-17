package com.vutaride.app

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AtomicFileInstallerTest {
    @Test fun replacesExistingFileAfterValidation() {
        val directory = Files.createTempDirectory("vutaride-atomic-ok").toFile()
        try {
            val target = File(directory, "map.mbtiles").apply { writeText("old-good-map") }
            val staged = File(directory, "map.mbtiles.part").apply { writeText("new-good-map") }

            AtomicFileInstaller.install(staged, target) { it.readText() == "new-good-map" }

            assertEquals("new-good-map", target.readText())
            assertFalse(staged.exists())
            assertEquals(listOf("map.mbtiles"), directory.list()?.sorted())
        } finally { directory.deleteRecursively() }
    }

    @Test fun restoresPreviousFileWhenValidationFails() {
        val directory = Files.createTempDirectory("vutaride-atomic-rollback").toFile()
        try {
            val target = File(directory, "map.mbtiles").apply { writeText("old-good-map") }
            val staged = File(directory, "map.mbtiles.part").apply { writeText("corrupt-map") }

            val error = runCatching {
                AtomicFileInstaller.install(staged, target) { it.readText() == "valid-map" }
            }.exceptionOrNull()

            assertTrue(error is IllegalStateException)
            assertEquals("old-good-map", target.readText())
            assertFalse(staged.exists())
            assertEquals(listOf("map.mbtiles"), directory.list()?.sorted())
        } finally { directory.deleteRecursively() }
    }

    @Test fun refusesStagedFileOutsideDestinationDirectory() {
        val parent = Files.createTempDirectory("vutaride-atomic-parent").toFile()
        val other = Files.createTempDirectory("vutaride-atomic-other").toFile()
        try {
            val staged = File(other, "map.part").apply { writeText("map") }
            val target = File(parent, "map.mbtiles")
            val error = runCatching { AtomicFileInstaller.install(staged, target) { true } }.exceptionOrNull()
            assertTrue(error is IllegalArgumentException)
            assertFalse(target.exists())
        } finally {
            parent.deleteRecursively()
            other.deleteRecursively()
        }
    }
}
