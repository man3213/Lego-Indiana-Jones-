package com.example.data

import java.io.Closeable
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.util.zip.Inflater

sealed interface LegoIndianaJonesCheck {
    data class Valid(val discId: String, val title: String, val edition: String) : LegoIndianaJonesCheck
    data class Rejected(
        val reason: String,
        val detectedId: String? = null,
        val detectedTitle: String? = null
    ) : LegoIndianaJonesCheck
    data object Unknown : LegoIndianaJonesCheck
}

object LegoIndianaJonesValidator {

    /**
     * Official PSP serial IDs verified via SerialStation:
     * - LEGO Indiana Jones: The Original Adventures: ULUS-10365 (USA), ULES-01086 (EUR/AUS)
     * - LEGO Indiana Jones 2: The Adventure Continues: ULUS-10487 (USA), ULES-01370 (EUR/AUS/GER)
     */
    val ALLOWED_ID_PREFIXES = listOf("ULUS10365", "ULES01086", "ULUS10487", "ULES01370")
    private const val SECTOR_SIZE = 2048

    fun isLegoIndianaJonesFile(file: File, originalName: String = file.name): Boolean {
        return validateFile(file, originalName) is LegoIndianaJonesCheck.Valid
    }

    fun editionForId(rawId: String?): String {
        val clean = rawId?.uppercase()?.replace(Regex("[^A-Z0-9]"), "").orEmpty()
        return when {
            clean.startsWith("ULUS10487") || clean.startsWith("ULES01370") -> "Indiana Jones 2"
            clean.startsWith("ULUS10365") || clean.startsWith("ULES01086") -> "Original Adventures"
            else -> "Indiana Jones"
        }
    }

    fun validateFile(file: File, originalName: String = file.name): LegoIndianaJonesCheck {
        if (!file.exists() || file.length() < 64L) {
            return LegoIndianaJonesCheck.Rejected("File rusak atau terlalu kecil.")
        }
        return try {
            RandomAccessFile(file, "r").use { raf ->
                validateChannel(raf.channel, file.length(), originalName)
            }
        } catch (_: Exception) {
            LegoIndianaJonesCheck.Rejected("Tidak dapat membaca header file game.")
        }
    }

    /**
     * Fast pre-flight check directly on a seekable FileChannel (e.g. from SAF ContentResolver)
     * so wrong games are blocked in milliseconds before copying gigabytes of data.
     */
    fun validateChannel(ch: FileChannel, fileLength: Long, originalName: String): LegoIndianaJonesCheck {
        val ext = originalName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "iso" -> validateIsoOrCso(RandomAccessIsoReader(ch, fileLength))
            "cso" -> {
                val csoReader = CsoSectorReader.open(ch, fileLength)
                    ?: return LegoIndianaJonesCheck.Rejected("Header file .cso tidak valid atau bukan game PSP.")
                csoReader.use { validateIsoOrCso(it) }
            }
            "pbp" -> validatePbp(ch, fileLength)
            "chd" -> validateByNameFallback(originalName, "Format .chd")
            else -> LegoIndianaJonesCheck.Rejected(
                "Format .$ext tidak didukung. Hanya file LEGO Indiana Jones 1 & 2 (.iso / .cso / .pbp / .chd)."
            )
        }
    }

    private fun validateIsoOrCso(reader: SectorReader): LegoIndianaJonesCheck {
        val pvd = reader.readSector(16L)
            ?: return LegoIndianaJonesCheck.Rejected("Struktur disc ISO/CSO PSP tidak valid.")
        val type = pvd[0].toInt() and 0xFF
        val magic = ascii(pvd, 1, 5)
        if (type != 1 || magic != "CD001") {
            return LegoIndianaJonesCheck.Rejected("File ini bukan image disc PSP (ISO-9660) yang sah.")
        }

        val rootLba = readLeUInt32(pvd, 158)
        val rootLen = readLeUInt32(pvd, 166).coerceAtMost(512L * 1024L).toInt()
        if (rootLba <= 0L || rootLen <= 0) {
            return LegoIndianaJonesCheck.Rejected("Direktori root disc PSP tidak ditemukan.")
        }

        val rootEntries = readDirectory(reader, rootLba, rootLen)
        var detectedId: String? = null
        var detectedTitle: String? = null

        val umdDataEntry = rootEntries.firstOrNull { !it.isDir && it.name.equals("UMD_DATA.BIN", ignoreCase = true) }
        if (umdDataEntry != null) {
            val data = readFileSlice(reader, umdDataEntry.lba, umdDataEntry.size.coerceAtMost(128))
            if (data != null && data.isNotEmpty()) {
                val raw = ascii(data, 0, data.size).substringBefore('|').trim()
                if (raw.isNotEmpty()) {
                    detectedId = raw
                }
            }
        }

        val pspGameDir = rootEntries.firstOrNull { it.isDir && it.name.equals("PSP_GAME", ignoreCase = true) }
        if (pspGameDir != null) {
            val pspEntries = readDirectory(reader, pspGameDir.lba, pspGameDir.size.coerceAtMost(256 * 1024))
            val sfoEntry = pspEntries.firstOrNull { !it.isDir && it.name.equals("PARAM.SFO", ignoreCase = true) }
            if (sfoEntry != null && sfoEntry.size in 20..(256 * 1024)) {
                val sfoBytes = readFileSlice(reader, sfoEntry.lba, sfoEntry.size)
                if (sfoBytes != null) {
                    val info = parseParamSfo(sfoBytes)
                    if (detectedId.isNullOrBlank()) detectedId = info.discId
                    detectedTitle = info.title
                }
            }
        }

        return evaluateMetadata(detectedId, detectedTitle)
    }

    private fun validatePbp(ch: FileChannel, fileLength: Long): LegoIndianaJonesCheck {
        if (fileLength < 40L) return LegoIndianaJonesCheck.Rejected("Header file .pbp tidak valid.")
        val header = readBytesAt(ch, 0L, 40) ?: return LegoIndianaJonesCheck.Unknown
        if (header[0] != 0.toByte() || ascii(header, 1, 3) != "PBP") {
            return LegoIndianaJonesCheck.Rejected("File ini bukan paket PSP (.pbp) yang sah.")
        }
        val sfoStart = readLeUInt32(header, 8)
        val sfoEnd = readLeUInt32(header, 12)
        val sfoLen = (sfoEnd - sfoStart).toInt()
        if (sfoStart < 40L || sfoLen < 20 || sfoLen > 256 * 1024 || sfoEnd > fileLength) {
            return LegoIndianaJonesCheck.Rejected("Metadata PARAM.SFO tidak ditemukan di dalam file .pbp.")
        }
        val sfoBytes = readBytesAt(ch, sfoStart, sfoLen) ?: return LegoIndianaJonesCheck.Unknown
        val info = parseParamSfo(sfoBytes)
        return evaluateMetadata(info.discId, info.title)
    }

    private fun validateByNameFallback(originalName: String, sourceLabel: String): LegoIndianaJonesCheck {
        val norm = originalName.lowercase().replace(Regex("[^a-z0-9]"), "")
        val hasId = ALLOWED_ID_PREFIXES.firstOrNull { norm.contains(it.lowercase()) }
        val hasIndyTitle = norm.contains("lego") &&
            (norm.contains("indianajones") || norm.contains("indy")) &&
            !norm.contains("starwars") &&
            !norm.contains("batman") &&
            !norm.contains("harrypotter")
        return if (hasId != null || hasIndyTitle) {
            val isPart2 = hasId in setOf("ULUS10487", "ULES01370") ||
                norm.contains("indianajones2") ||
                norm.contains("adventurecontinues") ||
                norm.contains("neuenabenteuer")
            val displayId = when (hasId) {
                "ULES01086" -> "ULES-01086"
                "ULUS10487" -> "ULUS-10487"
                "ULES01370" -> "ULES-01370"
                else -> if (isPart2) "ULUS-10487" else "ULUS-10365"
            }
            val displayTitle = if (isPart2) {
                "LEGO Indiana Jones 2: The Adventure Continues"
            } else {
                "LEGO Indiana Jones: The Original Adventures"
            }
            LegoIndianaJonesCheck.Valid(
                discId = displayId,
                title = displayTitle,
                edition = editionForId(displayId)
            )
        } else {
            LegoIndianaJonesCheck.Rejected(
                reason = "$sourceLabel bukan LEGO Indiana Jones PSP. Kamp ini khusus IJ1 (ULUS-10365 / ULES-01086) dan IJ2 (ULUS-10487 / ULES-01370)."
            )
        }
    }

    private fun evaluateMetadata(rawId: String?, rawTitle: String?): LegoIndianaJonesCheck {
        val cleanId = rawId?.uppercase()?.replace(Regex("[^A-Z0-9]"), "").orEmpty()
        val idMatched = cleanId.isNotEmpty() && ALLOWED_ID_PREFIXES.any { cleanId.startsWith(it) }

        val cleanTitle = rawTitle?.trim().orEmpty()
        val lowerTitle = cleanTitle.lowercase()
        val isIndianaJonesTitle = lowerTitle.contains("lego") &&
            (lowerTitle.contains("indiana jones") || lowerTitle.contains("indianajones")) &&
            !lowerTitle.contains("star wars") &&
            !lowerTitle.contains("batman") &&
            !lowerTitle.contains("harry potter") &&
            !lowerTitle.contains("pirates")

        if (idMatched || isIndianaJonesTitle) {
            val isPart2 = cleanId.startsWith("ULUS10487") ||
                cleanId.startsWith("ULES01370") ||
                lowerTitle.contains("jones 2") ||
                lowerTitle.contains("adventure continues") ||
                lowerTitle.contains("neuen abenteuer")
            val displayId = rawId?.trim().takeUnless { it.isNullOrBlank() }
                ?: if (isPart2) "ULUS-10487" else "ULUS-10365"
            val displayTitle = cleanTitle.ifBlank {
                if (isPart2) "LEGO Indiana Jones 2: The Adventure Continues"
                else "LEGO Indiana Jones: The Original Adventures"
            }
            val edition = if (isPart2) "Indiana Jones 2" else "Original Adventures"
            return LegoIndianaJonesCheck.Valid(
                discId = displayId,
                title = displayTitle,
                edition = edition
            )
        }

        val detectedLabel = buildString {
            if (cleanTitle.isNotBlank()) append(cleanTitle)
            if (!rawId.isNullOrBlank()) {
                if (isNotEmpty()) append(" ")
                append("[${rawId.trim()}]")
            }
        }
        val detail = if (detectedLabel.isNotBlank()) {
            "Diblokir: '$detectedLabel' bukan LEGO Indiana Jones. Kamp ini khusus IJ1 (ULUS-10365 / ULES-01086) & IJ2 (ULUS-10487 / ULES-01370)."
        } else {
            "Diblokir: Identitas game PSP tidak cocok. Kamp ini khusus LEGO Indiana Jones 1 & 2 (ULUS-10365 / ULES-01086 / ULUS-10487 / ULES-01370)."
        }
        return LegoIndianaJonesCheck.Rejected(reason = detail, detectedId = rawId, detectedTitle = rawTitle)
    }

    private data class DirEntry(val name: String, val lba: Long, val size: Int, val isDir: Boolean)
    private data class SfoInfo(val discId: String?, val title: String?)

    private fun readDirectory(reader: SectorReader, startLba: Long, totalBytes: Int): List<DirEntry> {
        val result = ArrayList<DirEntry>(16)
        val sectors = ((totalBytes + SECTOR_SIZE - 1) / SECTOR_SIZE).coerceIn(1, 32)
        for (s in 0 until sectors) {
            val buf = reader.readSector(startLba + s) ?: break
            var pos = 0
            while (pos < SECTOR_SIZE) {
                val recLen = buf[pos].toInt() and 0xFF
                if (recLen == 0) break
                if (pos + recLen > SECTOR_SIZE || recLen < 34) break
                val idLen = buf[pos + 32].toInt() and 0xFF
                if (pos + 33 + idLen <= SECTOR_SIZE && idLen > 0) {
                    val rawName = ascii(buf, pos + 33, idLen).substringBefore(';')
                    val lba = readLeUInt32(buf, pos + 2)
                    val size = readLeUInt32(buf, pos + 10).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                    val flags = buf[pos + 25].toInt() and 0xFF
                    val isDir = (flags and 0x02) != 0
                    if (rawName != "\u0000" && rawName != "\u0001") {
                        result.add(DirEntry(rawName, lba, size, isDir))
                    }
                }
                pos += recLen
            }
        }
        return result
    }

    private fun readFileSlice(reader: SectorReader, startLba: Long, byteLen: Int): ByteArray? {
        if (byteLen <= 0) return null
        val out = ByteArray(byteLen)
        var written = 0
        var lba = startLba
        while (written < byteLen) {
            val sec = reader.readSector(lba++) ?: return if (written > 0) out.copyOf(written) else null
            val copy = (byteLen - written).coerceAtMost(SECTOR_SIZE)
            System.arraycopy(sec, 0, out, written, copy)
            written += copy
        }
        return out
    }

    private fun parseParamSfo(data: ByteArray): SfoInfo {
        if (data.size < 20) return SfoInfo(null, null)
        if (data[0] != 0.toByte() || data[1] != 'P'.code.toByte() || data[2] != 'S'.code.toByte() || data[3] != 'F'.code.toByte()) {
            return SfoInfo(null, null)
        }
        val keyTableStart = readLeUInt32(data, 8).toInt()
        val dataTableStart = readLeUInt32(data, 12).toInt()
        val count = readLeUInt32(data, 16).toInt().coerceIn(0, 128)
        var discId: String? = null
        var title: String? = null

        for (i in 0 until count) {
            val base = 20 + i * 16
            if (base + 16 > data.size) break
            val keyOff = readLeUInt16(data, base)
            val dataLen = readLeUInt32(data, base + 4).toInt()
            val dataOff = readLeUInt32(data, base + 12).toInt()
            val kPos = keyTableStart + keyOff
            val dPos = dataTableStart + dataOff
            if (kPos < 0 || kPos >= data.size || dPos < 0 || dPos >= data.size) continue
            val key = readCString(data, kPos)
            if (key == "DISC_ID" || key == "TITLE") {
                val end = (dPos + dataLen).coerceAtMost(data.size)
                val value = String(data, dPos, (end - dPos).coerceAtLeast(0), Charsets.UTF_8)
                    .substringBefore('\u0000')
                    .trim()
                if (key == "DISC_ID") discId = value
                if (key == "TITLE") title = value
            }
        }
        return SfoInfo(discId, title)
    }

    private interface SectorReader : Closeable {
        fun readSector(lba: Long): ByteArray?
        override fun close() {}
    }

    private class RandomAccessIsoReader(
        private val ch: FileChannel,
        private val fileLength: Long
    ) : SectorReader {
        override fun readSector(lba: Long): ByteArray? {
            val offset = lba * SECTOR_SIZE
            if (offset < 0L || offset + 64L > fileLength) return null
            return readBytesAt(ch, offset, SECTOR_SIZE.coerceAtMost((fileLength - offset).toInt()))
                ?.let { if (it.size == SECTOR_SIZE) it else it.copyOf(SECTOR_SIZE) }
        }
    }

    private class CsoSectorReader(
        private val ch: FileChannel,
        private val fileLength: Long,
        private val blockSize: Int,
        private val align: Int,
        private val indexTable: LongArray
    ) : SectorReader {
        private val inflater = Inflater(true)

        override fun readSector(lba: Long): ByteArray? {
            if (blockSize != SECTOR_SIZE && blockSize > 0) {
                val byteOffset = lba * SECTOR_SIZE
                val blockIdx = (byteOffset / blockSize).toInt()
                val innerOff = (byteOffset % blockSize).toInt()
                val block = readBlock(blockIdx) ?: return null
                if (innerOff + SECTOR_SIZE <= block.size) {
                    return block.copyOfRange(innerOff, innerOff + SECTOR_SIZE)
                }
                return null
            }
            return readBlock(lba.toInt())
        }

        private fun readBlock(blockIdx: Int): ByteArray? {
            if (blockIdx < 0 || blockIdx + 1 >= indexTable.size) return null
            val raw = indexTable[blockIdx]
            val nextRaw = indexTable[blockIdx + 1]
            val uncompressed = (raw and 0x80000000L) != 0L
            val offset = (raw and 0x7FFFFFFFL) shl align
            val nextOffset = (nextRaw and 0x7FFFFFFFL) shl align
            val compLen = (nextOffset - offset).toInt()
            if (offset < 0L || offset >= fileLength || compLen <= 0 || compLen > 4 * 1024 * 1024) return null

            val readLen = compLen.coerceAtMost((fileLength - offset).toInt())
            val src = readBytesAt(ch, offset, readLen) ?: return null
            if (uncompressed) {
                return src.copyOf(blockSize)
            }
            return try {
                inflater.reset()
                inflater.setInput(src)
                val out = ByteArray(blockSize)
                var total = 0
                while (total < blockSize && !inflater.finished()) {
                    val n = inflater.inflate(out, total, blockSize - total)
                    if (n == 0) {
                        if (inflater.needsInput() || inflater.needsDictionary()) break
                    } else {
                        total += n
                    }
                }
                if (total > 0) out else null
            } catch (_: Exception) {
                null
            }
        }

        override fun close() {
            inflater.end()
        }

        companion object {
            fun open(ch: FileChannel, fileLength: Long): CsoSectorReader? {
                if (fileLength < 32L) return null
                val hdr = readBytesAt(ch, 0L, 24) ?: return null
                if (ascii(hdr, 0, 4) != "CISO") return null
                val totalBytes = readLeInt64(hdr, 8)
                val blockSize = readLeUInt32(hdr, 16).toInt()
                val align = hdr[21].toInt() and 0xFF
                if (blockSize < 2048 || blockSize > 65536 || totalBytes <= 0L) return null
                val totalBlocks = (totalBytes / blockSize).toInt()
                val tableEntries = totalBlocks + 1
                if (tableEntries <= 1 || tableEntries > 1_300_000) return null
                val tableBytesLen = tableEntries * 4
                if (24L + tableBytesLen > fileLength) return null
                val rawTable = readBytesAt(ch, 24L, tableBytesLen) ?: return null
                val bb = ByteBuffer.wrap(rawTable).order(ByteOrder.LITTLE_ENDIAN)
                val table = LongArray(tableEntries) { bb.int.toLong() and 0xFFFFFFFFL }
                return CsoSectorReader(ch, fileLength, blockSize, align, table)
            }
        }
    }

    private fun readBytesAt(ch: FileChannel, offset: Long, len: Int): ByteArray? {
        if (offset < 0L || len <= 0) return null
        return try {
            val buf = ByteBuffer.allocate(len)
            var total = 0
            while (total < len) {
                val n = ch.read(buf, offset + total)
                if (n <= 0) break
                total += n
            }
            if (total == 0) null
            else if (total == len) buf.array()
            else buf.array().copyOf(total)
        } catch (_: Exception) {
            null
        }
    }

    private fun readLeUInt16(b: ByteArray, off: Int): Int {
        return (b[off].toInt() and 0xFF) or ((b[off + 1].toInt() and 0xFF) shl 8)
    }

    private fun readLeUInt32(b: ByteArray, off: Int): Long {
        return (b[off].toLong() and 0xFFL) or
            ((b[off + 1].toLong() and 0xFFL) shl 8) or
            ((b[off + 2].toLong() and 0xFFL) shl 16) or
            ((b[off + 3].toLong() and 0xFFL) shl 24)
    }

    private fun readLeInt64(b: ByteArray, off: Int): Long {
        var v = 0L
        for (i in 0 until 8) {
            v = v or ((b[off + i].toLong() and 0xFFL) shl (i * 8))
        }
        return v
    }

    private fun ascii(b: ByteArray, off: Int, len: Int): String {
        val end = (off + len).coerceAtMost(b.size)
        return String(b, off, (end - off).coerceAtLeast(0), Charsets.ISO_8859_1)
    }

    private fun readCString(b: ByteArray, off: Int): String {
        var end = off
        while (end < b.size && b[end] != 0.toByte()) end++
        return String(b, off, end - off, Charsets.UTF_8)
    }
}
