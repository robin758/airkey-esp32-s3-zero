package com.hidble.phonekeyboard

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.Random

class ClipboardCodecV2Test {

    @Test
    fun deflateAndInflateRoundTripClinicalTextAndBoundaryWhitespace() {
        val sample = "  \n\t患者男性，68岁，主因「胸闷气促 3 天」入院。\uD83D\uDE00\n" +
            "SpO₂ 96%，K⁺ 4.1 mmol/L，Cl⁻ 102 mmol/L。\n".repeat(400) +
            "\t  \n"
        val raw = sample.toByteArray(Charsets.UTF_8)
        assertTrue(raw.size > 12_000)

        val compressed = ClipboardCodecV2.deflateRaw(raw)
        assertTrue("Clinical text should compress dramatically: ${compressed.size} vs ${raw.size}", compressed.size < raw.size / 4)

        val restored = ClipboardCodecV2.decodeReceivedClipboardPayload(compressed, compressed = true)
        assertEquals(sample, restored)
    }

    @Test
    fun supportsFull384KiBClinicalTextAndRejects384KiBPlus1() {
        // 构造恰好 384 KiB 的重复病历 UTF-8 文本
        val unit = "一般情况可，神志清，精神可，心肺听诊未见明显异常。\n"
        val unitBytes = unit.toByteArray(Charsets.UTF_8)
        val sb = StringBuilder(ClipboardCodecV2.V2_MAX_PLAIN_BYTES)
        var bytes = 0
        while (bytes + unitBytes.size <= ClipboardCodecV2.V2_MAX_PLAIN_BYTES) {
            sb.append(unit)
            bytes += unitBytes.size
        }
        while (bytes < ClipboardCodecV2.V2_MAX_PLAIN_BYTES) {
            sb.append('A')
            bytes++
        }
        val exact384 = sb.toString()
        assertEquals(ClipboardCodecV2.V2_MAX_PLAIN_BYTES, exact384.toByteArray(Charsets.UTF_8).size)

        val planOk = ClipboardCodecV2.encodeForInstantPaste(
            text = exact384,
            boardMaxWireBytes = ClipboardCodecV2.V2_MAX_WIRE_BYTES,
            helperSupportsV2 = true
        )
        assertTrue(planOk is ClipboardCodecV2.PasteEncodePlan.Ready)
        val ready = planOk as ClipboardCodecV2.PasteEncodePlan.Ready
        assertTrue(ready.compressed)
        assertTrue(ready.wireBytes.size <= ClipboardCodecV2.V2_MAX_WIRE_BYTES)
        assertEquals(exact384, ClipboardCodecV2.decodeReceivedClipboardPayload(ready.wireBytes, compressed = true))

        val over384 = exact384 + "x"
        val planOver = ClipboardCodecV2.encodeForInstantPaste(
            text = over384,
            boardMaxWireBytes = ClipboardCodecV2.V2_MAX_WIRE_BYTES,
            helperSupportsV2 = true
        )
        assertTrue(planOver is ClipboardCodecV2.PasteEncodePlan.TooLarge)
    }

    @Test
    fun rejectsZipBombAndInvalidUtf8Strictly() {
        // 512 KiB 全零明文压完不到 1 KiB，解压必须被 384 KiB 防炸弹阈值中止
        val bombPlain = ByteArray(512 * 1024) { '0'.code.toByte() }
        val bombCompressed = ClipboardCodecV2.deflateRaw(bombPlain)
        assertTrue(bombCompressed.size < 2048)
        try {
            ClipboardCodecV2.inflateRawBounded(bombCompressed, ClipboardCodecV2.V2_MAX_PLAIN_BYTES)
            fail("Expected Zip Bomb rejection above 384 KiB")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("上限"))
        }

        // 非法 UTF-8 字节必须报错，不能静默替换为 U+FFFD
        val badUtf8 = byteArrayOf(0xE4.toByte(), 0xB8.toByte(), 0xFF.toByte())
        try {
            ClipboardCodecV2.decodeReceivedClipboardPayload(badUtf8, compressed = false)
            fail("Expected strict UTF-8 rejection")
        } catch (_: Exception) {
            // expected
        }
    }

    @Test
    fun capabilityNegotiationIdentifiesExactMissingComponentAndPreservesV1() {
        val text10k = "病历记录".repeat(1000) // 12,000 B <= 32 KiB
        val text50k = "病历记录".repeat(4500) // 54,000 B > 32 KiB

        // 任一端旧版时 <= 32 KiB 正常走 V1 明文
        val v1Fallback = ClipboardCodecV2.encodeForInstantPaste(text10k, boardMaxWireBytes = 0, helperSupportsV2 = false)
        assertTrue(v1Fallback is ClipboardCodecV2.PasteEncodePlan.Ready)
        val r = v1Fallback as ClipboardCodecV2.PasteEncodePlan.Ready
        assertFalse(r.compressed)
        assertArrayEquals(text10k.toByteArray(Charsets.UTF_8), r.wireBytes)

        // > 32 KiB 缺固件升级
        val needFw = ClipboardCodecV2.encodeForInstantPaste(text50k, boardMaxWireBytes = 0, helperSupportsV2 = true)
        assertTrue(needFw is ClipboardCodecV2.PasteEncodePlan.UpgradeRequired)
        assertEquals("ESP32 固件", (needFw as ClipboardCodecV2.PasteEncodePlan.UpgradeRequired).component)

        // > 32 KiB 缺电脑助手升级
        val needPc = ClipboardCodecV2.encodeForInstantPaste(
            text50k,
            boardMaxWireBytes = ClipboardCodecV2.V2_MAX_WIRE_BYTES,
            helperSupportsV2 = false
        )
        assertTrue(needPc is ClipboardCodecV2.PasteEncodePlan.UpgradeRequired)
        assertEquals("电脑剪贴板助手", (needPc as ClipboardCodecV2.PasteEncodePlan.UpgradeRequired).component)

        // 不可压缩随机数据超 128 KiB 线上上限时给出 TooLarge，且小随机文本不强制膨胀压缩
        val rng = Random(42L)
        val smallIncompressible = ByteArray(200) { (33 + rng.nextInt(90)).toByte() }.toString(Charsets.US_ASCII)
        val smallPlan = ClipboardCodecV2.encodeForInstantPaste(
            smallIncompressible,
            boardMaxWireBytes = ClipboardCodecV2.V2_MAX_WIRE_BYTES,
            helperSupportsV2 = true
        ) as ClipboardCodecV2.PasteEncodePlan.Ready
        assertTrue(smallPlan.wireBytes.size <= smallIncompressible.toByteArray(Charsets.UTF_8).size)
    }

    @Test
    fun parsesV1AndV2BleStartHeadersAndMtuChunkSizes() {
        // V1: 12345 B, flags=0, byte2=0
        val v1 = byteArrayOf(
            0xC1.toByte(), 7,
            (12345 and 0xFF).toByte(), ((12345 shr 8) and 0xFF).toByte(),
            0xEF.toByte(), 0xBE.toByte(),
            52, 0,
            0, 0
        )
        val h1 = ClipboardCodecV2.parseBleClipStartHeader(v1)
        assertNotNull(h1)
        assertEquals(12345, h1!!.wireLen)
        assertFalse(h1.compressed)

        // V2: 128 KiB (0x020000), flags=1 (DEFLATE), chunks=260
        val len128k = 128 * 1024
        val v2 = byteArrayOf(
            0xC1.toByte(), 9,
            (len128k and 0xFF).toByte(), ((len128k shr 8) and 0xFF).toByte(),
            0x34, 0x12,
            (260 and 0xFF).toByte(), ((260 shr 8) and 0xFF).toByte(),
            0x01,
            ((len128k shr 16) and 0xFF).toByte()
        )
        val h2 = ClipboardCodecV2.parseBleClipStartHeader(v2)
        assertNotNull(h2)
        assertEquals(len128k, h2!!.wireLen)
        assertTrue(h2.compressed)
        assertEquals(260, h2.totalChunks)

        // Reject unknown flags & > 128 KiB wireLen
        val badFlags = v2.copyOf().apply { this[8] = 0x04 }
        assertNull(ClipboardCodecV2.parseBleClipStartHeader(badFlags))
        val tooBigWire = v2.copyOf().apply { this[2] = 1 } // 128 KiB + 1
        assertNull(ClipboardCodecV2.parseBleClipStartHeader(tooBigWire))

        // MTU -> PASTE_B64 raw chunk size (must be multiple of 3)
        val c517 = ClipboardCodecV2.pasteRawChunkSizeForMtu(517)
        val c247 = ClipboardCodecV2.pasteRawChunkSizeForMtu(247)
        val c23 = ClipboardCodecV2.pasteRawChunkSizeForMtu(23)
        assertEquals(0, c517 % 3)
        assertEquals(0, c247 % 3)
        assertEquals(0, c23 % 3)
        assertTrue(c517 >= 360 && c247 in 162..174 && c23 == 12)
    }

    @Test
    fun enforcesHistoryTotalByteBudgetWhileKeepingLatestItem() {
        val items = (1..10).map { idx ->
            ReceivedClipboardItem(
                id = idx.toLong(),
                text = "x",
                timestampMs = idx.toLong(),
                byteCount = 300 * 1024 // 每条 300 KiB
            )
        }
        // 预算 1 MiB -> 最多保留前 3 条（900 KiB <= 1024 KiB）
        val trimmed = ClipboardCodecV2.enforceHistoryByteBudget(items, maxItems = 20, maxTotalBytes = 1024 * 1024)
        assertEquals(3, trimmed.size)
        assertEquals(listOf(1L, 2L, 3L), trimmed.map { it.id })

        // 即使第一条本身超过预算也必须保留，不丢最新数据
        val hugeFirst = listOf(
            ReceivedClipboardItem(id = 99L, text = "huge", timestampMs = 1L, byteCount = 500 * 1024),
            ReceivedClipboardItem(id = 98L, text = "small", timestampMs = 2L, byteCount = 100 * 1024)
        )
        val kept = ClipboardCodecV2.enforceHistoryByteBudget(hugeFirst, maxItems = 20, maxTotalBytes = 200 * 1024)
        assertEquals(listOf(99L), kept.map { it.id })
    }

    @Test
    fun splitHistoryBudgetKeepsUnlimitedImagesWhileCappingTextIndependently() {
        // 构造 160 张各 1 MiB 图片（累计 160 MiB，远超旧 100 条 / 64 MiB 上限）+ 20 条各 100 KiB 文字
        val mixed = ArrayList<ReceivedClipboardItem>()
        for (i in 1..160) {
            mixed.add(
                ReceivedClipboardItem(
                    id = i.toLong(),
                    text = "电脑高清图片",
                    timestampMs = 10_000L - i,
                    byteCount = 1024 * 1024,
                    kind = ReceivedClipboardItem.KIND_IMAGE,
                    imageFileName = "img_$i.jpg"
                )
            )
        }
        for (i in 1..20) {
            mixed.add(
                ReceivedClipboardItem(
                    id = 1000L + i,
                    text = "文本 $i",
                    timestampMs = 5_000L - i,
                    byteCount = 100 * 1024,
                    kind = ReceivedClipboardItem.KIND_TEXT
                )
            )
        }

        val kept = ClipboardCodecV2.enforceSplitHistoryBudget(
            items = mixed,
            maxTextItems = 10,
            maxTextBytes = 500 * 1024 // 仅容下 5 条 100 KiB 文字
        )
        val keptImages = kept.filter { it.isImage }
        val keptTexts = kept.filter { !it.isImage }
        assertEquals("Images must remain uncapped by default", 160, keptImages.size)
        assertEquals("Text must be capped independently by text byte budget", 5, keptTexts.size)
        assertEquals(listOf(1001L, 1002L, 1003L, 1004L, 1005L), keptTexts.map { it.id })
    }
}
