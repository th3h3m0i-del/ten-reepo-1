package com.bosz.drawui.core.common

sealed interface AppError {
    val code: String
    val message: String
    val cause: Throwable?

    data class NotFound(
        override val message: String,
        override val code: String = "NOT_FOUND",
        override val cause: Throwable? = null
    ) : AppError

    data class Validation(
        override val message: String,
        override val code: String = "VALIDATION_ERROR",
        override val cause: Throwable? = null
    ) : AppError

    data class Conflict(
        override val message: String,
        override val code: String = "CONFLICT",
        override val cause: Throwable? = null
    ) : AppError

    data class ChecksumMismatch(
        override val message: String,
        val expectedSha256: String,
        val actualSha256: String,
        override val code: String = "CHECKSUM_MISMATCH",
        override val cause: Throwable? = null
    ) : AppError

    data class StorageIo(
        override val message: String,
        override val code: String = "STORAGE_IO",
        override val cause: Throwable? = null
    ) : AppError

    data class Database(
        override val message: String,
        override val code: String = "DATABASE_ERROR",
        override val cause: Throwable? = null
    ) : AppError

    data class Unexpected(
        override val message: String,
        override val code: String = "UNEXPECTED",
        override val cause: Throwable? = null
    ) : AppError
}

sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> =
    when (this) {
        is AppResult.Success -> AppResult.Success(transform(value))
        is AppResult.Failure -> this
    }

fun <T> AppResult<T>.getOrNull(): T? =
    when (this) {
        is AppResult.Success -> value
        is AppResult.Failure -> null
    }
