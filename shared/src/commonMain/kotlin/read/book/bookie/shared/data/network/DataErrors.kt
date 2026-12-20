package read.book.bookie.shared.data.network

import read.book.bookie.shared.domain.common.DataError
import io.ktor.client.plugins.ResponseException
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException

/** 통신·파싱 예외를 [DataError] 로 바꾼다. 저장소의 공개 함수는 모두 이것으로 감싼다. */
internal suspend fun <T> mapDataErrors(block: suspend () -> T): T =
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: DataError) {
        throw e
    } catch (e: IOException) {
        throw DataError.Network(e)
    } catch (e: ResponseException) {
        throw DataError.Http(e.response.status.value, e)
    } catch (e: SerializationException) {
        throw DataError.InvalidData(e)
    } catch (e: IllegalStateException) {
        throw DataError.InvalidData(e)
    }
