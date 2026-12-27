package com.example

import com.example.domain.PermissionStatusSnapshot
import com.example.domain.TrustCenterContent
import com.example.domain.TrustPermissionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrustCenterContentTest {

    @Test
    fun permissionSnapshotCountsAndFormatsSummary() {
        val empty = PermissionStatusSnapshot()
        assertEquals(0, empty.activeCount)
        assertEquals("0 of 5 optional permissions active", empty.summaryLabel)

        val partial = PermissionStatusSnapshot(
            usageGranted = true,
            calendarGranted = true,
            notificationsGranted = true
        )
        assertEquals(3, partial.activeCount)
        assertEquals("3 of 5 optional permissions active", partial.summaryLabel)
        assertTrue(partial.isGranted(TrustPermissionKind.USAGE_ACCESS))
        assertTrue(partial.isGranted(TrustPermissionKind.CALENDAR_READ))
        assertFalse(partial.isGranted(TrustPermissionKind.ACCESSIBILITY_SHIELD))
        assertFalse(partial.isGranted(TrustPermissionKind.CAMERA))
    }

    @Test
    fun promisesAndLegalSectionsAreComplete() {
        assertTrue(TrustCenterContent.privacyPromises.size >= 4)
        assertTrue(TrustCenterContent.privacyPolicySections.size >= 4)
        assertTrue(TrustCenterContent.termsOfUseSections.size >= 4)

        TrustCenterContent.privacyPolicySections.forEach { section ->
            assertTrue(section.heading.isNotBlank())
            assertTrue(section.body.isNotBlank())
        }
        TrustCenterContent.termsOfUseSections.forEach { section ->
            assertTrue(section.heading.isNotBlank())
            assertTrue(section.body.isNotBlank())
        }
    }

    @Test
    fun feedbackMailBodyIncludesNonPiiDeviceContextOnly() {
        val body = TrustCenterContent.buildFeedbackMailBody(
            appVersion = "1.0",
            sdkInt = 35,
            manufacturer = "Google",
            model = "Pixel 9"
        )
        assertTrue(body.contains("App version: 1.0"))
        assertTrue(body.contains("Android API: 35"))
        assertTrue(body.contains("Device: Google Pixel 9"))
    }
}
