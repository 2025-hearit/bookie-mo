package read.book.bookie.shared.data.network

/**
 * 서버 설정. DI 로 주입하므로 빌드 종류별로 다른 값을 넣을 수 있다.
 *
 * @param devUserName 개발용 로그인([read.book.bookie.shared.data.auth.BackendDevelopmentSignIn])에 쓰는 이름
 */
internal data class ApiConfig(
    val baseUrl: String,
    val devUserName: String,
) {
    companion object {
        /** 모바일 앱 개발 서버. */
        val Dev =
            ApiConfig(
                baseUrl = "https://bookie-backend-scivixadeq-du.a.run.app/",
                devUserName = "bookie-mo-dev",
            )
    }
}
