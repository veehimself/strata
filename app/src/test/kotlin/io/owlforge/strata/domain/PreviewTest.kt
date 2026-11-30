package io.owlforge.strata.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PreviewTest {

    @Test
    fun keepsLineBreaksAndSkipsTagOnlyLines() {
        val p = Preview.build("#t\n\nfirst line\nsecond line\n\nthird")
        assertEquals("first line\nsecond line\nthird", p.text)
    }

    @Test
    fun rendersHeadingsAndBullets() {
        val p = Preview.build("## Head\n- one\n- two")
        assertEquals("Head\n\u2022 one\n\u2022 two", p.text)
    }

    @Test
    fun extractsFirstCodeBlock() {
        val p = Preview.build("intro\n```kotlin\nval a = 1\nval b = 2\nval c = 3\n```")
        assertEquals("kotlin", p.codeLang)
        assertEquals("val a = 1\nval b = 2", p.code)
        assertEquals("intro", p.text)
    }

    @Test
    fun noCodeMeansNoSnippet() {
        assertNull(Preview.build("just text").code)
    }
}
