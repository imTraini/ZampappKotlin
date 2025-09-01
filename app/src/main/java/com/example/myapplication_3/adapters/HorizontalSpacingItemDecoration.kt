package com.example.myapplication_3.utils // Assicurati che il package sia corretto

import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView

class HorizontalSpacingItemDecoration(private val spacing: Int) : RecyclerView.ItemDecoration() {
    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        // Aggiunge spazio a sinistra del primo elemento e a destra di tutti gli elementi
        outRect.right = spacing
        if (parent.getChildAdapterPosition(view) == 0) {
            outRect.left = spacing
        }
    }
}