package com.luma.studio.core.edit

/**
 * Bounded undo/redo history of [EditState] snapshots.
 *
 * Two interaction styles are supported:
 *  - [push] for discrete actions (choosing a filter, applying a crop). Each
 *    action becomes exactly one undo step.
 *  - [beginStroke]/[updateDuringStroke]/[endStroke] for continuous sliders, so
 *    a whole drag collapses into one undo step instead of hundreds.
 *
 * The stack is intentionally independent of Android so it can be unit tested
 * and reused by any UI toolkit.
 */
class EditStack(
    initial: EditState = EditState.DEFAULT,
    private val limit: Int = DEFAULT_LIMIT,
) {

    private val past = ArrayDeque<EditState>()
    private val future = ArrayDeque<EditState>()
    private var strokeBase: EditState? = null

    var current: EditState = initial
        private set

    val canUndo: Boolean get() = past.isNotEmpty()
    val canRedo: Boolean get() = future.isNotEmpty()
    val historyDepth: Int get() = past.size

    /** Records a discrete, undoable change. No-op when nothing changed. */
    fun push(next: EditState) {
        if (next == current) return
        past.addLast(current)
        if (past.size > limit) past.removeFirst()
        future.clear()
        current = next
    }

    /** Starts a continuous gesture; the state at this point becomes the undo step. */
    fun beginStroke() {
        strokeBase = current
    }

    /** Updates the visible state without touching history during a gesture. */
    fun updateDuringStroke(next: EditState) {
        if (next == current) return
        current = next
    }

    /**
     * Ends a continuous gesture, collapsing the whole drag into one undo step.
     * If the value never moved the gesture leaves no trace in history.
     */
    fun endStroke() {
        val base = strokeBase ?: return
        strokeBase = null
        if (base == current) return
        past.addLast(base)
        if (past.size > limit) past.removeFirst()
        future.clear()
    }

    /** Steps one action back. Returns the new state, or `null` at the beginning. */
    fun undo(): EditState? {
        if (past.isEmpty()) return null
        future.addLast(current)
        current = past.removeLast()
        return current
    }

    /** Steps one action forward. Returns the new state, or `null` at the end. */
    fun redo(): EditState? {
        if (future.isEmpty()) return null
        past.addLast(current)
        current = future.removeLast()
        return current
    }

    /** Jumps back to [target] (normally [EditState.DEFAULT]) as one undo step. */
    fun reset(target: EditState = EditState.DEFAULT) = push(target)

    /** Clears history but keeps [current], e.g. after loading a new photo. */
    fun clearHistory() {
        past.clear()
        future.clear()
        strokeBase = null
    }

    companion object {
        const val DEFAULT_LIMIT = 60
    }
}
