package app.foldscape.engine.gl

/** Draws frames on a [RenderLoop] thread. Every callback runs with a current GL context. */
interface FrameRenderer {
    /**
     * A new context exists, and nothing has been prepared yet. Preparing may take a second.
     *
     * @return true if something was drawn that is worth showing until then
     */
    fun onFirstLight(
        width: Int,
        height: Int,
    ): Boolean = false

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

    /** Nobody sees the surface any more. The last chance to keep something of it. */
    fun onHidden() = Unit

    /** The context is about to go away. Release GL objects. */
    fun onContextDestroyed()
}
