package me.ailinux.pocket

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class LocalModelImportWiringTest {
    private val source = File("src/main/java/me/ailinux/pocket/MainActivity.kt").readText()
    private val importBody = source.substringAfter("private fun importModel(uri: Uri)")
        .substringBefore("private fun startDownload(")

    @Test fun libraryRefreshFollowsImportCleanupOnMainThread() {
        val finalizer = importBody.substringAfter("} finally {")
        val refresh = finalizer.indexOf("if (!isFinishing && !isDestroyed) refreshLibrary()")
        assertTrue(importBody.contains("lifecycleScope.launch"))
        assertTrue(importBody.contains("withContext(Dispatchers.IO)"))
        assertTrue("Import must repaint the library after returning from the IO context", refresh >= 0)
        assertFalse("Do not render model actions while import is still busy",
            importBody.substringBefore("} finally {").contains("refreshLibrary()"))
        for (reset in listOf("transferBusy = false", "activeTransferName = null", "activePartialLabel = null")) {
            assertTrue("Reset ${reset} before rendering",
                finalizer.indexOf(reset) in 0 until refresh)
        }
    }

    @Test fun failureStillReportsAnErrorBeforeCleanup() {
        val failed = importBody.substringAfter("} catch (error: Exception) {")
            .substringBefore("} finally {")
        assertTrue(failed.contains("setDownloadUi(\"Import fehlgeschlagen\", false)"))
        assertTrue(failed.contains("showError(\"Import fehlgeschlagen\", error)"))
        val library = source.substringAfter("private fun refreshLibrary()")
            .substringBefore("private fun loadModel(")
        assertFalse("Refreshing model cards must not overwrite the transfer error",
            library.contains("setDownloadUi(") || library.contains("downloadStatus.text"))
    }
}
