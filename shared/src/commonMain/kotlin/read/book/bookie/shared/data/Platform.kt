package read.book.bookie.shared.data

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
