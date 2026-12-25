package com.hybridz.app.model

data class VoiceRoom(
    val id: String,
    val title: String,
    val hostName: String,
    val listenerCount: Int,
    val tag: String
)

data class Seat(
    val index: Int,
    val userName: String? = null,
    val isHost: Boolean = false,
    val isSpeaking: Boolean = false,
    val isMuted: Boolean = false
)

val sampleRooms = listOf(
    VoiceRoom("1", "HYBRIDZ Night Chill 🎧", "Arjun", 128, "Music & VC"),
    VoiceRoom("2", "Late Night Talks", "Nila", 84, "Malayalam"),
    VoiceRoom("3", "DJ Bass & Echo Lab", "Karthik", 215, "400% Gain Room")
)
