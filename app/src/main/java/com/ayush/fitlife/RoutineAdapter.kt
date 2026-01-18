package com.ayush.fitlife

import android.view.GestureDetector
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Collections

class RoutineAdapter(
    private var routines: List<Routine>,
    private val onItemClick: (Routine) -> Unit,
    private val onDoubleTap: (Routine) -> Unit,
    private val onDeleteClick: (Routine) -> Unit
) : RecyclerView.Adapter<RoutineAdapter.RoutineViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RoutineViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_routine, parent, false)
        return RoutineViewHolder(view, onItemClick, onDoubleTap, onDeleteClick)
    }

    override fun onBindViewHolder(holder: RoutineViewHolder, position: Int) {
        val routine = routines.getOrNull(position) ?: return
        holder.bind(routine)
    }

    override fun getItemCount(): Int = routines.size

    fun updateRoutines(newRoutines: List<Routine>) {
        this.routines = newRoutines
        notifyDataSetChanged()
    }

    // --- ADDED THIS HELPER FOR SMS DELEGATION ---
    fun getCurrentRoutines(): List<Routine> {
        return routines
    }

    fun getRoutineAt(position: Int): Routine? {
        return routines.getOrNull(position)
    }

    fun moveItem(fromPosition: Int, toPosition: Int): List<Routine> {
        val mutableList = routines.toMutableList()
        if (fromPosition in mutableList.indices && toPosition in mutableList.indices) {
            Collections.swap(mutableList, fromPosition, toPosition)
            routines = mutableList
            notifyItemMoved(fromPosition, toPosition)
        }
        return routines
    }

    class RoutineViewHolder(
        itemView: View,
        private val onItemClick: (Routine) -> Unit,
        private val onDoubleTap: (Routine) -> Unit,
        private val onDeleteClick: (Routine) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        private val txtRoutineName: TextView = itemView.findViewById(R.id.txtRoutineName)
        private val txtDayOfWeek: TextView = itemView.findViewById(R.id.txtDayOfWeek)
        private val imgCompletedCheck: ImageView = itemView.findViewById(R.id.imgCompletedCheck)
        private val btnMenu: ImageView = itemView.findViewById(R.id.btnMenu)
        private val imgRoutineIcon: ImageView = itemView.findViewById(R.id.imgRoutineIcon)

        fun bind(routine: Routine) {
            txtRoutineName.text = if (routine.isPinned) "📌 ${routine.name}" else routine.name
            txtDayOfWeek.text = routine.dayOfWeek
            imgCompletedCheck.visibility = if (routine.isCompleted) View.VISIBLE else View.GONE

            val iconRes = when (routine.name) {
                "Full-Body Strength" -> R.drawable.ic_dumbbell
                "HIIT Cardio" -> R.drawable.ic_fire
                "Morning Yoga Flow" -> R.drawable.ic_yoga_lotus
                else -> R.drawable.ic_fitness
            }
            imgRoutineIcon.setImageResource(iconRes)

            btnMenu.setOnClickListener { view ->
                showPopupMenu(view, routine)
            }

            val gestureDetector = GestureDetector(itemView.context, object : GestureDetector.SimpleOnGestureListener() {
                override fun onDoubleTap(e: MotionEvent): Boolean {
                    onDoubleTap(routine)
                    return true
                }

                override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                    onItemClick(routine)
                    return true
                }
            })

            itemView.setOnTouchListener { v, event ->
                gestureDetector.onTouchEvent(event)
                if (event.action == MotionEvent.ACTION_DOWN) {
                    v.isPressed = true
                } else if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
                    v.isPressed = false
                }
                true
            }
        }

        private fun showPopupMenu(view: View, routine: Routine) {
            val popup = PopupMenu(view.context, view)
            popup.menu.add("Edit")
            popup.menu.add("Delete")

            popup.setOnMenuItemClickListener { item ->
                when (item.title) {
                    "Edit" -> onItemClick(routine)
                    "Delete" -> showDeleteConfirmation(routine)
                }
                true
            }
            popup.show()
        }

        private fun showDeleteConfirmation(routine: Routine) {
            MaterialAlertDialogBuilder(itemView.context)
                .setTitle("Delete Routine")
                .setMessage("Are you sure you want to delete '${routine.name}'?")
                .setPositiveButton("Delete") { _, _ ->
                    onDeleteClick(routine)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }
}