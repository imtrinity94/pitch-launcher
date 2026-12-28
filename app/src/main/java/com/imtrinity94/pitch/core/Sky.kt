package com.imtrinity94.pitch.core

/** The weather outside as one simple drawing on a 24 by 24 square, made of lines only. */
enum class Sky(val label: String, val drawing: String) {
    SUN("Sunny", "M12 7.6a4.4 4.4 0 1 0 0 8.8a4.4 4.4 0 1 0 0-8.8ZM12 1.8v2.2M12 20v2.2M1.8 12h2.2M20 12h2.2M4.8 4.8l1.6 1.6M17.6 17.6l1.6 1.6M4.8 19.2l1.6-1.6M17.6 6.4l1.6-1.6"),
    MOON("Clear", "M20.2 14.4A8.6 8.6 0 1 1 9.6 3.8A6.8 6.8 0 0 0 20.2 14.4Z"),
    SOME_SUN("Partly cloudy", "M4.6 11.2A4 4 0 0 1 11.6 7.4M8 1.6v1.6M1.4 8.2h1.6M3.3 3.5l1.1 1.1M12.7 3.5l-1.1 1.1$NEAR"),
    SOME_MOON("Partly cloudy", "M4.4 12.6A5.4 5.4 0 0 1 8.2 2.8A4.6 4.6 0 0 0 11.8 7.6$NEAR"),
    CLOUD("Cloudy", "M7.2 18.8A4.6 4.6 0 0 1 6.8 9.6A6 6 0 0 1 18.2 9.2A4.85 4.85 0 0 1 17.4 18.8Z"),
    FOG("Fog", "$HIGH M4.6 18.4h14.8M7.6 22h8.8"),
    RAIN("Rain", "$HIGH M8.4 18.2l-1.1 3.6M12.7 18.2l-1.1 3.6M17 18.2l-1.1 3.6"),
    SNOW("Snow", "$HIGH M8 17.8v4.4M6.1 18.9l3.8 2.2M9.9 18.9l-3.8 2.2M16 17.8v4.4M14.1 18.9l3.8 2.2M17.9 18.9l-3.8 2.2"),
    HAIL("Hail", "$HIGH M7.4 17.9a.7.7 0 1 0 0 1.4a.7.7 0 1 0 0-1.4ZM12 20.6a.7.7 0 1 0 0 1.4a.7.7 0 1 0 0-1.4ZM16.6 17.9a.7.7 0 1 0 0 1.4a.7.7 0 1 0 0-1.4Z"),
    STORM("Storm", "M8 15.4H7.2A4 4 0 0 1 6.8 7.4A5.7 5.7 0 0 1 17.6 7A4.25 4.25 0 0 1 17 15.4M13 11.6l-3 5.2h4.2l-2.8 5.2");

    companion object {
        /** From the World Meteorological Organization's number for the weather, or null for one that is not known. */
        fun of(code: Int, day: Boolean): Sky? = when (code) {
            0 -> if (day) SUN else MOON
            1, 2 -> if (day) SOME_SUN else SOME_MOON
            3 -> CLOUD
            45, 48 -> FOG
            in 51..67, in 80..82 -> RAIN
            in 71..77, 85, 86 -> SNOW
            95 -> STORM
            96, 99 -> HAIL
            else -> null
        }
    }
}

/** A cloud in front of something, and one raised to leave room for what falls from it. */
private const val NEAR = "M9.8 20.8A3.9 3.9 0 0 1 9.4 13A5.2 5.2 0 0 1 19.4 12.6A4.15 4.15 0 0 1 18.6 20.8Z"
private const val HIGH = "M7.2 14.8A4 4 0 0 1 6.8 6.8A5.7 5.7 0 0 1 17.6 6.4A4.25 4.25 0 0 1 17 14.8Z"
