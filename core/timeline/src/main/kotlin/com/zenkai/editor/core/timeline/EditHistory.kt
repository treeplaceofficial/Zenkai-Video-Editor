package com.zenkai.editor.core.timeline

/**
 * Bounded, deterministic Undo/Redo history stack for immutable timeline or project states.
 */
class EditHistory<T>(
    initialState: T,
    private val maxEntries: Int = 100,
) {
    private val undoStack = ArrayDeque<T>()
    private val redoStack = ArrayDeque<T>()

    var current: T = initialState
        private set

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val undoCount: Int get() = undoStack.size
    val redoCount: Int get() = redoStack.size

    fun push(nextState: T) {
        if (nextState == current) return
        undoStack.addLast(current)
        while (undoStack.size > maxEntries) {
            undoStack.removeFirst()
        }
        redoStack.clear()
        current = nextState
    }

    fun undo(): T? {
        if (undoStack.isEmpty()) return null
        redoStack.addLast(current)
        current = undoStack.removeLast()
        return current
    }

    fun redo(): T? {
        if (redoStack.isEmpty()) return null
        undoStack.addLast(current)
        current = redoStack.removeLast()
        return current
    }

    fun reset(state: T) {
        undoStack.clear()
        redoStack.clear()
        current = state
    }
}
