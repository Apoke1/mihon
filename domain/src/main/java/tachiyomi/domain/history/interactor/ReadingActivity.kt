package tachiyomi.domain.history.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.history.model.ReadingSlice
import tachiyomi.domain.history.repository.HistoryRepository

@Inject
class ReadingActivity(private val repository: HistoryRepository) {

    suspend fun record(slice: ReadingSlice) = repository.recordSlice(slice)

    suspend fun since(time: Long) = repository.readingSlices(time)

    suspend fun clear() = repository.clearSlices()
}
