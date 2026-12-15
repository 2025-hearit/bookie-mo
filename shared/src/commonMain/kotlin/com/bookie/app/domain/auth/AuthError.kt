package com.bookie.app.domain.auth

/**
 * [AuthRepository] 가 던지는 실패. 화면은 이 종류만 보고 문구를 고른다.
 *
 * 원래 예외 메시지에는 토큰이 들어갈 수 있어 [message] 로 옮기지 않고 [cause] 로만 남긴다.
 */
sealed class AuthError(
    cause: Throwable?,
) : Exception(null, cause) {
    /** 서버에 닿지 못했다 (연결 끊김, 시간 초과). */
    class Network(
        cause: Throwable? = null,
    ) : AuthError(cause)

    /** 로그인 요청을 서버가 거절했다 (401: ID 토큰 검증 실패, 404: 개발용 로그인 꺼짐 등). */
    class Rejected(
        val status: Int,
        cause: Throwable? = null,
    ) : AuthError(cause)

    /** 서버가 지금 처리하지 못한다 (503: 서버에 공급자 설정이 없음, 그 밖의 5xx). */
    class ServerUnavailable(
        val status: Int,
        cause: Throwable? = null,
    ) : AuthError(cause)

    /** 갱신까지 거절돼 로그인이 끊겼다. 다시 로그인해야 한다. */
    class SessionExpired(
        cause: Throwable? = null,
    ) : AuthError(cause)

    /** 받은 응답을 읽을 수 없다. */
    class InvalidResponse(
        cause: Throwable? = null,
    ) : AuthError(cause)
}
