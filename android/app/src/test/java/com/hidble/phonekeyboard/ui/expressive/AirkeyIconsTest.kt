package com.hidble.phonekeyboard.ui.expressive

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
}
