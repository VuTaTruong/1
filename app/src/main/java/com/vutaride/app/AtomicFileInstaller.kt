package com.vutaride.app

import java.io.File

/**
 * Replaces a file without discarding the previous good copy until the new file
 * has been installed and validated. Source and destination must share a folder
 * so rename operations stay on the same filesystem.
 */
internal object AtomicFileInstaller {
    fun install(stagedFile: File, destination: File, validate: (File) -> Boolean): File {
        val parent = destination.parentFile ?: error("Destination has no parent directory")
        require(parent.isDirectory || parent.mkdirs()) { "Cannot create destination directory" }
        require(stagedFile.isFile) { "Staged file does not exist" }
        require(stagedFile.canonicalFile.parentFile == parent.canonicalFile) {
            "Staged file and destination must be in the same directory"
        }

        val backup = File(parent, ".${destination.name}.${System.nanoTime()}.backup")
        var oldFileMoved = false
        var newFileInstalled = false
        try {
            if (destination.exists()) {
                check(destination.renameTo(backup)) { "Cannot preserve the existing file" }
                oldFileMoved = true
            }
            check(stagedFile.renameTo(destination)) { "Cannot install the staged file" }
            newFileInstalled = true
            check(validate(destination)) { "Installed file did not pass validation" }
            if (oldFileMoved) check(backup.delete()) { "New file installed, but backup cleanup failed: ${backup.name}" }
            return destination
        } catch (error: Exception) {
            if (newFileInstalled && destination.exists()) destination.delete()
            if (oldFileMoved && backup.exists()) {
                val restored = backup.renameTo(destination)
                if (!restored) error.addSuppressed(IllegalStateException("Could not restore previous file from ${backup.name}"))
            }
            throw error
        }
    }
}
