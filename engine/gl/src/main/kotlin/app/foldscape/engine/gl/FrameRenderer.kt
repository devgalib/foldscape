package app.foldscape.engine.gl

/** Draws frames on a [RenderLoop] thread. Every callback runs with a current GL context. */
interface FrameRenderer {
    /** A new context exists. Everything created in an earlier one is gone. */
    fun onContextCreated()

    fun onSurfaceChanged(
        width: Int,
        height: Int,
    )

    /**
     * Draws one frame.
     *
     * @param frameTimeNanos vsync timestamp
     * @return desired frames per second, or 0 to sleep until [RenderLoop.requestFrame] or the end of [napMillis].
     */
    fun onDrawFrame(frameTimeNanos: Long): Int

    /**
     * How long the last picture stays right when [onDrawFrame] returned 0, in milliseconds.
     *
     * Lets a scene in which nothing moves still turn the page of a clock.
     */
    val napMillis: Long get() = Long.MAX_VALUE

    /** The context is about to go away. Release GL objects. */
    fun onContextDestroyed()
}
