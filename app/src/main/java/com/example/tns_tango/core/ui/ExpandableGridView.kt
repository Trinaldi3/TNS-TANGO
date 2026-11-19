package com.example.tns_tango.core.ui

import android.content.Context
import android.util.AttributeSet
import android.widget.GridView

/**
 * GridView yang menyesuaikan tingginya sesuai total konten di dalam ScrollView,
 * sehingga tidak memiliki scrollbar internal yang bertabrakan dengan ScrollView.
 */
class ExpandableGridView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : GridView(context, attrs, defStyleAttr) {

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val expandSpec = MeasureSpec.makeMeasureSpec(
            Int.MAX_VALUE shr 2,
            MeasureSpec.AT_MOST
        )
        super.onMeasure(widthMeasureSpec, expandSpec)
    }
}
