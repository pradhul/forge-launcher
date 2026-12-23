package com.pradhul.forge.wallpaper

/**
 * Cover-fit crop: the picture always fills the view. Pan and zoom cannot
 * create empty edges.
 */
data class CropWindow(
    val imageWidth: Int,
    val imageHeight: Int,
    val viewWidth: Int,
    val viewHeight: Int,
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float
) {
    data class SourceRect(
        val left: Int,
        val top: Int,
        val width: Int,
        val height: Int
    )

    companion object {
        const val SOFT_SCALE = 1.01f
        const val MAX_ZOOM = 8f

        fun cover(
            imageWidth: Int,
            imageHeight: Int,
            viewWidth: Int,
            viewHeight: Int
        ): CropWindow {
            val min = minScale(imageWidth, imageHeight, viewWidth, viewHeight)
            val scaledW = imageWidth * min
            val scaledH = imageHeight * min
            return CropWindow(
                imageWidth = imageWidth,
                imageHeight = imageHeight,
                viewWidth = viewWidth,
                viewHeight = viewHeight,
                scale = min,
                offsetX = (viewWidth - scaledW) / 2f,
                offsetY = (viewHeight - scaledH) / 2f
            ).clamp()
        }

        fun minScale(imageWidth: Int, imageHeight: Int, viewWidth: Int, viewHeight: Int): Float {
            if (imageWidth <= 0 || imageHeight <= 0 || viewWidth <= 0 || viewHeight <= 0) {
                return 1f
            }
            return maxOf(
                viewWidth.toFloat() / imageWidth,
                viewHeight.toFloat() / imageHeight
            )
        }
    }

    fun maxScale(): Float = minScale() * MAX_ZOOM

    fun minScale(): Float = minScale(imageWidth, imageHeight, viewWidth, viewHeight)

    fun withView(viewWidth: Int, viewHeight: Int): CropWindow {
        if (viewWidth == this.viewWidth && viewHeight == this.viewHeight) return this
        val next = copy(viewWidth = viewWidth, viewHeight = viewHeight)
        val min = next.minScale()
        val scale = if (this.scale < min) min else this.scale
        return next.copy(scale = scale).clamp()
    }

    fun pan(dx: Float, dy: Float): CropWindow =
        copy(offsetX = offsetX + dx, offsetY = offsetY + dy).clamp()

    fun zoom(focusX: Float, focusY: Float, factor: Float): CropWindow {
        val min = minScale()
        val nextScale = (scale * factor).coerceIn(min, maxScale())
        if (nextScale == scale) return clamp()
        val imgX = (focusX - offsetX) / scale
        val imgY = (focusY - offsetY) / scale
        return copy(
            scale = nextScale,
            offsetX = focusX - imgX * nextScale,
            offsetY = focusY - imgY * nextScale
        ).clamp()
    }

    fun clamp(): CropWindow {
        val min = minScale()
        val s = scale.coerceAtLeast(min)
        val scaledW = imageWidth * s
        val scaledH = imageHeight * s
        val minX = viewWidth - scaledW
        val minY = viewHeight - scaledH
        val x = if (scaledW <= viewWidth) (viewWidth - scaledW) / 2f
        else offsetX.coerceIn(minX, 0f)
        val y = if (scaledH <= viewHeight) (viewHeight - scaledH) / 2f
        else offsetY.coerceIn(minY, 0f)
        return copy(scale = s, offsetX = x, offsetY = y)
    }

    /** True when the current crop is upscaling source pixels on this screen. */
    fun looksSoft(): Boolean = scale > SOFT_SCALE

    fun sourceRect(): SourceRect {
        val s = scale.coerceAtLeast(0.0001f)
        val left = (-offsetX / s).coerceIn(0f, imageWidth.toFloat())
        val top = (-offsetY / s).coerceIn(0f, imageHeight.toFloat())
        val width = (viewWidth / s).coerceAtMost(imageWidth - left)
        val height = (viewHeight / s).coerceAtMost(imageHeight - top)
        val w = width.toInt().coerceAtLeast(1).coerceAtMost(imageWidth)
        val h = height.toInt().coerceAtLeast(1).coerceAtMost(imageHeight)
        val l = left.toInt().coerceIn(0, imageWidth - w)
        val t = top.toInt().coerceIn(0, imageHeight - h)
        return SourceRect(l, t, w, h)
    }
}
