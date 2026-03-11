package com.reguchatai.llamaandroid.error

sealed class AppError : Exception() {
    data class NetworkError(
        override val message: String,
        val code: Int? = null,
        override val cause: Throwable? = null
    ) : AppError()

    data class ModelError(
        override val message: String,
        override val cause: Throwable? = null
    ) : AppError()

    data class DatabaseError(
        override val message: String,
        override val cause: Throwable? = null
    ) : AppError()

    data class StateError(
        override val message: String,
        override val cause: Throwable? = null
    ) : AppError()

    data class NavigationError(
        override val message: String,
        override val cause: Throwable? = null
    ) : AppError()

    data class ResourceError(
        override val message: String,
        override val cause: Throwable? = null
    ) : AppError()

    data class GeneralError(
        override val message: String,
        override val cause: Throwable? = null
    ) : AppError()

    val userMessage: String
        get() = when (this) {
            is NetworkError -> "Network error: ${message.takeIf { it.isNotBlank() } 
                ?: "Unable to connect"}"
            is ModelError -> "Model error: ${message.takeIf { it.isNotBlank() } 
                ?: "Unable to process"}"
            is DatabaseError -> "Storage error: ${message.takeIf { it.isNotBlank() } 
                ?: "Unable to save data"}"
            is StateError -> "App state error: ${message.takeIf { it.isNotBlank() } 
                ?: "Unable to maintain state"}"
            is GeneralError -> message.takeIf { it.isNotBlank() } 
                ?: "An unexpected error occurred"
            is ResourceError -> "Resource error: ${message.takeIf { it.isNotBlank() }
                ?: "Insufficient resources available"}"
            is NavigationError -> "Navigation error: ${message.takeIf { it.isNotBlank() }
                ?: "Unable to navigate"}"
        }

    companion object {
        fun fromException(throwable: Throwable): AppError {
            return when (throwable) {
                is AppError -> throwable
                else -> GeneralError(
                    message = throwable.message ?: "An unknown error occurred",
                    cause = throwable
                )
            }
        }
    }
}

sealed interface ErrorRecoveryAction {
    object Retry : ErrorRecoveryAction
    object Cancel : ErrorRecoveryAction
    object Reset : ErrorRecoveryAction
    data class Custom(val action: () -> Unit) : ErrorRecoveryAction
}