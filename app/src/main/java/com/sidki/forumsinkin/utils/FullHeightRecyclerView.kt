package com.sidki.forumsinkin.utils

import android.content.Context
import android.util.AttributeSet
import androidx.recyclerview.widget.RecyclerView
import android.view.View.MeasureSpec // Import MeasureSpec

class FullHeightRecyclerView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : RecyclerView(context, attrs, defStyleAttr) {

    // Mengesampingkan metode onMeasure untuk selalu menghitung tinggi penuh
    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        // Membuat MeasureSpec tinggi dengan mode AT_MOST dan ukuran yang sangat besar.
        // Ini secara efektif memberi tahu RecyclerView untuk mengukur dirinya
        // setinggi mungkin yang dibutuhkan oleh kontennya, tanpa batasan.
        val heightSpecCustom = MeasureSpec.makeMeasureSpec(Int.MAX_VALUE shr 2, MeasureSpec.AT_MOST)
        super.onMeasure(widthSpec, heightSpecCustom)
    }
}
