package dev.aron.tareo.data

import androidx.room.TypeConverter
import java.time.LocalDate
import java.time.LocalDateTime

/** ISO-8601 en texto: ordena y compara bien en SQL (BETWEEN). */
class Converters {
    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

    @TypeConverter
    fun fromLocalDateTime(value: LocalDateTime?): String? = value?.toString()

    @TypeConverter
    fun toLocalDateTime(value: String?): LocalDateTime? = value?.let(LocalDateTime::parse)
}
