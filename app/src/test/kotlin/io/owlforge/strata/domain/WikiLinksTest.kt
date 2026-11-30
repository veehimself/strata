package io.owlforge.strata.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class WikiLinksTest {

    @Test
    fun findsLinksOutsideCode() {
        val links = WikiLinks.find("see [[Thread Pools|pools]] and `[[no]]`")
        assertEquals(listOf("Thread Pools"), links.map { it.target })
    }

    @Test
    fun targetStripsAliasAndHeading() {
        assertEquals("Note", WikiLinks.target("Note#Section|alias"))
    }

    @Test
    fun emptyLinksAreIgnored() {
        assertEquals(emptyList<WikiLink>(), WikiLinks.find("[[ ]]"))
    }
}
