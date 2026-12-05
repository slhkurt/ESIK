package com.esik.app.data.local

import androidx.room.TypeConverter
import com.esik.app.data.model.ChatMessageRole
import com.esik.app.data.model.EsikModelConverters
import com.esik.app.data.model.LocationSelection
import java.util.Base64

class EsikRoomConverters {
    @TypeConverter
    fun chatRoleToString(value: ChatMessageRole?): String? = value?.name

    @TypeConverter
    fun stringToChatRole(value: String?): ChatMessageRole? =
        value?.let(EsikModelConverters::chatRoleFromString)

    @TypeConverter
    fun locationToString(value: LocationSelection?): String? {
        if (value == null) return null
        val fields = listOf(
            value.scope.name,
            value.countryCode,
            value.country,
            value.region,
            value.city
        )
        return fields.joinToString(".") { field ->
            if (field.isEmpty()) "~" else Base64.getUrlEncoder().withoutPadding()
                .encodeToString(field.toByteArray(Charsets.UTF_8))
        }
    }

    @TypeConverter
    fun stringToLocation(value: String?): LocationSelection? {
        if (value == null) return null
        val fields = value.split(".").map { encoded ->
            if (encoded == "~") "" else String(Base64.getUrlDecoder().decode(encoded), Charsets.UTF_8)
        }
        require(fields.size == 5) { "Invalid serialized ESIK location" }
        return EsikModelConverters.locationFromFields(
            scope = fields[0],
            countryCode = fields[1],
            country = fields[2],
            region = fields[3],
            city = fields[4]
        )
    }
}