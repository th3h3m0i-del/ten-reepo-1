package com.bosz.drawui.core.common

import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

interface IdGenerator {
    fun newId(prefix: String = ""): String
}

class UuidIdGenerator : IdGenerator {
    override fun newId(prefix: String): String {
        val raw = UUID.randomUUID().toString()
        return if (prefix.isBlank()) raw else "${prefix}_$raw"
    }
}

interface AppClock {
    fun nowEpochMillis(): Long
}

class SystemAppClock : AppClock {
    override fun nowEpochMillis(): Long = System.currentTimeMillis()
}

interface DispatcherProvider {
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
    val main: CoroutineDispatcher
}

class DefaultDispatcherProvider : DispatcherProvider {
    override val io: CoroutineDispatcher = Dispatchers.IO
    override val default: CoroutineDispatcher = Dispatchers.Default
    override val main: CoroutineDispatcher = Dispatchers.Main
}
