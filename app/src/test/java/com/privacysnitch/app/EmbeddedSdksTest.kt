package com.privacysnitch.app

import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EmbeddedSdksTest {
    @Test
    fun definedClassIsFoundByPrefix() {
        val code = dex(defined = listOf("La/A;", "Lcom/adjust/sdk/Adjust;", "Lz/Z;"))
        assertEquals(setOf(KnownSdk.ADJUST), sdksInDex(code))
    }

    @Test
    fun mentionedClassIsNotEnough() {
        val code = dex(defined = listOf("La/A;"), mentioned = listOf("Lcom/adjust/sdk/Adjust;"))
        assertEquals(emptySet<KnownSdk>(), sdksInDex(code))
    }

    @Test
    fun definedClassIsFoundBehindMentionedOnes() {
        val code = dex(
            defined = listOf("Lcom/facebook/appevents/Z;"),
            mentioned = listOf("Lcom/facebook/appevents/A;", "Lcom/facebook/appevents;")
        )
        assertEquals(setOf(KnownSdk.META_EVENTS), sdksInDex(code))
    }

    @Test
    fun similarNamesDoNotMatch() {
        val names = listOf(
            "Lcom/adjust/sdkother/A;", "Lcom/facebook/login/LoginManager;",
            "Lcom/google/android/gms/ads/identifier/AdvertisingIdClient;"
        )
        assertEquals(emptySet<KnownSdk>(), sdksInDex(dex(defined = names)))
        assertEquals(emptySet<KnownSdk>(), sdksInDex(dex(defined = emptyList())))
    }

    @Test
    fun everyFileInAContainerIsRead() {
        val first = dex(defined = listOf("La/A;"), version = "041")
        val second = dex(defined = listOf("Lio/branch/referral/Branch;"), version = "041", start = first.size)
        assertEquals(setOf(KnownSdk.BRANCH), sdksInDex(first + second))
    }

    @Test
    fun damagedCodeIsReportedNotTreatedAsEmpty() {
        val code = dex(defined = listOf("Lcom/adjust/sdk/Adjust;"))
        assertThrows(IOException::class.java) { sdksInDex(ByteArray(0)) }
        assertThrows(IOException::class.java) { sdksInDex(ByteArray(200)) }
        assertThrows(IOException::class.java) { sdksInDex(code.copyOf(0x74)) }
    }

    @Test
    fun containerWithTooManyFilesIsRefused() {
        val file = dex(defined = emptyList(), version = "041")
        fun container(files: Int) = ByteArray(files * file.size) { file[it % file.size] }
        assertEquals(emptySet<KnownSdk>(), sdksInDex(container(256)))
        assertThrows(IOException::class.java) { sdksInDex(container(257)) }
    }

    @Test
    fun contentThatDoesNotMatchItsStatedSizeIsRefused() {
        val content = byteArrayOf(1, 2, 3)
        assertArrayEquals(content, content.inputStream().readExactly(3))
        assertThrows(IOException::class.java) { content.inputStream().readExactly(2) }
        assertThrows(IOException::class.java) { content.inputStream().readExactly(4) }
    }

    @Test
    fun manifestComponentsRevealLibraries() {
        val components = listOf(
            "com.facebook.internal.FacebookInitProvider", "com.google.android.gms.ads.MobileAdsInitProvider",
            "com.example.MainActivity"
        )
        assertEquals(setOf(KnownSdk.META_EVENTS, KnownSdk.GOOGLE_ADS), sdksInComponents(components))
    }

    @Test
    fun settingsAreShownOnlyWhenStated() {
        val stated = mapOf(
            "com.facebook.sdk.AutoLogAppEventsEnabled" to false,
            "firebase_analytics_collection_deactivated" to true
        )
        val both = listOf(KnownSdk.META_EVENTS, KnownSdk.GOOGLE_ANALYTICS)
        assertEquals(
            listOf(
                SdkSetting(KnownSdk.META_EVENTS, R.string.sdk_setting_auto_events, false),
                SdkSetting(KnownSdk.GOOGLE_ANALYTICS, R.string.sdk_setting_collection, false)
            ),
            sdkSettings(both, stated::get)
        )
        assertEquals(emptyList<SdkSetting>(), sdkSettings(listOf(KnownSdk.ADJUST), stated::get))
    }

    /** A DEX file with only the tables the reader uses. [start] is its position in a container. */
    private fun dex(
        defined: List<String>,
        mentioned: List<String> = emptyList(),
        version: String = "035",
        start: Int = 0
    ): ByteArray {
        val names = (defined + mentioned).sorted()
        val strings = 0x78
        val types = strings + names.size * 4
        val classes = types + names.size * 4
        val text = classes + defined.size * 32
        val data = ByteBuffer.allocate(text + names.sumOf { it.length + 2 }).order(ByteOrder.LITTLE_ENDIAN)
        data.put("dex\n$version\u0000".toByteArray())
        data.putInt(0x20, data.capacity()).putInt(0x24, 0x70).putInt(0x28, 0x12345678)
        data.putInt(0x38, names.size).putInt(0x3C, start + strings)
        data.putInt(0x40, names.size).putInt(0x44, start + types)
        data.putInt(0x60, defined.size).putInt(0x64, start + classes)
        var at = text
        names.forEachIndexed { index, name ->
            data.putInt(strings + index * 4, start + at)
            data.putInt(types + index * 4, index)
            data.position(at)
            data.put(name.length.toByte()).put(name.toByteArray()).put(0)
            at += name.length + 2
        }
        defined.forEachIndexed { index, name -> data.putInt(classes + index * 32, names.indexOf(name)) }
        return data.array()
    }
}
