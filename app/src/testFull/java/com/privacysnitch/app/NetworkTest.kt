package com.privacysnitch.app

import java.nio.ByteBuffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkTest {
    private fun dns(name: String): ByteArray {
        val question = name.split('.').fold(ByteArray(0)) { bytes, label -> bytes + label.length.toByte() + label.toByteArray() }
        return byteArrayOf(0x12, 0x34, 1, 0, 0, 1, 0, 0, 0, 0, 0, 0) + question + byteArrayOf(0, 0, 1, 0, 1)
    }

    private fun packet(payload: ByteArray, port: Int = 53, protocol: Int = 17, fragment: Int = 0): ByteArray =
        ByteBuffer.allocate(28 + payload.size)
            .put(0x45).put(0).putShort((28 + payload.size).toShort()).putShort(7).putShort(fragment.toShort())
            .put(64).put(protocol.toByte()).putShort(0)
            .put(byteArrayOf(10, 111, (222).toByte(), 1)).put(byteArrayOf(10, 111, (222).toByte(), 2))
            .putShort(40000.toShort()).putShort(port.toShort()).putShort((8 + payload.size).toShort()).putShort(0)
            .put(payload).array()

    @Test
    fun queryIsReadWithItsNameAndPorts() {
        val bytes = packet(dns("Ads.Example.com"))
        val query = checkNotNull(parseDnsQuery(bytes, bytes.size))
        assertEquals("ads.example.com", query.domain)
        assertEquals(40000, query.source.port)
        assertEquals("10.111.222.2", query.destination.address.hostAddress)
        assertArrayEquals(dns("Ads.Example.com"), query.payload)
    }

    @Test
    fun otherAndBrokenPacketsAreIgnored() {
        val query = dns("example.com")
        val response = query.copyOf().also { it[2] = 0x81.toByte() }
        for (bytes in listOf(packet(query, port = 443), packet(query, protocol = 6), packet(query, fragment = 0x2000), packet(response))) {
            assertNull(parseDnsQuery(bytes, bytes.size))
        }
        val whole = packet(query)
        for (length in 0 until whole.size) assertNull(parseDnsQuery(whole, length))
        // A label that runs past the end hides the name, but the question is still passed on.
        val broken = packet(query.copyOf().also { it[12] = 60 })
        assertNull(checkNotNull(parseDnsQuery(broken, broken.size)).domain)
    }

    @Test
    fun replyGoesBackToTheAppWithItsOwnIdAndAValidHeader() {
        val bytes = packet(dns("example.com"))
        val query = checkNotNull(parseDnsQuery(bytes, bytes.size))
        val answer = dns("example.com").also { it[0] = 9; it[1] = 9; it[2] = 0x81.toByte() }
        val reply = ByteBuffer.wrap(query.reply(answer))
        assertEquals(reply.capacity(), reply.getShort(2).toInt())
        assertEquals(listOf(10, 111, 222, 1), (16..19).map { reply.get(it).toInt() and 0xFF })
        assertEquals(53, reply.getShort(20).toInt())
        assertEquals(40000, reply.getShort(22).toInt() and 0xFFFF)
        assertEquals(0x1234, reply.getShort(28).toInt())
        var sum = (0 until 20 step 2).sumOf { reply.getShort(it).toInt() and 0xFFFF }
        while (sum shr 16 != 0) sum = (sum and 0xFFFF) + (sum shr 16)
        assertEquals(0xFFFF, sum)
        val failure = query.failure()
        assertEquals(2, failure[31].toInt() and 0x0F)
        assertTrue(failure[30].toInt() and 0x80 != 0)
    }

    @Test
    fun servicesMatchWholeLabelsOnly() {
        assertEquals("Google", knownService("stats.g.doubleclick.net")?.operator)
        assertEquals(ServiceKind.ADS, knownService("doubleclick.net")?.kind)
        assertNull(knownService("notdoubleclick.net"))
        assertNull(knownService("example.com"))
    }

    @Test
    fun comparisonNeverTurnsAMissingStatementIntoAFinding() {
        val ad = listOf(DomainLookups("app", "doubleclick.net", 1))
        val reported = publisherCatalog.getValue("com.spotify.music")
        val absent = reported.filter { it.category != PublisherCategory.ACTIVITY }
            .map { it.copy(outcome = EvidenceOutcome.EXPLICITLY_ABSENT) }
        assertNull(compareAds(listOf(DomainLookups("app", "example.com", 1)), absent, false))
        assertEquals(AdComparison.NO_STATEMENT, compareAds(ad, emptyList(), false))
        assertEquals(AdComparison.MATCHES_STATEMENT, compareAds(ad, reported, false))
        assertEquals(AdComparison.DIFFERS, compareAds(ad, absent, false))
        assertEquals(AdComparison.OPENS_ANY_WEB, compareAds(ad, absent, true))
    }

    @Test
    fun sharedAndUnknownOwnersStayApart() {
        val lookups = listOf(DomainLookups(null, "y.com", 1), DomainLookups("a", "x.com", 2), DomainLookups("uid:1000", "z.com", 9))
        val owners = domainOwners(lookups) { it ?: "?" }
        assertEquals(listOf("uid:1000", "a", null), owners.map { it.key })
        assertEquals(listOf(null, "a", null), owners.map { it.packageName })
        assertEquals("one", ownerKey(10001, listOf("one")) { false })
        assertEquals("uid:10001", ownerKey(10001, listOf("one")) { true })
        assertEquals("uid:1000", ownerKey(1000, listOf("one", "two")) { false })
    }

    @Test
    fun adLookupsDifferOnlyFromAStatementThatRulesAdsOut() {
        fun compare(packageName: String) =
            compareAds(listOf(DomainLookups("app", "doubleclick.net", 1)), publisherCatalog[packageName].orEmpty(), opensAnyWeb = false)
        assertEquals(AdComparison.DIFFERS, compare("cz.chmu.pocasi"))
        assertEquals(AdComparison.MATCHES_STATEMENT, compare("com.duolingo"))
        // The bank's document mentions only its own offers, so it says nothing about third-party ads.
        assertEquals(AdComparison.NO_STATEMENT, compare("cz.fio.sb2"))
    }

    @Test
    fun policyAdditionUsesOnlySupportedMarkdown() = assertPlainPolicy("src/full/res/raw/privacy_policy_network.md")
}
