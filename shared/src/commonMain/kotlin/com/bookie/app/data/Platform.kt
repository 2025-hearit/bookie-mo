package com.bookie.app.data

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
