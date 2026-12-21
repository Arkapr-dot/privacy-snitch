package com.privacysnitch.app

import android.Manifest.permission
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class PermissionReviewTest {
    private fun grant(name: String, value: Boolean?, implicit: Boolean? = false) =
        PermissionGrant(name, value, implicit)

    @Test
    fun approximateGrantDoesNotInventAStatusForPreciseLocation() {
        val grants = listOf(
            grant(permission.ACCESS_COARSE_LOCATION, true),
            grant(permission.ACCESS_FINE_LOCATION, null)
        )
        val access = summarizeSensitiveAccess(grants, 34, 34).single()
        assertEquals(R.string.review_location_scope_unknown, access.grantedLabel)
        assertTrue(access.hasUnknownState)
    }

    @Test
    fun photoSelectionIsPartialAndCompatibilityGrantHasUnknownScope() {
        val selected = listOf(
            grant(PermissionNames.READ_MEDIA_IMAGES, false),
            grant(PermissionNames.READ_MEDIA_VIDEO, false),
            grant(PermissionNames.READ_MEDIA_VISUAL_USER_SELECTED, true)
        )
        assertEquals(
            R.string.review_selected_media,
            summarizeSensitiveAccess(selected, 34, 34).single().grantedLabel
        )
        val compatibility = listOf(
            grant(PermissionNames.READ_MEDIA_IMAGES, true),
            grant(PermissionNames.READ_MEDIA_VISUAL_USER_SELECTED, true, implicit = true)
        )
        assertEquals(
            R.string.review_media_scope_unclear,
            summarizeSensitiveAccess(compatibility, 34, 33).single().grantedLabel
        )
    }

    @Test
    fun mediaChecksRespectPlatformTargetAndSeparateImagesFromVideos() {
        val legacy = grant(permission.READ_EXTERNAL_STORAGE, true)
        val photos = grant(PermissionNames.READ_MEDIA_IMAGES, true)
        val videos = grant(PermissionNames.READ_MEDIA_VIDEO, false)
        val selection = grant(PermissionNames.READ_MEDIA_VISUAL_USER_SELECTED, false)
        assertEquals(R.string.review_legacy_storage, summarizeSensitiveAccess(listOf(legacy), 33, 32).single().grantedLabel)
        assertTrue(summarizeSensitiveAccess(listOf(legacy), 33, 33).isEmpty())
        assertEquals(
            R.string.review_photos,
            summarizeSensitiveAccess(listOf(photos, selection.copy(granted = true)), 34, 34)
                .single().grantedLabel
        )
        for (api in listOf(33, 34)) {
            assertEquals(
                R.string.review_photos,
                summarizeSensitiveAccess(listOf(photos, videos, selection), api, 34).single().grantedLabel
            )
        }
    }

    @Test
    fun onlyGrantedNearbyDevicePermissionsQualifyForBluetoothFinding() {
        assertTrue(summarizeSensitiveAccess(listOf(grant(permission.BLUETOOTH, true)), 34, 32).isEmpty())
        for (name in listOf(PermissionNames.BLUETOOTH_SCAN, PermissionNames.BLUETOOTH_CONNECT, PermissionNames.BLUETOOTH_ADVERTISE)) {
            assertTrue(summarizeSensitiveAccess(listOf(grant(name, true)), 30, 30).isEmpty())
            assertEquals(R.string.review_bluetooth, summarizeSensitiveAccess(listOf(grant(name, true)), 31, 31).single().grantedLabel)
            assertEquals(null, summarizeSensitiveAccess(listOf(grant(name, false)), 31, 31).single().grantedLabel)
        }
    }

    @Test
    fun replacingOnePackageUpdatesFindingsAndUnknownCountWithoutChangingScanTime() {
        val chrome = AnalyzableApp("com.android.chrome", "Chrome")
        val clock = AnalyzableApp("test.clock", "Clock")
        val whenScanned = Instant.EPOCH
        val oldChrome = buildAppReview(chrome, listOf(grant(permission.CAMERA, null)), 34, 34)
        val clockReview = buildAppReview(clock, emptyList(), 34, 34)
        val original = ScanSnapshot(listOf(oldChrome, clockReview), whenScanned)
        val granted = buildAppReview(chrome, listOf(grant(permission.CAMERA, true)), 34, 34)
        val updated = original.withPackage(chrome.packageName, granted)
        assertEquals(1, original.unknownPermissions)
        assertEquals(0, updated.unknownPermissions)
        assertFalse(original.reviews.first().hasSensitiveGrant)
        assertTrue(updated.reviews.first().hasSensitiveGrant)
        assertEquals(clockReview, updated.reviews.last())
        assertEquals(whenScanned, updated.completedAt)
        val removed = updated.withPackage(chrome.packageName, null)
        assertEquals(listOf(clockReview), removed.reviews)
        assertTrue(removed.publisherOverview.coverage(PublisherCategory.BROWSING).matches.isEmpty())
    }

    @Test
    fun publisherSummaryKeepsConditionAndExcludesExplicitAbsence() {
        val chrome = AnalyzableApp("com.android.chrome", "Chrome")
        val finding = publisherCatalog.getValue(chrome.packageName).single()
        assertEquals(R.string.finding_chrome_sync_short, finding.shortReason)
        assertTrue(finding.source.url.contains("/165139?"))
        val excluded = finding.copy(outcome = EvidenceOutcome.EXPLICITLY_ABSENT)
        val catalog = PrivacyOverview(listOf(chrome), mapOf(chrome.packageName to listOf(excluded)))
        assertTrue(catalog.apps.single().summaryFindings().isEmpty())
        assertEquals(1, catalog.coverage(PublisherCategory.BROWSING).evaluatedCount)
        assertTrue(catalog.coverage(PublisherCategory.BROWSING).matches.isEmpty())
    }

    @Test
    fun personalDataPermissionsCountAsSensitive() {
        val expected = mapOf(
            permission.READ_SMS to R.string.review_sms,
            permission.READ_CALL_LOG to R.string.review_call_log,
            permission.READ_PHONE_STATE to R.string.review_phone,
            permission.READ_CALENDAR to R.string.review_calendar,
            permission.BODY_SENSORS to R.string.review_body
        )
        for ((name, label) in expected) {
            assertEquals(label, summarizeSensitiveAccess(listOf(grant(name, true)), 34, 34).single().grantedLabel)
            assertEquals(null, summarizeSensitiveAccess(listOf(grant(name, false)), 34, 34).single().grantedLabel)
        }
    }

    @Test
    fun sentLayerSaysWhenItCoversOnlyWifiOrSeveralApps() {
        fun ready(sent: Long, shared: Boolean) =
            DataUsageState.Ready(DataUsage(sent, 0, 0), includesMobile = false, sharedUid = shared).evidence()
        assertEquals(SentEvidence.NothingRecorded(wifiOnly = true), ready(0, shared = false))
        assertEquals(SentEvidence.Volume(3, wifiOnly = true, sharedUid = true), ready(3, shared = true))
    }

    @Test
    fun settingsSwitchDecidesSpecialAccessAndUnreadableSwitchStaysUnknown() {
        fun special(flag: Boolean?, switch: AccessSwitch) =
            resolveGrant(flag, specialAccess = true, legacyTarget = false, switch = switch)
        assertEquals(true, special(false, AccessSwitch.ON))
        assertEquals(false, special(true, AccessSwitch.OFF))
        assertEquals(false, special(false, AccessSwitch.DEFAULT))
        assertEquals(true, special(true, AccessSwitch.DEFAULT))
        for (flag in listOf(true, false)) {
            assertEquals(null, special(flag, AccessSwitch.UNREADABLE))
            assertEquals(null, special(flag, AccessSwitch.NONE))
        }
        assertEquals(false, resolveGrant(false, specialAccess = false, legacyTarget = false, switch = AccessSwitch.NONE))
    }

    @Test
    fun appsForOldAndroidKeepTheGrantFlagAfterTheUserTurnsAccessOff() {
        fun legacy(switch: AccessSwitch) = resolveGrant(true, specialAccess = false, legacyTarget = true, switch = switch)
        assertEquals(false, legacy(AccessSwitch.OFF))
        assertEquals(true, legacy(AccessSwitch.ON))
        assertEquals(null, legacy(AccessSwitch.UNREADABLE))
        assertEquals(true, legacy(AccessSwitch.NONE))
    }

    @Test
    fun everyHealthConnectPermissionCountsAndIsUnknownBeforeAndroid14() {
        val sleep = "android.permission.health.READ_SLEEP"
        assertEquals(null, resolveHealthGrant(sleep, granted = false, sdk = 33))
        assertEquals(false, resolveHealthGrant(sleep, granted = false, sdk = 34))
        assertEquals(false, resolveHealthGrant(permission.CAMERA, granted = false, sdk = 33))
        for (name in listOf(sleep, "android.permission.health.WRITE_MENSTRUATION")) {
            assertEquals(R.string.review_health, summarizeSensitiveAccess(listOf(grant(name, true)), 34, 34).single().grantedLabel)
        }
        assertTrue(summarizeSensitiveAccess(listOf(grant("android.permission.health.START_ONBOARDING", true)), 36, 36).isEmpty())
    }

    @Test
    fun accountsAudioAllFilesAndNearbyAccessAreNotOverlooked() {
        val expected = mapOf(
            permission.GET_ACCOUNTS to R.string.review_accounts,
            permission.PACKAGE_USAGE_STATS to R.string.review_usage,
            PermissionNames.READ_MEDIA_AUDIO to R.string.review_audio_files,
            PermissionNames.MANAGE_EXTERNAL_STORAGE to R.string.review_all_files,
            PermissionNames.NEARBY_WIFI_DEVICES to R.string.review_nearby
        )
        for ((name, label) in expected) {
            assertEquals(name, label, summarizeSensitiveAccess(listOf(grant(name, true)), 34, 34).single().grantedLabel)
        }
    }

    @Test
    fun backgroundLocationIsPartOfTheLocationSummary() {
        val background = grant(PermissionNames.ACCESS_BACKGROUND_LOCATION, true)
        val fine = grant(permission.ACCESS_FINE_LOCATION, true)
        val coarse = grant(permission.ACCESS_COARSE_LOCATION, true)
        fun label(vararg grants: PermissionGrant) = summarizeSensitiveAccess(grants.toList(), 34, 34).single().grantedLabel
        assertEquals(R.string.review_precise_location_background, label(fine, coarse, background))
        assertEquals(R.string.review_approximate_location_background, label(coarse, background))
        assertEquals(R.string.review_precise_location, label(fine, coarse, background.copy(granted = false)))
    }

    @Test
    fun enabledServicesCountOnlyForTheirOwnAppAndUnreadableStaysUnknown() {
        val app = AnalyzableApp("test.reader", "Reader")
        val services = EnabledServices(accessibility = setOf("test.reader"), notifications = emptySet())
        val review = buildAppReview(app, emptyList(), 34, 34, services.accessFor(app.packageName))
        assertEquals(HomeAccessGroup.GRANTED, review.homeAccessGroup())
        assertEquals(PermissionCategory.ACCESSIBILITY, review.enabledServices().single().category)
        assertTrue(services.accessFor("test.other").isEmpty())
        val unread = buildAppReview(app, emptyList(), 34, 34, EnabledServices(null, emptySet()).accessFor(app.packageName))
        assertEquals(HomeAccessGroup.UNKNOWN, unread.homeAccessGroup())
    }

    @Test
    fun dataUsageAddsUpOnlyTheChosenAppAndSeparatesBackground() {
        val samples = listOf(
            DataUsageSample(uid = 10, sent = 5, received = 50, foreground = true),
            DataUsageSample(uid = 10, sent = 7, received = 70, foreground = false),
            DataUsageSample(uid = 11, sent = 900, received = 900, foreground = false)
        )
        assertEquals(DataUsage(sent = 12, received = 120, sentInBackground = 7), summarizeDataUsage(10, samples))
        assertEquals(DataUsage(0, 0, 0), summarizeDataUsage(12, samples))
    }

    @Test
    fun sentLayerSeparatesNotCheckedFromNothingRecorded() {
        fun ready(sent: Long, received: Long) =
            DataUsageState.Ready(DataUsage(sent, received, 0), includesMobile = true, sharedUid = false).evidence()
        fun volume(sent: Long) = SentEvidence.Volume(sent, wifiOnly = false, sharedUid = false)
        assertEquals(SentEvidence.NotChecked, DataUsageState.AccessNeeded.evidence())
        assertEquals(SentEvidence.Unavailable, DataUsageState.Failed.evidence())
        assertEquals(SentEvidence.NothingRecorded(wifiOnly = false), ready(0, 0))
        assertEquals(volume(0), ready(0, 5))
        assertEquals(volume(7), ready(7, 5))
    }

    @Test
    fun everyCatalogEntryKeepsItsSource() {
        val sources = publisherCatalog.values.flatten().map { it.source } +
            publisherAccessCatalog.values.flatten().map { it.source } +
            publisherDataCatalog.values.flatten().map { it.source }
        for (source in sources) {
            assertTrue(source.url.startsWith("https://"))
            assertTrue(source.passage.isNotBlank())
            assertTrue(source.documentDate == null || source.documentDate <= source.verifiedOn)
        }
    }
}
