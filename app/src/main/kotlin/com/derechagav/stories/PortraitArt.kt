package com.derechagav.stories

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.derechagav.R
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.SeaMist

/**
 * The [story]'s portrait for the lock screen and the notification, [size] pixels square: its
 * image, or, as in the app, its initials on pale sea if it has none.
 */
fun portraitArt(context: Context, story: Story, size: Int = 512): Bitmap {
    story.image?.let { image ->
        BitmapFactory.decodeFile(Uri.parse(image.uri).path)?.let { return Bitmap.createScaledBitmap(it, size, size, true) }
    }
    return initialsArt(context, story.name, size)
}

private fun initialsArt(context: Context, person: String, size: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(SeaMist.toArgb())
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Ink.toArgb()
        textAlign = Paint.Align.CENTER
        textSize = size * 0.4f
        typeface = ResourcesCompat.getFont(context, R.font.rubik_extrabold)
    }
    // Centres the letters on the middle of their height, not on their baseline.
    val baseline = size / 2f - (paint.descent() + paint.ascent()) / 2f
    canvas.drawText(initials(person), size / 2f, baseline, paint)
    return bitmap
}
