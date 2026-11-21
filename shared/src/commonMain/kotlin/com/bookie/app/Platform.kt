package com.bookie.app

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
