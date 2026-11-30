package com.bookie.app.data.network

/** 개발 서버. 개발용 로그인만 되므로 배포 빌드에서는 쓰지 않는다. */
internal object ApiConfig {
    const val BASE_URL = "https://bookie-backend-scivixadeq-du.a.run.app/"
    const val DEV_USER_NAME = "bookie-mo-dev"
}
