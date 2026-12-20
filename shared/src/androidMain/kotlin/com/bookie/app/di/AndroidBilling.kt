package com.bookie.app.di

import android.app.Activity
import com.bookie.app.AppBilling
import com.bookie.app.createAppBilling
import com.bookie.app.data.billing.PlayStoreBilling

/**
 * Android 진입점에서 책 구매를 조립한다. Play 결제 연결은 앱 전체에서 하나, 구매 창은 지금 [activity] 위에 연다.
 * 서버는 로그인 저장소([AuthRepositoryHolder])의 토큰 클라이언트로 부른다.
 */
fun createAndroidAppBilling(activity: Activity): AppBilling {
    val billing = PlayStoreBilling.get(activity).also { it.attach(activity) }
    return createAppBilling(AuthRepositoryHolder.get(activity), billing)
}
