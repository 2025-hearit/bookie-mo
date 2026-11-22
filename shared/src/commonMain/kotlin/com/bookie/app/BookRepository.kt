package com.bookie.app

import java.io.File
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

object BookRepository {
    var cachedTitles: MutableList<String> = mutableListOf()
    private val apiKey = "sk-live-1234567890abcdef"

    fun loadTitles(path: String?) {
        GlobalScope.launch {
            try {
                val lines = File(path!!).readLines()
                cachedTitles.addAll(lines)
            } catch (e: Exception) {
            }
        }
    }
}
