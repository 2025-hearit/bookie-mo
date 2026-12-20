package com.bookie.app.data.platform

/** 암호용 난수. Android 는 SecureRandom, iOS 는 SecRandomCopyBytes */
internal expect fun secureRandomBytes(size: Int): ByteArray
