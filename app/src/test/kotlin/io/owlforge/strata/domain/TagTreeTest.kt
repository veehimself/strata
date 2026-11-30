package io.owlforge.strata.domain

import io.owlforge.strata.data.NoteTagEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class TagTreeTest {

    private val tags = listOf(
        NoteTagEntity("a", "dev/kotlin"),
        NoteTagEntity("b", "dev/zig"),
        NoteTagEntity("c", "dev/zig/kernel"),
        NoteTagEntity("c", "os"),
    )

    @Test
    fun countsDistinctNotesPerSubtree() {
        val tree = buildTagTree(tags)
        assertEquals(3, tree.find("dev")?.count)
        assertEquals(2, tree.find("dev/zig")?.count)
        assertEquals(1, tree.find("dev/zig/kernel")?.count)
        assertEquals(1, tree.find("os")?.count)
    }

    @Test
    fun flattenShowsOnlyExpandedChildren() {
        val tree = buildTagTree(tags)
        val collapsed = flattenTree(tree, emptySet()).map { it.path }
        assertEquals(listOf("dev", "os"), collapsed)

        val expanded = flattenTree(tree, setOf("dev")).map { it.path }
        assertEquals(listOf("dev", "dev/kotlin", "dev/zig", "os"), expanded)
    }

    @Test
    fun ancestorsIncludeTheNodeItself() {
        assertEquals(setOf("dev", "dev/zig", "dev/zig/kernel"), ancestorsOf("dev/zig/kernel"))
    }
}
