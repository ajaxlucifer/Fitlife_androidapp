package com.ayush.fitlife

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class WorkoutFragment : Fragment() {

    private lateinit var recyclerMyRoutines: RecyclerView
    private lateinit var recyclerRecommended: RecyclerView
    private var routineAdapter: RoutineAdapter? = null
    private lateinit var recommendedAdapter: RecommendedRoutineAdapter
    private lateinit var database: AppDatabase
    private lateinit var layoutEmptyState: View

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_workout, container, false)

        database = AppDatabase.getDatabase(requireContext())

        layoutEmptyState = view.findViewById(R.id.layoutEmptyState)
        val btnAddRoutine = view.findViewById<MaterialButton>(R.id.btnAddRoutine)

        // My Routines
        recyclerMyRoutines = view.findViewById(R.id.recyclerMyRoutines)
        recyclerMyRoutines.layoutManager = LinearLayoutManager(requireContext())

        viewLifecycleOwner.lifecycleScope.launch {
            database.routineDao().getAllRoutines().collect { routines ->
                if (!isAdded) return@collect

                if (routineAdapter != null) {
                    routineAdapter?.updateRoutines(routines)
                } else {
                    routineAdapter = RoutineAdapter(
                        routines,
                        onItemClick = { routine ->
                            val intent = Intent(requireContext(), AddEditRoutineActivity::class.java)
                            intent.putExtra("ROUTINE_ID", routine.id)
                            startActivity(intent)
                        },
                        onDoubleTap = { routine ->
                            togglePin(routine)
                        },
                        onDeleteClick = { routine ->
                            deleteRoutine(routine) // safe now
                        }
                    )
                    recyclerMyRoutines.adapter = routineAdapter
                    attachItemTouchHelper()
                }

                updateUIState(routines)
            }
        }

        // Recommended Routines
        recyclerRecommended = view.findViewById(R.id.recyclerRecommended)
        recyclerRecommended.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)

        val recommendedRoutines = listOf(
            RecommendedRoutine("Full-Body Strength", R.drawable.ic_dumbbell, "Dumbbells, Bench"),
            RecommendedRoutine("HIIT Cardio", R.drawable.ic_fire, "No equipment"),
            RecommendedRoutine("Morning Yoga Flow", R.drawable.ic_yoga_lotus, "Yoga Mat")
        )

        recommendedAdapter = RecommendedRoutineAdapter(recommendedRoutines) { routine ->
            saveRecommendedToPlan(routine)
        }
        recyclerRecommended.adapter = recommendedAdapter

        btnAddRoutine.setOnClickListener {
            startActivity(Intent(requireContext(), AddEditRoutineActivity::class.java))
        }

        return view
    }

    /**
     * FIXED: Delete can crash if routine is null OR fragment is not attached OR view is not available.
     * This version safely returns instead of crashing.
     */
    private fun deleteRoutine(routine: Routine?) {
        if (routine == null) return
        if (!isAdded) return

        viewLifecycleOwner.lifecycleScope.launch {
            // Delete from DB
            database.routineDao().delete(routine)

            // Show snackbar safely (requireView() is safe because we checked isAdded)
            Snackbar.make(requireView(), "${routine.name} deleted", Snackbar.LENGTH_LONG)
                .setAction("Undo") {
                    viewLifecycleOwner.lifecycleScope.launch {
                        database.routineDao().insert(routine)
                    }
                }
                .show()
        }
    }

    private fun togglePin(routine: Routine) {
        viewLifecycleOwner.lifecycleScope.launch {
            val updated = routine.copy(isPinned = !routine.isPinned)
            database.routineDao().update(updated)
            if (isAdded) {
                val message = if (updated.isPinned) "Routine Pinned!" else "Routine Unpinned!"
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveRecommendedToPlan(routine: RecommendedRoutine) {
        viewLifecycleOwner.lifecycleScope.launch {
            val newRoutine = Routine(name = routine.title, dayOfWeek = "Monday")
            val routineId = database.routineDao().insert(newRoutine)

            val exercise = Exercise(
                routineId = routineId.toInt(),
                name = "Intro Exercise",
                sets = 3,
                reps = 10,
                equipment = routine.equipment,
                instructions = "Start your ${routine.title} journey."
            )
            database.exerciseDao().insert(exercise)

            if (isAdded) {
                Toast.makeText(requireContext(), "${routine.title} Added to Plan!", Toast.LENGTH_SHORT)
                    .show()
            }
        }
    }

    private fun updateUIState(routines: List<Routine>) {
        if (!::layoutEmptyState.isInitialized) return
        layoutEmptyState.visibility = if (routines.isEmpty()) View.VISIBLE else View.GONE
        recyclerMyRoutines.visibility = if (routines.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun attachItemTouchHelper() {
        val itemTouchHelperCallback = object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN,
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                val fromPosition = viewHolder.bindingAdapterPosition
                val toPosition = target.bindingAdapterPosition

                if (fromPosition == RecyclerView.NO_POSITION || toPosition == RecyclerView.NO_POSITION) return false

                routineAdapter?.let {
                    val updatedList = it.moveItem(fromPosition, toPosition)
                    viewLifecycleOwner.lifecycleScope.launch {
                        updatedList.forEachIndexed { index, routine ->
                            database.routineDao().update(routine.copy(orderIndex = index))
                        }
                    }
                }
                return true
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return

                val routine = routineAdapter?.getRoutineAt(position)

                viewLifecycleOwner.lifecycleScope.launch {
                    when (direction) {
                        ItemTouchHelper.LEFT -> {
                            // safe delete
                            deleteRoutine(routine)
                        }

                        ItemTouchHelper.RIGHT -> {
                            val r = routine ?: return@launch

                            val updatedRoutine = r.copy(isCompleted = true)
                            database.routineDao().update(updatedRoutine)

                            val exercises = database.exerciseDao().getExercisesForRoutine(r.id).first()
                            exercises.forEach { database.exerciseDao().update(it.copy(isCompleted = true)) }

                            if (isAdded) {
                                Toast.makeText(requireContext(), "Routine Completed!", Toast.LENGTH_SHORT)
                                    .show()
                            }
                        }
                    }
                }
            }
        }

        ItemTouchHelper(itemTouchHelperCallback).attachToRecyclerView(recyclerMyRoutines)
    }
}
