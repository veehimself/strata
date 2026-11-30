package io.owlforge.strata.data

object SeedData {
    private const val DAY = 86_400_000L

    suspend fun seedIfEmpty(repo: NoteRepository) {
        if (repo.count() > 0) return
        val now = System.currentTimeMillis()

        suspend fun add(title: String, daysAgo: Int, body: String) {
            val at = now - daysAgo * DAY
            repo.importNote(title, body.trimIndent().trim() + "\n", at, at)
        }

        add(
            "The architecture of UI shadows", 1,
            """
            #design

            Why 3D-inspired depth can feel cluttered, and how flat boundaries can achieve better visual hierarchy.
            """,
        )
        add(
            "Q4 product roadmap & goals", 2,
            """
            #work

            Focusing on polish and performance rather than new feature bloat. Core milestones include redesigning the main views.
            """,
        )
        add(
            "Framer animation code snippet", 4,
            """
            #dev/kotlin

            ```kotlin
            val transition = spring(stiffness = 100)
            // snappy & natural
            ```

            Using spring physics to keep the animation snappy.
            """,
        )
        add(
            "Books to read this autumn", 9,
            """
            #ideas

            1. Invisible Cities - Italo Calvino
            2. Design as Art - Bruno Munari
            """,
        )
        add(
            "Weekly reflections", 14,
            """
            #personal

            Thoughts on work-life balance and the importance of rest.
            """,
        )
        add(
            "Coroutines flow and selection", 5,
            """
            #dev/kotlin/coroutines

            Exploring the differences between cold flows and hot shared flows, and when to use each.
            """,
        )
        add(
            "Jetpack Compose recompositions", 6,
            """
            #dev/kotlin/compose

            Investigating why the list re-renders unnecessarily and how to use @Stable to avoid it.
            """,
        )
        add(
            "StateFlow best practices", 10,
            """
            #dev/kotlin/coroutines

            Always use WhileSubscribed to prevent resource leaks when the UI is no longer on screen.
            """,
        )
        add(
            "Kotlin multiplatform setup", 11,
            """
            #dev/kotlin

            Getting started with the first KMM module and structuring the actual/expect declarations.
            """,
        )
        add(
            "Scheduler design", 0,
            """
            #dev/zig/kernel #os

            ## Run queue

            An efficient scheduler must maintain **O(1) time complexity** for selecting the next task, balanced *strictly* against latency.

            - Priority-based task routing
            - Real-time preemptive queues
            - Multi-core work stealing

            See [[thread_pools]]

            ```zig
            const t = queue.pop() orelse return error.Empty;
            if (t.pid != 0 and ticks >= max) yield(); // preempt
            ```
            """,
        )
        add(
            "Zig comptime notes", 3,
            """
            #dev/zig

            comptime lets you run ordinary code at build time and generate types from it.
            """,
        )
    }
}
