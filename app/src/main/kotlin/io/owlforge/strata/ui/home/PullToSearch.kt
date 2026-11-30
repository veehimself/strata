package io.owlforge.strata.ui.home

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

/**
 * Pull-down-to-search. Attach with Modifier.nestedScroll(state) on the parent of a scrollable list.
 * [distance] drives the reveal height; [armed] flips once the pull passes the trigger distance.
 */
@Stable
class PullToSearchState(
    private val triggerPx: Float,
    private val onTrigger: () -> Unit,
    private val onArmed: () -> Unit,
) : NestedScrollConnection {

    var distance by mutableFloatStateOf(0f)
        private set

    var dragging by mutableStateOf(false)
        private set

    val armed: Boolean get() = distance >= triggerPx

    // The list is already at the top and the finger keeps going down: leftover scroll arrives here.
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
        val wasArmed = armed
        dragging = true
        distance = (distance + available.y * RESISTANCE).coerceAtMost(triggerPx * 1.6f)
        if (!wasArmed && armed) onArmed()
        return Offset(0f, available.y)
    }

    // The finger moves back up while pulled: shrink the pull before the list scrolls.
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || distance <= 0f || available.y >= 0f) return Offset.Zero
        val next = (distance + available.y * RESISTANCE).coerceAtLeast(0f)
        val consumedY = (next - distance) / RESISTANCE
        distance = next
        return Offset(0f, consumedY)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        release()
        return Velocity.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        release()
        return Velocity.Zero
    }

    private fun release() {
        if (armed) onTrigger()
        dragging = false
        distance = 0f
    }

    private companion object {
        const val RESISTANCE = 0.5f // rubber-band feel
    }
}
