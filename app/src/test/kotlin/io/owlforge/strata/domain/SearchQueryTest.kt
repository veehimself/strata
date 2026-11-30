package io.owlforge.strata.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchQueryTest {

    @Test
    fun parsesOperatorsAndTerms() {
        val q = SearchQuery.parse("sched #dev/zig lang:Zig is:pinned has:code")
        assertEquals(listOf("sched"), q.terms)
        assertEquals(listOf("dev/zig"), q.tags)
        assertEquals(listOf("zig"), q.langs)
        assertTrue(q.pinnedOnly)
        assertTrue(q.hasCode)
    }

    @Test
    fun trailingSlashTagFallsBackToParent() {
        assertEquals(listOf("dev"), SearchQuery.parse("#dev/").tags)
    }

    @Test
    fun blankQueryIsEmpty() {
        assertEquals(SearchQuery(), SearchQuery.parse("   "))
    }

    @Test
    fun loneHashIsIgnored() {
        assertEquals(SearchQuery(), SearchQuery.parse("#"))
    }
}
