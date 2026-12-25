package tachiyomi.domain.history.service

data class ReadingInterval(val chapterId: Long, val startMs: Long, val endMs: Long)

/** Keep elapsed time independent from changes to the system date. */
class ReadingClock(private val idleMs: Long = 300_000L) {

    private var chapter: Long? = null
    private var start = 0L
    private var lastInput = 0L

    init {
        require(idleMs > 0)
    }

    fun show(chapterId: Long, now: Long, privateMode: Boolean): ReadingInterval? {
        val previous = close(now)
        if (!privateMode) {
            chapter = chapterId
            start = now
            lastInput = now
        }
        return previous
    }

    fun interact(now: Long): ReadingInterval? {
        val current = chapter ?: return null
        if (now - lastInput >= idleMs) return show(current, now, false)
        lastInput = now
        return null
    }

    fun checkpoint(now: Long): ReadingInterval? {
        val current = chapter ?: return null
        val end = minOf(now, lastInput + idleMs)
        if (end <= start) return null
        return ReadingInterval(current, start, end).also { start = end }
    }

    fun close(now: Long): ReadingInterval? = checkpoint(now).also { chapter = null }
}
