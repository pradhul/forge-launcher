package com.pradhul.forge.wallpaper

/**
 * What a SEND share gave us. The image extra is preferred when it can be
 * decoded; the pin link is the fallback when the image is missing or unreadable.
 */
data class SharePayload(
    val imageUri: String?,
    val text: String?,
    val mime: String?
) {
    val hasImage: Boolean get() = !imageUri.isNullOrBlank()
    val hasText: Boolean get() = !text.isNullOrBlank()
}

enum class SharePlan {
    IMAGE,
    PIN,
    IMAGE_THEN_PIN,
    EMPTY
}

object ShareIntentLogic {
    fun plan(payload: SharePayload): SharePlan = when {
        payload.hasImage && payload.hasText -> SharePlan.IMAGE_THEN_PIN
        payload.hasImage -> SharePlan.IMAGE
        payload.hasText -> SharePlan.PIN
        else -> SharePlan.EMPTY
    }

    fun pinFromText(text: String?): PinterestLink? = PinterestLinks.extract(text)
}
