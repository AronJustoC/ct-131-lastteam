package dev.aron.tareo.ui

sealed interface UiEstado<out T> {
    data object Loading : UiEstado<Nothing>
    data class Success<T>(val datos: T) : UiEstado<T>
    data class Error(val mensaje: String) : UiEstado<Nothing>
}
