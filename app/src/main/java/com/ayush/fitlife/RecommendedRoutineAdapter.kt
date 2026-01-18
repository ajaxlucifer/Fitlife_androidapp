package com.ayush.fitlife

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

data class RecommendedRoutine(val title: String, val imageResId: Int, val equipment: String)

class RecommendedRoutineAdapter(
    private val recommendedRoutines: List<RecommendedRoutine>,
    private val onItemClick: (RecommendedRoutine) -> Unit
) : RecyclerView.Adapter<RecommendedRoutineAdapter.RecommendedRoutineViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecommendedRoutineViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_recommended_routine, parent, false)
        return RecommendedRoutineViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecommendedRoutineViewHolder, position: Int) {
        val routine = recommendedRoutines[position]
        holder.bind(routine, onItemClick)
    }

    override fun getItemCount(): Int = recommendedRoutines.size

    class RecommendedRoutineViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imgRecommended: ImageView = itemView.findViewById(R.id.imgRecommended)
        private val txtRecommendedTitle: TextView = itemView.findViewById(R.id.txtRecommendedTitle)

        fun bind(routine: RecommendedRoutine, onItemClick: (RecommendedRoutine) -> Unit) {
            txtRecommendedTitle.text = routine.title
            imgRecommended.setImageResource(routine.imageResId)
            itemView.setOnClickListener { onItemClick(routine) }
        }
    }
}
