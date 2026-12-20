package read.book.bookie.shared.data.network

/**
 * 서버 설정. DI 로 주입하므로 빌드 종류별로 다른 값을 넣을 수 있다.
 *
 * @param devUserName 개발용 로그인([read.book.bookie.shared.data.auth.DevAuthenticator])에 쓰는 이름
 */
internal data class ApiConfig(
    val baseUrl: String,
    val devUserName: String,
) {
    companion object {
        /** 개발 서버. 개발용 로그인만 되므로 배포 빌드에서는 쓰지 않는다. */
        val Dev =
            ApiConfig(
                baseUrl = "https://bookie-backend-scivixadeq-du.a.run.app/",
                devUserName = "bookie-mo-dev",
            )
    }
}
