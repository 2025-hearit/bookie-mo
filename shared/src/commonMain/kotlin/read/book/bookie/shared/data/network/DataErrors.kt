package read.book.bookie.shared.data.network

import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.plugins.ResponseException
import io.ktor.serialization.ContentConvertException
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import read.book.bookie.shared.domain.common.DataError

/** 통신·파싱 예외를 [DataError] 로 바꾼다. 저장소의 공개 함수는 모두 이것으로 감싼다. */
internal suspend fun <T> mapDataErrors(block: suspend () -> T): T =
    try {
        block()
    } catch (e: CancellationException) {
        // 화면을 벗어나는 등으로 요청이 취소되면 코루틴의 취소를 그대로 전파한다.
        throw e
    } catch (e: DataError) {
        // 이미 분류된 오류의 유형과 원인을 유지한다.
        throw e
    } catch (e: IOException) {
        // 연결이 끊기거나 응답을 읽지 못한 경우다.
        throw DataError.Network(e)
    } catch (e: ResponseException) {
        // 서버가 401, 404, 500 같은 실패 상태로 응답한 경우 상태 코드를 보존한다.
        throw DataError.Http(e.response.status.value, e)
    } catch (e: ContentConvertException) {
        // 필수 JSON 필드 누락 등으로 Ktor가 응답을 DTO로 변환하지 못한 경우다.
        throw DataError.InvalidData(e)
    } catch (e: NoTransformationFoundException) {
        // JSON DTO를 요청했는데 text/plain 응답이 오는 등 적용할 변환기가 없는 경우다.
        throw DataError.InvalidData(e)
    } catch (e: SerializationException) {
        // decodeFromString으로 장 파일을 직접 읽는 등 역직렬화에 실패한 경우다.
        throw DataError.InvalidData(e)
    } catch (e: IllegalStateException) {
        // 장 파일 URL 누락이나 체크섬 불일치처럼 check 또는 checkNotNull로 검증한 데이터가 유효하지 않은 경우를 처리한다.
        throw DataError.InvalidData(e)
    }
