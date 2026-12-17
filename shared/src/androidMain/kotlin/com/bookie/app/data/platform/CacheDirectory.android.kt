package com.bookie.app.data.platform

import okio.FileSystem
import okio.Path

// Android 에서 java.io.tmpdir 는 앱의 cacheDir 이다.
internal actual val cacheDirectory: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY
