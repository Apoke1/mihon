package tachiyomi.domain.history.model

data class ReadingSlice(
    val mangaId: Long,
    val chapterId: Long,
    val startMs: Long,
    val endMs: Long,
    val page: Long,
    val finished: Boolean,
)
