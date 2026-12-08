package com.bookie.app.data.platform

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
