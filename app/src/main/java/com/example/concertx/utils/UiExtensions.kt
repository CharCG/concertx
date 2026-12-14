package com.example.concertx.utils

import android.content.Context
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import com.bumptech.glide.Glide
import com.example.concertx.ui.detail.ConcertDetailActivity

fun Context.toast(message: String) {
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

fun Context.openConcertDetail(concertId: Int) {
    startActivity(
        Intent(this, ConcertDetailActivity::class.java).putExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, concertId)
    )
}

fun ImageView.loadPoster(image: String) {
    val resId = context.resources.getIdentifier(image.substringBeforeLast('.'), "drawable", context.packageName)
    Glide.with(context)
        .load(if (resId != 0) resId else image)
        .into(this)
}

fun View.applyTopBarInsets() {
    val initialTopMargin = (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin ?: 0
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
        v.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = initialTopMargin + top
        }
        insets
    }
}

fun View.applyBottomBarInsets() {
    val initialBottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bottom = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
        v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, initialBottom + bottom)
        insets
    }
}
