package com.hidble.phonekeyboard.ui.expressive

import com.hidble.phonekeyboard.ResourceJsonLoader
import com.hidble.phonekeyboard.clinical.AiPolishStore
import com.hidble.phonekeyboard.clinical.ClinicalTemplateCatalog
import com.hidble.phonekeyboard.ui.pet.PixelPetDialogues
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AirkeyIconsTest {

    @Test
    fun allSeventyIconsParseAndCacheCleanly() {
        val list = AirkeyIcons.all
        assertEquals(70, list.size)
        list.forEach { icon ->
            assertTrue("Icon ${icon.name} should have vector nodes", icon.root.size > 0)
            assertEquals(24f, icon.viewportWidth, 0.01f)
            assertEquals(24f, icon.viewportHeight, 0.01f)
        }
        assertSame(AirkeyIcons.Bluetooth, AirkeyIcons.Bluetooth)
        assertTrue(AirkeyIcons.ArrowBack.autoMirror)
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
        assertEquals(4, ResourceJsonLoader.loadArray("offline_scripts.json").length())
    }
}
