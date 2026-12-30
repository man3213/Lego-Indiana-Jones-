package com.example

import com.example.data.LegoIndianaJonesCheck
import com.example.data.LegoIndianaJonesValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.Deflater

class LegoIndianaJonesValidatorTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `accepts valid ULUS-10365 and ULES-01086 ISO even with random filename`() {
        val usaIso = writeSyntheticPspIso(
            name = "random_dump_1.iso",
            discId = "ULUS-10365",
            title = "LEGO Indiana Jones: The Original Adventures"
        )
        val eurIso = writeSyntheticPspIso(
            name = "my_backup.iso",
            discId = "ULES-01086",
            title = "LEGO Indiana Jones"
        )

        val usaResult = LegoIndianaJonesValidator.validateFile(usaIso)
        assertTrue("Expected Valid for ULUS-10365 ISO, got $usaResult", usaResult is LegoIndianaJonesCheck.Valid)
        assertEquals("Original Adventures", (usaResult as LegoIndianaJonesCheck.Valid).edition)

        val eurResult = LegoIndianaJonesValidator.validateFile(eurIso)
        assertTrue("Expected Valid for ULES-01086 ISO, got $eurResult", eurResult is LegoIndianaJonesCheck.Valid)
        assertEquals("Original Adventures", (eurResult as LegoIndianaJonesCheck.Valid).edition)
    }

    @Test
    fun `accepts valid ULUS-10487 and ULES-01370 ISO and reports Indiana Jones 2 edition`() {
        val usaIso = writeSyntheticPspIso(
            name = "indy2_usa.iso",
            discId = "ULUS-10487",
            title = "LEGO Indiana Jones 2: The Adventure Continues"
        )
        val eurIso = writeSyntheticPspIso(
            name = "indy2_eur.iso",
            discId = "ULES-01370",
            title = "LEGO Indiana Jones 2: Die neuen Abenteuer"
        )

        val usaResult = LegoIndianaJonesValidator.validateFile(usaIso)
        assertTrue("Expected Valid for ULUS-10487 ISO, got $usaResult", usaResult is LegoIndianaJonesCheck.Valid)
        assertEquals("Indiana Jones 2", (usaResult as LegoIndianaJonesCheck.Valid).edition)

        val eurResult = LegoIndianaJonesValidator.validateFile(eurIso)
        assertTrue("Expected Valid for ULES-01370 ISO, got $eurResult", eurResult is LegoIndianaJonesCheck.Valid)
        assertEquals("Indiana Jones 2", (eurResult as LegoIndianaJonesCheck.Valid).edition)
    }

    @Test
    fun `blocks other PSP games even if renamed to LEGO_Indiana_Jones iso`() {
        val starWarsIso = writeSyntheticPspIso(
            name = "LEGO_Indiana_Jones.iso",
            discId = "ULUS-10531",
            title = "LEGO Star Wars III: The Clone Wars"
        )
        val batmanIso = writeSyntheticPspIso(
            name = "LEGO_Indiana_Jones_2.iso",
            discId = "ULUS-10380",
            title = "LEGO Batman: The Videogame"
        )
        val gtaIso = writeSyntheticPspIso(
            name = "LEGO_Indiana_Jones_Original.iso",
            discId = "ULUS-10160",
            title = "Grand Theft Auto: Vice City Stories"
        )

        assertTrue(LegoIndianaJonesValidator.validateFile(starWarsIso) is LegoIndianaJonesCheck.Rejected)
        assertTrue(LegoIndianaJonesValidator.validateFile(batmanIso) is LegoIndianaJonesCheck.Rejected)
        assertTrue(LegoIndianaJonesValidator.validateFile(gtaIso) is LegoIndianaJonesCheck.Rejected)
    }

    @Test
    fun `accepts valid CSO for IJ1 and IJ2 and rejects CSO for another game`() {
        val ij1Cso = writeSyntheticPspCso(
            name = "ij1.cso",
            discId = "ULUS-10365",
            title = "LEGO Indiana Jones: The Original Adventures"
        )
        val ij2Cso = writeSyntheticPspCso(
            name = "ij2.cso",
            discId = "ULES-01370",
            title = "LEGO Indiana Jones 2: The Adventure Continues"
        )
        val otherCso = writeSyntheticPspCso(
            name = "LEGO_Indiana_Jones.cso",
            discId = "ULUS-10531",
            title = "LEGO Star Wars III: The Clone Wars"
        )

        assertTrue(LegoIndianaJonesValidator.validateFile(ij1Cso) is LegoIndianaJonesCheck.Valid)
        val ij2Check = LegoIndianaJonesValidator.validateFile(ij2Cso)
        assertTrue(ij2Check is LegoIndianaJonesCheck.Valid)
        assertEquals("Indiana Jones 2", (ij2Check as LegoIndianaJonesCheck.Valid).edition)
        assertTrue(LegoIndianaJonesValidator.validateFile(otherCso) is LegoIndianaJonesCheck.Rejected)
    }

    @Test
    fun `validates PBP PARAM SFO for IJ1 and IJ2 and blocks other PBP`() {
        val ij1Pbp = writeSyntheticPbp(
            name = "EBOOT.pbp",
            discId = "ULES-01086",
            title = "LEGO Indiana Jones: The Original Adventures"
        )
        val ij2Pbp = writeSyntheticPbp(
            name = "IJ2.pbp",
            discId = "ULUS-10487",
            title = "LEGO Indiana Jones 2: The Adventure Continues"
        )
        val otherPbp = writeSyntheticPbp(
            name = "LEGO_Indiana_Jones.pbp",
            discId = "ULUS-10380",
            title = "LEGO Batman"
        )

        assertTrue(LegoIndianaJonesValidator.validateFile(ij1Pbp) is LegoIndianaJonesCheck.Valid)
        val ij2Result = LegoIndianaJonesValidator.validateFile(ij2Pbp)
        assertTrue(ij2Result is LegoIndianaJonesCheck.Valid)
        assertEquals("Indiana Jones 2", (ij2Result as LegoIndianaJonesCheck.Valid).edition)
        assertTrue(LegoIndianaJonesValidator.validateFile(otherPbp) is LegoIndianaJonesCheck.Rejected)
    }

    @Test
    fun `rejects random non-PSP junk file`() {
        val junk = tempFolder.newFile("LEGO_Indiana_Jones.iso")
        junk.writeBytes(ByteArray(4096) { 0x5A })
        assertTrue(LegoIndianaJonesValidator.validateFile(junk) is LegoIndianaJonesCheck.Rejected)
    }

    private fun writeSyntheticPspIso(name: String, discId: String, title: String): File {
        val file = tempFolder.newFile(name)
        file.writeBytes(buildPspIsoBytes(discId, title))
        return file
    }

    private fun writeSyntheticPspCso(name: String, discId: String, title: String): File {
        val isoBytes = buildPspIsoBytes(discId, title)
        val blockSize = 2048
        val totalBlocks = isoBytes.size / blockSize
        val compressedBlocks = ArrayList<ByteArray>(totalBlocks)

        for (i in 0 until totalBlocks) {
            val sector = isoBytes.copyOfRange(i * blockSize, (i + 1) * blockSize)
            val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, true)
            deflater.setInput(sector)
            deflater.finish()
            val out = ByteArray(blockSize * 2)
            val len = deflater.deflate(out)
            deflater.end()
            compressedBlocks.add(out.copyOf(len))
        }

        val tableSize = (totalBlocks + 1) * 4
        var offset = 24 + tableSize
        val index = IntArray(totalBlocks + 1)
        for (i in 0 until totalBlocks) {
            index[i] = offset
            offset += compressedBlocks[i].size
        }
        index[totalBlocks] = offset

        val header = ByteBuffer.allocate(24 + tableSize).order(ByteOrder.LITTLE_ENDIAN)
        header.put("CISO".toByteArray(Charsets.ISO_8859_1))
        header.putInt(24) // header_size
        header.putLong(isoBytes.size.toLong())
        header.putInt(blockSize)
        header.put(1.toByte()) // version
        header.put(0.toByte()) // align
        header.putShort(0) // reserved
        for (entry in index) {
            header.putInt(entry)
        }

        val file = tempFolder.newFile(name)
        ByteArrayOutputStream().use { bos ->
            bos.write(header.array())
            for (blk in compressedBlocks) bos.write(blk)
            file.writeBytes(bos.toByteArray())
        }
        return file
    }

    private fun writeSyntheticPbp(name: String, discId: String, title: String): File {
        val sfo = buildParamSfo(discId, title)
        val header = ByteBuffer.allocate(40).order(ByteOrder.LITTLE_ENDIAN)
        header.put(0.toByte())
        header.put("PBP".toByteArray(Charsets.ISO_8859_1))
        header.putInt(0x00010000) // version
        header.putInt(40) // offset[0]: PARAM.SFO start
        val sfoEnd = 40 + sfo.size
        repeat(7) { header.putInt(sfoEnd) }

        val file = tempFolder.newFile(name)
        file.writeBytes(header.array() + sfo)
        return file
    }

    private fun buildPspIsoBytes(discId: String, title: String): ByteArray {
        val sectorSize = 2048
        val totalSectors = 22
        val disc = ByteArray(sectorSize * totalSectors)

        // Sector 16: ISO-9660 Primary Volume Descriptor
        val pvdOff = 16 * sectorSize
        disc[pvdOff] = 1
        "CD001".toByteArray(Charsets.ISO_8859_1).copyInto(disc, pvdOff + 1)
        writeLe32(disc, pvdOff + 158, 18) // Root directory LBA
        writeLe32(disc, pvdOff + 166, sectorSize)

        // Sector 18: Root directory with UMD_DATA.BIN (LBA 20) and PSP_GAME/ (LBA 19)
        val rootOff = 18 * sectorSize
        val umdData = "$discId|0000000000000000|0001|G".toByteArray(Charsets.ISO_8859_1)
        var cursor = rootOff
        cursor += writeDirRecord(disc, cursor, "UMD_DATA.BIN", lba = 20, size = umdData.size, isDir = false)
        writeDirRecord(disc, cursor, "PSP_GAME", lba = 19, size = sectorSize, isDir = true)

        // Sector 19: PSP_GAME directory with PARAM.SFO (LBA 21)
        val sfo = buildParamSfo(discId, title)
        writeDirRecord(disc, 19 * sectorSize, "PARAM.SFO", lba = 21, size = sfo.size, isDir = false)

        // Sector 20: UMD_DATA.BIN
        umdData.copyInto(disc, 20 * sectorSize)

        // Sector 21: PARAM.SFO
        sfo.copyInto(disc, 21 * sectorSize)

        return disc
    }

    private fun writeDirRecord(
        buf: ByteArray,
        offset: Int,
        name: String,
        lba: Int,
        size: Int,
        isDir: Boolean
    ): Int {
        val nameBytes = name.toByteArray(Charsets.ISO_8859_1)
        var recLen = 33 + nameBytes.size
        if (recLen % 2 != 0) recLen++
        buf[offset] = recLen.toByte()
        writeLe32(buf, offset + 2, lba)
        writeLe32(buf, offset + 10, size)
        buf[offset + 25] = if (isDir) 0x02 else 0x00
        buf[offset + 32] = nameBytes.size.toByte()
        nameBytes.copyInto(buf, offset + 33)
        return recLen
    }

    private fun buildParamSfo(discId: String, title: String): ByteArray {
        val keys = listOf("DISC_ID" to discId, "TITLE" to title)
        val keyTable = ByteArrayOutputStream()
        val keyOffsets = IntArray(keys.size)
        val dataTable = ByteArrayOutputStream()
        val dataOffsets = IntArray(keys.size)
        val dataLens = IntArray(keys.size)

        for (i in keys.indices) {
            keyOffsets[i] = keyTable.size()
            keyTable.write(keys[i].first.toByteArray(Charsets.UTF_8))
            keyTable.write(0)

            dataOffsets[i] = dataTable.size()
            val valueBytes = keys[i].second.toByteArray(Charsets.UTF_8) + byteArrayOf(0)
            dataLens[i] = valueBytes.size
            dataTable.write(valueBytes)
        }

        val keyBytes = keyTable.toByteArray()
        val keyTableStart = 20 + keys.size * 16
        val dataTableStart = keyTableStart + keyBytes.size
        val totalSize = dataTableStart + dataTable.size()

        val bb = ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN)
        bb.put(0.toByte())
        bb.put("PSF".toByteArray(Charsets.ISO_8859_1))
        bb.putInt(0x00000101)
        bb.putInt(keyTableStart)
        bb.putInt(dataTableStart)
        bb.putInt(keys.size)

        for (i in keys.indices) {
            bb.putShort(keyOffsets[i].toShort())
            bb.putShort(0x0204.toShort()) // UTF-8
            bb.putInt(dataLens[i])
            bb.putInt(dataLens[i])
            bb.putInt(dataOffsets[i])
        }

        bb.put(keyBytes)
        bb.put(dataTable.toByteArray())
        return bb.array()
    }

    private fun writeLe32(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        buf[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }
}
