package app.foldscape.engine.core

import java.util.concurrent.ExecutionException
import java.util.concurrent.FutureTask
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

/**
 * Work that starts at once on a thread of its own, while the caller does something else.
 *
 * Meant for the rare second in which a scene is prepared. The thread ends with the work.
 */
class Ahead<T>(
    work: () -> T,
) {
    private val task = FutureTask(work)

    init {
        thread(name = "foldscape-ahead", block = task::run)
    }

    /** The result, as soon as it is there. A failure of the work is thrown here. */
    fun get(): T =
        try {
            task.get()
        } catch (error: ExecutionException) {
            throw error.cause ?: error
        }
}

/**
 * Shares out the numbers from 0 until [count] among [workers] threads, the calling one included, and waits for all.
 *
 * Every worker calls [prepare] once and gets its own tools that way, so these need not be thread-safe.
 */
fun <T> shareOut(
    count: Int,
    workers: Int,
    prepare: () -> T,
    work: (T, Int) -> Unit,
) {
    val next = AtomicInteger()
    val shift = {
        val tools = prepare()
        while (true) {
            val index = next.getAndIncrement()
            if (index >= count) break
            work(tools, index)
        }
    }
    val others = List((minOf(workers, count) - 1).coerceAtLeast(0)) { Ahead(shift) }
    try {
        shift()
    } finally {
        others.forEach { it.get() }
    }
}
