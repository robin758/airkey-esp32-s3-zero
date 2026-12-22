package com.hidble.phonekeyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OutputSessionControllerTest {

    private val validSha = "a".repeat(64)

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
