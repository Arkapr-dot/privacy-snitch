package com.privacysnitch.app

import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.ByteBuffer

private const val IPV4_HEADER = 20
private const val UDP_HEADER = 8
internal const val DNS_HEADER = 12
private const val PROTOCOL_UDP = 17
private const val DNS_PORT = 53

/** A DNS question taken from one IPv4 UDP packet. */
internal class DnsQuery(val source: InetSocketAddress, val destination: InetSocketAddress, val payload: ByteArray) {
    /** Null when the question is malformed. The query is still forwarded unchanged. */
    val domain: String? = questionName(payload)
}

/** Returns null for everything that is not a complete DNS query over IPv4 UDP. */
internal fun parseDnsQuery(packet: ByteArray, length: Int): DnsQuery? {
    if (length < IPV4_HEADER || packet[0].toInt() shr 4 != 4) return null
    val buffer = ByteBuffer.wrap(packet, 0, length)
    val header = (packet[0].toInt() and 0x0F) * 4
    val total = buffer.getShort(2).toInt() and 0xFFFF
    val fragment = buffer.getShort(6).toInt() and 0x3FFF // More-fragments flag and offset.
    if (header < IPV4_HEADER || total > length || fragment != 0 || packet[9].toInt() != PROTOCOL_UDP) return null
    if (total < header + UDP_HEADER + DNS_HEADER) return null
    val sourcePort = buffer.getShort(header).toInt() and 0xFFFF
    val destinationPort = buffer.getShort(header + 2).toInt() and 0xFFFF
    val udpLength = buffer.getShort(header + 4).toInt() and 0xFFFF
    if (destinationPort != DNS_PORT || udpLength < UDP_HEADER + DNS_HEADER || header + udpLength > total) return null
    val payload = packet.copyOfRange(header + UDP_HEADER, header + udpLength)
    if (payload[2].toInt() and 0x80 != 0) return null // A response, not a query.
    return DnsQuery(
        InetSocketAddress(InetAddress.getByAddress(packet.copyOfRange(12, 16)), sourcePort),
        InetSocketAddress(InetAddress.getByAddress(packet.copyOfRange(16, 20)), destinationPort),
        payload
    )
}

private fun questionName(dns: ByteArray): String? {
    if (ByteBuffer.wrap(dns).getShort(4).toInt() == 0) return null
    val labels = mutableListOf<String>()
    var position = DNS_HEADER
    while (position < dns.size) {
        val size = dns[position].toInt() and 0xFF
        if (size == 0) return labels.joinToString(".").lowercase().ifEmpty { null }
        if (size > 63 || position + size >= dns.size) return null
        labels += String(dns, position + 1, size, Charsets.US_ASCII)
        position += size + 1
    }
    return null
}

/** Wraps a DNS answer so that it looks like a reply from the server the app asked. */
internal fun DnsQuery.reply(answer: ByteArray): ByteArray {
    val total = IPV4_HEADER + UDP_HEADER + answer.size
    val packet = ByteBuffer.allocate(total)
    packet.put(0x45).put(0).putShort(total.toShort()).putShort(0).putShort(0x4000) // Do not fragment.
    packet.put(64).put(PROTOCOL_UDP.toByte()).putShort(0)
    packet.put(destination.address.address).put(source.address.address)
    packet.putShort(10, headerChecksum(packet.array()))
    packet.putShort(destination.port.toShort()).putShort(source.port.toShort())
    packet.putShort((UDP_HEADER + answer.size).toShort()).putShort(0) // IPv4 allows UDP without a checksum.
    packet.put(answer)
    // The system resolver may use its own ID, but the app expects the one it sent.
    packet.put(IPV4_HEADER + UDP_HEADER, payload[0]).put(IPV4_HEADER + UDP_HEADER + 1, payload[1])
    return packet.array()
}

/** The question repeated back with the "server failure" code, so apps do not wait for a timeout. */
internal fun DnsQuery.failure(): ByteArray {
    val answer = payload.copyOf()
    answer[2] = (answer[2].toInt() or 0x80).toByte()
    answer[3] = 2
    return reply(answer)
}

private fun headerChecksum(packet: ByteArray): Short {
    val buffer = ByteBuffer.wrap(packet)
    var sum = 0
    for (offset in 0 until IPV4_HEADER step 2) sum += buffer.getShort(offset).toInt() and 0xFFFF
    while (sum shr 16 != 0) sum = (sum and 0xFFFF) + (sum shr 16)
    return sum.inv().toShort()
}
