package read.book.bookie.shared.domain.common

/**
 * 저장소가 밖으로 던지는 실패. 화면은 이 종류만 보고 문구를 고른다.
 *
 * 원래 예외 메시지에는 서명 URL 이 들어갈 수 있어 [message] 로 옮기지 않고 [cause] 로만 남긴다.
 */
sealed class DataError(
    cause: Throwable?,
) : Exception(null, cause) {
    /** 서버에 닿지 못했다 (연결 끊김, 시간 초과). */
    class Network(
        cause: Throwable? = null,
    ) : DataError(cause)

    /** 서버가 실패로 답했다. */
    class Http(
        val status: Int,
        cause: Throwable? = null,
    ) : DataError(cause)

    /** 받은 데이터를 읽을 수 없다 (형식 오류, sha256 불일치). */
    class InvalidData(
        cause: Throwable? = null,
    ) : DataError(cause)
}
