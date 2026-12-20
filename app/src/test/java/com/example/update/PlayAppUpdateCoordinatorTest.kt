package com.example.update

import com.example.model.AppReleaseConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayAppUpdateCoordinatorTest {

    @Test
    fun `maintenanceMode takes highest precedence and blocks app`() {
        val directive = PlayAppUpdateCoordinator.evaluateUpdateDirective(
            currentVersionCode = 10,
            remoteConfig = AppReleaseConfig(
                minSupportedVersionCode = 1,
                latestVersionCode = 12,
                maintenanceMode = true,
                maintenanceTitle = "Upgrade Window",
                maintenanceMessage = "Back in 10 minutes."
            ),
            playAvailableVersionCode = 12,
            playUpdateAvailable = true,
            playImmediateAllowed = true,
            playFlexibleAllowed = true,
            playUpdateInProgress = false,
            playUpdateDownloaded = false
        )

        assertTrue(directive is AppUpdateDirective.MaintenanceBlocking)
        val blocking = directive as AppUpdateDirective.MaintenanceBlocking
        assertEquals("Upgrade Window", blocking.title)
        assertEquals("Back in 10 minutes.", blocking.message)
    }

    @Test
    fun `downloaded flexible update prompts restart to install`() {
        val directive = PlayAppUpdateCoordinator.evaluateUpdateDirective(
            currentVersionCode = 5,
            remoteConfig = AppReleaseConfig(minSupportedVersionCode = 1, latestVersionCode = 6),
            playAvailableVersionCode = 6,
            playUpdateAvailable = true,
            playImmediateAllowed = true,
            playFlexibleAllowed = true,
            playUpdateInProgress = false,
            playUpdateDownloaded = true
        )

        assertEquals(AppUpdateDirective.FlexibleUpdateReadyToInstall, directive)
    }

    @Test
    fun `stalled immediate update resumes immediately`() {
        val directive = PlayAppUpdateCoordinator.evaluateUpdateDirective(
            currentVersionCode = 5,
            remoteConfig = AppReleaseConfig(minSupportedVersionCode = 1, latestVersionCode = 6),
            playAvailableVersionCode = 6,
            playUpdateAvailable = false,
            playImmediateAllowed = true,
            playFlexibleAllowed = false,
            playUpdateInProgress = true,
            playUpdateDownloaded = false
        )

        assertEquals(AppUpdateDirective.ResumeImmediateUpdateInProgress, directive)
    }

    @Test
    fun `version below minSupportedVersionCode requires mandatory immediate Play update`() {
        val directive = PlayAppUpdateCoordinator.evaluateUpdateDirective(
            currentVersionCode = 2,
            remoteConfig = AppReleaseConfig(
                minSupportedVersionCode = 4,
                latestVersionCode = 5,
                recommendedUpdateMode = "FLEXIBLE",
                playStorePackageName = "com.aistudio.emokart.xkqtzm"
            ),
            playAvailableVersionCode = 5,
            playUpdateAvailable = true,
            playImmediateAllowed = true,
            playFlexibleAllowed = true,
            playUpdateInProgress = false,
            playUpdateDownloaded = false
        )

        assertTrue(directive is AppUpdateDirective.MandatoryImmediateUpdate)
        val mandatory = directive as AppUpdateDirective.MandatoryImmediateUpdate
        assertEquals(4, mandatory.minSupportedVersionCode)
        assertEquals(5, mandatory.latestVersionCode)
        assertTrue(mandatory.canLaunchPlayImmediate)
        assertEquals("com.aistudio.emokart.xkqtzm", mandatory.playStorePackageName)
    }

    @Test
    fun `remote IMMEDIATE mode with newer version forces mandatory update even above minSupported`() {
        val directive = PlayAppUpdateCoordinator.evaluateUpdateDirective(
            currentVersionCode = 4,
            remoteConfig = AppReleaseConfig(
                minSupportedVersionCode = 4,
                latestVersionCode = 5,
                recommendedUpdateMode = "IMMEDIATE"
            ),
            playAvailableVersionCode = 0,
            playUpdateAvailable = false,
            playImmediateAllowed = false,
            playFlexibleAllowed = false,
            playUpdateInProgress = false,
            playUpdateDownloaded = false
        )

        assertTrue(directive is AppUpdateDirective.MandatoryImmediateUpdate)
        val mandatory = directive as AppUpdateDirective.MandatoryImmediateUpdate
        assertFalse(mandatory.canLaunchPlayImmediate)
    }

    @Test
    fun `legacy Play App Signing build triggers flexible recovery prompt when latestVersionCode exceeds current`() {
        val directive = PlayAppUpdateCoordinator.evaluateUpdateDirective(
            currentVersionCode = 3,
            remoteConfig = AppReleaseConfig(
                minSupportedVersionCode = 1,
                latestVersionCode = 5,
                recommendedUpdateMode = "FLEXIBLE",
                playRecoveryPromptEnabled = true
            ),
            playAvailableVersionCode = 0,
            playUpdateAvailable = false,
            playImmediateAllowed = false,
            playFlexibleAllowed = false,
            playUpdateInProgress = false,
            playUpdateDownloaded = false
        )

        assertTrue(directive is AppUpdateDirective.FlexibleUpdateAvailable)
        val flex = directive as AppUpdateDirective.FlexibleUpdateAvailable
        assertEquals(5, flex.latestVersionCode)
        assertFalse(flex.canLaunchPlayFlexible)
    }

    @Test
    fun `NONE update mode suppresses non-mandatory prompt when build meets minSupported`() {
        val directive = PlayAppUpdateCoordinator.evaluateUpdateDirective(
            currentVersionCode = 3,
            remoteConfig = AppReleaseConfig(
                minSupportedVersionCode = 2,
                latestVersionCode = 5,
                recommendedUpdateMode = "NONE",
                playRecoveryPromptEnabled = true
            ),
            playAvailableVersionCode = 5,
            playUpdateAvailable = true,
            playImmediateAllowed = true,
            playFlexibleAllowed = true,
            playUpdateInProgress = false,
            playUpdateDownloaded = false
        )

        assertEquals(AppUpdateDirective.UpToDate, directive)
    }

    @Test
    fun `current build matching latestVersionCode is UpToDate`() {
        val directive = PlayAppUpdateCoordinator.evaluateUpdateDirective(
            currentVersionCode = 7,
            remoteConfig = AppReleaseConfig(
                minSupportedVersionCode = 1,
                latestVersionCode = 7,
                recommendedUpdateMode = "FLEXIBLE"
            ),
            playAvailableVersionCode = 7,
            playUpdateAvailable = false,
            playImmediateAllowed = false,
            playFlexibleAllowed = false,
            playUpdateInProgress = false,
            playUpdateDownloaded = false
        )

        assertEquals(AppUpdateDirective.UpToDate, directive)
    }
}
