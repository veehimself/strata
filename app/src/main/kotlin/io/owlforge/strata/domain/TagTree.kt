package io.owlforge.strata.domain

import io.owlforge.strata.data.NoteTagEntity
import java.util.TreeMap

class TagNode(val name: String, val path: String) {
    val children: TreeMap<String, TagNode> = TreeMap()

    /** Distinct notes in this subtree (the node itself plus all descendants). */
    var count: Int = 0
}

data class ExplorerRow(
    val path: String,
    val name: String,
    val depth: Int,
    val count: Int,
    val hasChildren: Boolean,
    val expanded: Boolean,
)

fun buildTagTree(tags: List<NoteTagEntity>): TagNode {
    val root = TagNode("", "")
    val idsByPath = HashMap<String, MutableSet<String>>()
    for (t in tags) {
        var cur = root
        var acc = ""
        for (seg in t.path.split('/')) {
            acc = if (acc.isEmpty()) seg else "$acc/$seg"
            cur = cur.children.getOrPut(seg) { TagNode(seg, acc) }
            idsByPath.getOrPut(acc) { HashSet() }.add(t.noteId)
        }
    }
    fun assign(n: TagNode) {
        n.count = idsByPath[n.path]?.size ?: 0
        n.children.values.forEach { assign(it) }
    }
    root.children.values.forEach { assign(it) }
    return root
}

/** Finds the node for [path]; a null path means the root. */
fun TagNode.find(path: String?): TagNode? {
    if (path == null) return this
    var cur: TagNode = this
    for (seg in path.split('/')) {
        cur = cur.children[seg] ?: return null
    }
    return cur
}

fun flattenTree(root: TagNode, expanded: Set<String>): List<ExplorerRow> {
    val out = ArrayList<ExplorerRow>()
    fun walk(n: TagNode, depth: Int) {
        val open = n.path in expanded
        out.add(ExplorerRow(n.path, n.name, depth, n.count, n.children.isNotEmpty(), open))
        if (open) n.children.values.forEach { walk(it, depth + 1) }
    }
    root.children.values.forEach { walk(it, 0) }
    return out
}

/** "dev/zig/kernel" -> {"dev", "dev/zig", "dev/zig/kernel"} */
fun ancestorsOf(path: String?): Set<String> {
    if (path == null) return emptySet()
    val out = LinkedHashSet<String>()
    var acc = ""
    for (seg in path.split('/')) {
        acc = if (acc.isEmpty()) seg else "$acc/$seg"
        out.add(acc)
    }
    return out
}
