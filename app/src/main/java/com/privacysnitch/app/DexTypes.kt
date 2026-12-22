package com.privacysnitch.app

import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val DEX_HEADER_SIZE = 0x70
private const val DEX_ENDIAN_CONSTANT = 0x12345678
private const val CLASS_DEF_SIZE = 32

/** Real containers hold tens of files. More would let a crafted app keep the reader busy for minutes. */
private const val MAX_FILES_IN_CONTAINER = 256

/**
 * Finds which prefixes, such as "Lcom/example/sdk/", belong to classes defined in a DEX file.
 * Classes that are only mentioned do not count, because apps often mention optional libraries.
 */
internal fun definedTypePrefixes(dex: ByteArray, prefixes: Collection<String>): Set<String> {
    val found = mutableSetOf<String>()
    var start = 0
    var files = 0
    try {
        // Version 41 can hold several DEX files in one container. Their offsets are relative to the container.
        do {
            if (++files > MAX_FILES_IN_CONTAINER) throw IOException("Too many DEX files")
            val header = DexHeader(dex, start)
            for (prefix in prefixes) if (prefix !in found && header.defines(prefix)) found += prefix
            start += header.fileSize
        } while (start < dex.size && header.inContainer)
    } catch (invalid: IndexOutOfBoundsException) {
        throw IOException("Invalid DEX file", invalid)
    }
    return found
}

private class DexHeader(private val bytes: ByteArray, start: Int) {
    private val data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    val fileSize = data.getInt(start + 0x20)
    val inContainer: Boolean
    private val stringCount = data.getInt(start + 0x38)
    private val strings = data.getInt(start + 0x3C)
    private val typeCount = data.getInt(start + 0x40)
    private val types = data.getInt(start + 0x44)
    private val classes: BooleanArray

    init {
        val magic = bytes.copyOfRange(start, start + 4).toString(Charsets.US_ASCII)
        if (magic != "dex\n" || data.getInt(start + 0x28) != DEX_ENDIAN_CONSTANT || fileSize < DEX_HEADER_SIZE)
            throw IOException("Not a DEX file")
        inContainer = bytes.copyOfRange(start + 4, start + 7).toString(Charsets.US_ASCII).toIntOrNull()?.let { it >= 41 } == true
        val classCount = data.getInt(start + 0x60)
        val classDefs = data.getInt(start + 0x64)
        if (typeCount !in 0..0xFFFF || stringCount < 0 || classCount !in 0..typeCount) throw IOException("Invalid DEX file")
        classes = BooleanArray(typeCount)
        for (index in 0 until classCount) classes[data.getInt(classDefs + index * CLASS_DEF_SIZE)] = true
    }

    /** Strings are sorted and types follow their order, so matching types are next to each other. */
    fun defines(prefix: String): Boolean {
        val target = prefix.toByteArray(Charsets.US_ASCII)
        var low = 0
        var high = typeCount
        while (low < high) {
            val middle = (low + high) ushr 1
            if (compare(middle, target) < 0) low = middle + 1 else high = middle
        }
        while (low < typeCount && compare(low, target) == 0) {
            if (classes[low]) return true
            low++
        }
        return false
    }

    /** Zero when the type descriptor starts with [target]. */
    private fun compare(type: Int, target: ByteArray): Int {
        val string = data.getInt(types + type * 4)
        if (string !in 0 until stringCount) throw IOException("Invalid DEX file")
        var at = data.getInt(strings + string * 4)
        while (bytes[at] < 0) at++ // The length before the text is not needed.
        at++
        for (expected in target) {
            // Text ends with a zero byte, which sorts before every expected character.
            val difference = (bytes[at++].toInt() and 0xFF) - expected
            if (difference != 0) return difference
        }
        return 0
    }
}
