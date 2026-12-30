package com.luma.studio.core.edit

import com.luma.studio.core.adjust.Adjustments
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("EditStack undo/redo")
class EditStackTest {

    private fun state(value: Float) = EditState(Adjustments(exposure = value))

    @Test
    @DisplayName("push creates one undo step and undo restores the previous state")
    fun pushUndo() {
        val stack = EditStack()
        assertFalse(stack.canUndo)

        stack.push(state(0.2f))
        assertTrue(stack.canUndo)
        assertEquals(0.2f, stack.current.adjustments.exposure)

        val undone = stack.undo()
        assertNotNull(undone)
        assertEquals(0f, stack.current.adjustments.exposure)
        assertFalse(stack.canUndo)
        assertTrue(stack.canRedo)
    }

    @Test
    @DisplayName("redo replays an undone action")
    fun redo() {
        val stack = EditStack()
        stack.push(state(0.3f))
        stack.undo()
        val redone = stack.redo()
        assertNotNull(redone)
        assertEquals(0.3f, stack.current.adjustments.exposure)
        assertFalse(stack.canRedo)
    }

    @Test
    @DisplayName("undo at the beginning and redo at the end are safe no-ops")
    fun boundaries() {
        val stack = EditStack()
        assertNull(stack.undo())
        assertNull(stack.redo())
    }

    @Test
    @DisplayName("a new action clears the redo branch")
    fun newActionClearsRedo() {
        val stack = EditStack()
        stack.push(state(0.1f))
        stack.push(state(0.2f))
        stack.undo()
        assertTrue(stack.canRedo)
        stack.push(state(0.9f))
        assertFalse(stack.canRedo)
    }

    @Test
    @DisplayName("pushing the identical state is a no-op")
    fun identicalPushIsNoOp() {
        val stack = EditStack()
        stack.push(state(0.5f))
        stack.push(state(0.5f))
        assertEquals(1, stack.historyDepth)
    }

    @Test
    @DisplayName("a slider stroke collapses into a single undo step")
    fun strokeCollapses() {
        val stack = EditStack()
        stack.push(state(0.1f))

        stack.beginStroke()
        stack.updateDuringStroke(state(0.4f))
        stack.updateDuringStroke(state(0.8f))
        assertEquals(0.8f, stack.current.adjustments.exposure)
        assertEquals(1, stack.historyDepth, "the drag must not flood history")

        stack.endStroke()
        assertEquals(2, stack.historyDepth)
        stack.undo()
        assertEquals(0.1f, stack.current.adjustments.exposure, "undo should land on the pre-drag value")
    }

    @Test
    @DisplayName("a stroke that never moved leaves no history")
    fun emptyStrokeIsNoOp() {
        val stack = EditStack()
        stack.push(state(0.2f))
        stack.beginStroke()
        stack.endStroke()
        assertEquals(1, stack.historyDepth)
    }

    @Test
    @DisplayName("history is bounded")
    fun historyLimit() {
        val stack = EditStack(limit = 3)
        for (i in 1..10) stack.push(state(i / 10f))
        assertEquals(3, stack.historyDepth)
        // Only the last three bases survive: 0.7, 0.8 and 0.9.
        var stack2 = stack
        repeat(3) { stack2.undo() }
        assertEquals(0.7f, stack2.current.adjustments.exposure)
        assertNull(stack2.undo())
    }

    @Test
    @DisplayName("reset jumps back to the default look as one undoable step")
    fun reset() {
        val stack = EditStack()
        stack.push(state(0.7f))
        stack.push(state(0.9f))
        stack.reset()
        assertTrue(stack.current.isDefault)
        stack.undo()
        assertEquals(0.9f, stack.current.adjustments.exposure)
    }

    @Test
    @DisplayName("clearHistory keeps the current look but drops the steps")
    fun clearHistory() {
        val stack = EditStack()
        stack.push(state(0.4f))
        stack.clearHistory()
        assertEquals(0.4f, stack.current.adjustments.exposure)
        assertFalse(stack.canUndo)
    }

    @Test
    @DisplayName("deep undo/redo chains stay consistent")
    fun longChain() {
        val stack = EditStack()
        val expected = mutableListOf(0f)
        for (i in 1..20) {
            stack.push(state(i / 20f))
            expected.add(i / 20f)
        }
        for (i in 20 downTo 0) {
            assertEquals(expected[i], stack.current.adjustments.exposure)
            if (i > 0) stack.undo() else assertNull(stack.undo())
        }
        for (i in 1..20) {
            stack.redo()
            assertEquals(expected[i], stack.current.adjustments.exposure)
        }
    }
}
