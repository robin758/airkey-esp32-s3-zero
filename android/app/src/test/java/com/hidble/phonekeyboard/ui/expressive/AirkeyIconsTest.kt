package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import com.hidble.phonekeyboard.OfflineAutoDeployMode
import com.hidble.phonekeyboard.ResourceJsonLoader
import com.hidble.phonekeyboard.clinical.AiPolishStore
import com.hidble.phonekeyboard.clinical.ClinicalTemplateCatalog
import com.hidble.phonekeyboard.ui.pet.PixelPetDialogues
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AirkeyIconsTest {

    private fun assertAllPathBoundsWithinViewport(iconName: String, group: VectorGroup) {
        for (i in 0 until group.size) {
            when (val child = group[i]) {
                is VectorGroup -> assertAllPathBoundsWithinViewport(iconName, child)
                is VectorPath -> {
                    var cx = 0f
                    var cy = 0f
                    var sx = 0f
                    var sy = 0f
                    fun check(x: Float, y: Float) {
                        assertTrue(
                            "Icon $iconName has out-of-bounds coordinate ($x, $y)",
                            x in -0.5f..24.5f && y in -0.5f..24.5f
                        )
                    }
                    child.pathData.forEach { n ->
                        when (n) {
                            is PathNode.MoveTo -> { cx = n.x; cy = n.y; sx = cx; sy = cy; check(cx, cy) }
                            is PathNode.RelativeMoveTo -> { cx += n.dx; cy += n.dy; sx = cx; sy = cy; check(cx, cy) }
                            is PathNode.LineTo -> { cx = n.x; cy = n.y; check(cx, cy) }
                            is PathNode.RelativeLineTo -> { cx += n.dx; cy += n.dy; check(cx, cy) }
                            is PathNode.HorizontalTo -> { cx = n.x; check(cx, cy) }
                            is PathNode.RelativeHorizontalTo -> { cx += n.dx; check(cx, cy) }
                            is PathNode.VerticalTo -> { cy = n.y; check(cx, cy) }
                            is PathNode.RelativeVerticalTo -> { cy += n.dy; check(cx, cy) }
                            is PathNode.CurveTo -> { cx = n.x3; cy = n.y3; check(cx, cy) }
                            is PathNode.RelativeCurveTo -> { cx += n.dx3; cy += n.dy3; check(cx, cy) }
                            is PathNode.ReflectiveCurveTo -> { cx = n.x2; cy = n.y2; check(cx, cy) }
                            is PathNode.RelativeReflectiveCurveTo -> { cx += n.dx2; cy += n.dy2; check(cx, cy) }
                            is PathNode.QuadTo -> { cx = n.x2; cy = n.y2; check(cx, cy) }
                            is PathNode.RelativeQuadTo -> { cx += n.dx2; cy += n.dy2; check(cx, cy) }
                            is PathNode.ReflectiveQuadTo -> { cx = n.x; cy = n.y; check(cx, cy) }
                            is PathNode.RelativeReflectiveQuadTo -> { cx += n.dx; cy += n.dy; check(cx, cy) }
                            is PathNode.ArcTo -> { cx = n.arcStartX; cy = n.arcStartY; check(cx, cy) }
                            is PathNode.RelativeArcTo -> { cx += n.arcStartDx; cy += n.arcStartDy; check(cx, cy) }
                            PathNode.Close -> { cx = sx; cy = sy }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun allSeventyIconsParseAndCacheCleanly() {
        val list = AirkeyIcons.all
        assertEquals(70, list.size)
        list.forEach { icon ->
            assertTrue("Icon ${icon.name} should have vector nodes", icon.root.size > 0)
            assertEquals(24f, icon.viewportWidth, 0.01f)
            assertEquals(24f, icon.viewportHeight, 0.01f)
            assertAllPathBoundsWithinViewport(icon.name, icon.root)
        }
        assertSame(AirkeyIcons.Bluetooth, AirkeyIcons.Bluetooth)
        assertSame(AirkeyIcons.Clear, AirkeyIcons.Close)
        assertTrue(AirkeyIcons.ArrowBack.autoMirror)
        assertTrue(AirkeyIcons.ContentPasteGo.autoMirror)
        assertTrue(AirkeyIcons.Undo.autoMirror)
        assertTrue(AirkeyIcons.Send.autoMirror)
    }

    @Test
    fun bundledResourcesAndPalettesLoadCompletely() {
        assertEquals(6, ExpressivePalettes.all.size)
        assertEquals(9, AiPolishStore.SCENE_METAS.size)
        assertEquals(3, AiPolishStore.PROMPT_PRESETS.size)
        assertTrue(AiPolishStore.DEFAULT_FIRST_COURSE_PROMPT.contains("病例特点"))
        assertEquals(9, ClinicalTemplateCatalog.buildGeneralDepartment().diseases.first().categories.size)
        assertTrue(AirkeyDevlogDigests.entries.size >= 10)
        assertTrue(PixelPetDialogues.SHINCHAN.tapCycleLines.size >= 5)
        assertTrue(PixelPetDialogues.ORANGE_CAT.tapCycleLines.size >= 5)
        val scripts = ResourceJsonLoader.loadArray("offline_scripts.json")
        assertEquals(4, scripts.length())
        for (i in 0 until scripts.length()) {
            val o = scripts.getJSONObject(i)
            assertTrue(o.getString("id").isNotBlank())
            assertTrue(o.getString("assetPath").startsWith("pc_scripts/"))
            OfflineAutoDeployMode.valueOf(o.getString("autoDeployMode"))
        }
    }
}
