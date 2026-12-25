package com.hidble.phonekeyboard

import com.hidble.phonekeyboard.ui.expressive.OfflineAutoDeployMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OutputSessionControllerTest {

    private val validSha = "a".repeat(64)

    @Test
    fun offlineDeploySpeedPlanCapsWinAt7AndMacAt9WhileKeepingDefaultGbkAt10() {
        assertEquals(10, TypingEngine.DEFAULT_SPEED_LEVEL)

        // Windows 离线助手/钩子脚本：默认 10 档自动调至 7 档无滚键，手动降到 5 档重试时保留 5 档
        val winDefault = OutputSessionController.resolveOfflineDeploySpeedPlan(
            OfflineAutoDeployMode.WIN_CMD_DOWNLOADS,
            10
        )
        assertEquals(7, winDefault.stage1Speed)
        assertEquals(7, winDefault.stage2Speed)
        assertFalse(winDefault.stage2KeyRolling)

        val winManual5 = OutputSessionController.resolveOfflineDeploySpeedPlan(
            OfflineAutoDeployMode.WIN_CMD_DOWNLOADS,
            5
        )
        assertEquals(5, winManual5.stage1Speed)
        assertEquals(5, winManual5.stage2Speed)
        assertFalse(winManual5.stage2KeyRolling)

        // macOS 离线助手/钩子脚本：默认 10 档主体自动调至 9 档开滚键（命令头 8 档稳发）
        val macDefault = OutputSessionController.resolveOfflineDeploySpeedPlan(
            OfflineAutoDeployMode.MAC_TERMINAL_DOWNLOADS,
            10
        )
        assertEquals(8, macDefault.stage1Speed)
        assertEquals(9, macDefault.stage2Speed)
        assertTrue(macDefault.stage2KeyRolling)

        val macManual6 = OutputSessionController.resolveOfflineDeploySpeedPlan(
            OfflineAutoDeployMode.MAC_TERMINAL_DOWNLOADS,
            6
        )
        assertEquals(6, macManual6.stage1Speed)
        assertEquals(6, macManual6.stage2Speed)
        assertTrue(macManual6.stage2KeyRolling)

        // 传统纯文本释放与越界边界
        val plain = OutputSessionController.resolveOfflineDeploySpeedPlan(
            OfflineAutoDeployMode.NONE,
            10
        )
        assertEquals(6, plain.stage1Speed)
        assertEquals(6, plain.stage2Speed)
        assertFalse(plain.stage2KeyRolling)

        val clampedLow = OutputSessionController.resolveOfflineDeploySpeedPlan(
            OfflineAutoDeployMode.WIN_CMD_DOWNLOADS,
            0
        )
        assertEquals(1, clampedLow.stage1Speed)
        assertEquals(1, clampedLow.stage2Speed)
    }

    @Test
    fun safeDeployFileNameRejectsPathTraversalAndShellMeta() {
        assertTrue(OutputSessionController.isSafeDeployFileName("Airkey_Clipboard_Win.bat"))
        assertTrue(OutputSessionController.isSafeDeployFileName("Airkey_Hook_Mac.command"))
        assertFalse(OutputSessionController.isSafeDeployFileName("../evil.bat"))
        assertFalse(OutputSessionController.isSafeDeployFileName("foo;rm -rf /"))
        assertFalse(OutputSessionController.isSafeDeployFileName("a b.bat"))
        assertFalse(OutputSessionController.isSafeDeployFileName(".."))
        assertFalse(OutputSessionController.isSafeDeployFileName("."))
    }

    @Test
    fun buildWinCmdAutoDeployPlanParsesValidBootstrap() {
        val lines = listOf(
            "@echo off",
            "set \"H=$validSha\"",
            "---AKB44---",
            "0123456789abc",
            "-=[];,./xyz"
        )
        val plan = OutputSessionController.buildWinCmdAutoDeployPlan(lines, "Airkey_Clipboard_Win.bat")
        assertNotNull(plan)
        val (stage1, stage2) = plan!!
        assertEquals(19, stage1.size)
        assertTrue(stage1[1].contains("Airkey_Clipboard_Win.bat"))
        assertTrue(stage1[2].contains(validSha))
        assertTrue(stage1[3].contains("ErrorActionPreference='Stop'"))
        assertTrue(stage1.any { it.contains("IsInputRedirected") })
        assertTrue(stage1.any { it.contains("ReadKey(\$true)") })
        assertTrue(stage1.any { it.contains("KeyAvailable") && it.contains("Aborted") })
        assertTrue(stage1.any { it.contains("Test-Path -LiteralPath") })
        assertTrue(stage1.none { it.contains('!') })
        assertEquals(listOf("0123456789abc", "-=[];,./xyz", "eof99"), stage2)
    }

    @Test
    fun buildWinCmdAutoDeployPlanRejectsInvalidShaMissingMarkerAndBadFilename() {
        val missingMarker = listOf("set \"H=$validSha\"", "mzxw6ytb")
        assertNull(OutputSessionController.buildWinCmdAutoDeployPlan(missingMarker, "Airkey.bat"))

        val badSha = listOf("set \"H=not_a_sha\"", "---AKB44---", "mzxw6ytb")
        assertNull(OutputSessionController.buildWinCmdAutoDeployPlan(badSha, "Airkey.bat"))

        val validLines = listOf("set \"H=$validSha\"", "---AKB44---", "mzxw6ytb")
        assertNull(OutputSessionController.buildWinCmdAutoDeployPlan(validLines, "bad&cmd.bat"))

        val sentinelCollision = listOf("set \"H=$validSha\"", "---AKB44---", "mzxw6ytb", "eof99")
        assertNull(OutputSessionController.buildWinCmdAutoDeployPlan(sentinelCollision, "Airkey.bat"))
    }

    @Test
    fun buildMacHeredocAutoDeployPlanParsesB44AndRejectsCollisionOrUnsafeName() {
        val validMacLines = listOf(
            "#!/usr/bin/env bash",
            "H=\"$validSha\"",
            "---AKB44---",
            "0123456789abc",
            "-=[];,./xyz"
        )
        val ok = OutputSessionController.buildMacHeredocAutoDeployPlan(
            scriptLines = validMacLines,
            finalName = "Airkey_Clipboard_Mac.command"
        )
        assertNotNull(ok)
        val (stage1, stage2) = ok!!
        assertEquals(2, stage1.size)
        assertTrue(stage1[0].contains("Airkey_Clipboard_Mac.command") && stage1[0].contains(validSha))
        assertTrue(stage1[0].contains("/opt/homebrew/bin/python3") && stage1[0].contains("xcode-select -p"))
        assertTrue(stage1[1].contains("\"\$P\" -c") && stage1[1].contains("takewhile") && !stage1[1].contains("assert "))
        assertEquals(listOf("0123456789abc", "-=[];,./xyz", "eof99"), stage2)

        val collision = OutputSessionController.buildMacHeredocAutoDeployPlan(
            scriptLines = validMacLines + "eof99",
            finalName = "Airkey_Clipboard_Mac.command"
        )
        assertNull(collision)

        val badName = OutputSessionController.buildMacHeredocAutoDeployPlan(
            scriptLines = validMacLines,
            finalName = "bad\$(id).command"
        )
        assertNull(badName)
    }

    @Test
    fun escapeForTextNEscapesBackslashNewlineTabAndDropsCr() {
        val escaped = OutputSessionController.escapeForTextN("A\\B\r\nC\tD\n患者")
        assertEquals("A\\\\B\\nC\\tD\\n患者", escaped)
    }
}
