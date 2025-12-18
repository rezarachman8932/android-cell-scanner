package com.app.pillar.ext

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.app.pillar.R

fun FrameLayout.slideUp(duration: Long = 300) {
    this.visibility = View.VISIBLE
    this.alpha = 0f
    this.translationY = this.height.toFloat()

    animate()
        .translationY(0f)
        .alpha(1f)
        .setDuration(duration)
        .start()
}

fun FrameLayout.slideDown(duration: Long = 300) {
    animate()
        .translationY(this.height.toFloat())
        .alpha(0f)
        .setDuration(duration)
        .withEndAction {
            this.visibility = View.GONE
        }
        .start()
}

fun Int.dpToPx(context: Context): Int =
    (this * context.resources.displayMetrics.density).toInt()

fun createDivider(context: Context): View {
    return View(context).apply {
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            1.dpToPx(context)
        ).apply {
            topMargin = 8.dpToPx(context)
            bottomMargin = 4.dpToPx(context)
        }
        setBackgroundColor(context.getColor(R.color.grey_soft))
    }
}