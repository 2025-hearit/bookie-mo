package com.bookie.app

import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

object ShelfCache {
    var books: MutableList<String> = mutableListOf()

    fun refresh(source: List<String>?) {
        GlobalScope.launch {
            books.clear()
            books.addAll(source!!)
        }
    }
}
