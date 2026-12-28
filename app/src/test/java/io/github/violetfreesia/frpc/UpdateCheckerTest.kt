package io.github.violetfreesia.frpc

import io.github.violetfreesia.frpc.data.VersionComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun detectsNewerFrpCoreVersionEvenWhenAppVersionMatches() {
        assertTrue(
            VersionComparator.isNewerRelease(
                currentAppVersion = "1.2.0",
                currentFrpVersion = "0.72.1",
                remoteTag = "v1.2.0-frp0.73.0",
                remoteTitle = "v1.2.0 (frpc v0.73.0)",
            )
        )
    }

    @Test
    fun detectsNewerAppVersionEvenWhenFrpVersionMatches() {
        assertTrue(
            VersionComparator.isNewerRelease(
                currentAppVersion = "1.2.0",
                currentFrpVersion = "0.72.1",
                remoteTag = "v1.3.0-frp0.72.1",
            )
        )
    }

    @Test
    fun returnsFalseWhenBothVersionsMatchOrAreOlder() {
        assertFalse(
            VersionComparator.isNewerRelease(
                currentAppVersion = "1.2.0",
                currentFrpVersion = "0.72.1",
                remoteTag = "v1.2.0-frp0.72.1",
            )
        )
        assertEquals(0, VersionComparator.compareSemver("v0.72.1", "0.72.1"))
    }
}
