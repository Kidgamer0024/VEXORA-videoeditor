package com.kidgamer0022.VEXORA1.pro.model

import java.util.UUID

enum class TrackType(val label: String, val colorHex: Long) {
    MAIN_VIDEO("Main Video", 0xFF1E3A5F),
    OVERLAY("Overlay", 0xFF2A2050),
    EFFECTS("Effects Layer", 0xFF432860),
    ELEMENT("Element", 0xFF1A4F5A),
    TEXT_STICKER("Text", 0xFF5A381E),
    SHAPE("Shape", 0xFF6B3F2E),
    AUDIO("Audio Track", 0xFF144D38)
}

data class Track(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: TrackType,
    val isMuted: Boolean = false,
    val isLocked: Boolean = false,
    val isVisible: Boolean = true,
    val isSolo: Boolean = false,
    val muteGroup: String? = null,
    val colorTagHex: Long? = null,
    val clips: List<ClipItem> = emptyList()
)
