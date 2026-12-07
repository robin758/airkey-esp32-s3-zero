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
            "---AKB64---",
            "QUJDREVGRw==",
            "MTIzNDU2Nzg="
        )
        val plan = OutputSessionController.buildWinCmdAutoDeployPlan(lines, "Airkey_Clipboard_Win.bat")
        assertNotNull(plan)
        val (stage1, stage2) = plan!!
        assertEquals(12, stage1.size)
        assertTrue(stage1[1].contains("Airkey_Clipboard_Win.bat"))
        assertTrue(stage1[2].contains(validSha))
        assertEquals(listOf("QUJDREVGRw==", "MTIzNDU2Nzg=", "EOF_AK"), stage2)
    }

    @Test
    fun buildWinCmdAutoDeployPlanRejectsInvalidShaMissingMarkerAndBadFilename() {
        val missingMarker = listOf("set \"H=$validSha\"", "QUJD")
        assertNull(OutputSessionController.buildWinCmdAutoDeployPlan(missingMarker, "Airkey.bat"))

        val badSha = listOf("set \"H=not_a_sha\"", "---AKB64---", "QUJD")
        assertNull(OutputSessionController.buildWinCmdAutoDeployPlan(badSha, "Airkey.bat"))

        val validLines = listOf("set \"H=$validSha\"", "---AKB64---", "QUJD")
        assertNull(OutputSessionController.buildWinCmdAutoDeployPlan(validLines, "bad&cmd.bat"))

        val sentinelCollision = listOf("set \"H=$validSha\"", "---AKB64---", "QUJD", "EOF_AK")
        assertNull(OutputSessionController.buildWinCmdAutoDeployPlan(sentinelCollision, "Airkey.bat"))
    }

    @Test
    fun buildMacHeredocAutoDeployLinesRejectsSentinelCollisionAndUnsafeName() {
        val ok = OutputSessionController.buildMacHeredocAutoDeployLines(
            scriptLines = listOf("#!/bin/bash", "echo hi"),
            targetFileName = "Deploy_Airkey_Mac.command",
            finalName = "Airkey_Clipboard_Mac.command"
        )
        assertNotNull(ok)
        assertEquals("EOF_AK", ok!!.last())
        assertTrue(ok[1].contains("cat << 'EOF_AK' >|"))

        val collision = OutputSessionController.buildMacHeredocAutoDeployLines(
            scriptLines = listOf("#!/bin/bash", "EOF_AK"),
            targetFileName = "Deploy_Airkey_Mac.command",
            finalName = "Airkey_Clipboard_Mac.command"
        )
        assertNull(collision)

        val badName = OutputSessionController.buildMacHeredocAutoDeployLines(
            scriptLines = listOf("#!/bin/bash"),
            targetFileName = "bad\$(id).command",
            finalName = "Airkey.command"
        )
        assertNull(badName)
    }

    @Test
    fun escapeForTextNEscapesBackslashNewlineTabAndDropsCr() {
        val escaped = OutputSessionController.escapeForTextN("A\\B\r\nC\tD\n患者")
        assertEquals("A\\\\B\\nC\\tD\\n患者", escaped)
    }
}
