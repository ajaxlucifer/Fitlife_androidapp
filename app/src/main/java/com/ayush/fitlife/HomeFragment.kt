package com.ayush.fitlife

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.sqrt

class HomeFragment : Fragment(), SensorEventListener {

    private lateinit var txtWelcome: TextView
    private lateinit var btnAddRoutine: MaterialButton
    private lateinit var recyclerMyRoutines: RecyclerView
    private lateinit var recyclerRecommended: RecyclerView
    private var routineAdapter: RoutineAdapter? = null
    private lateinit var recommendedAdapter: RecommendedRoutineAdapter
    private lateinit var database: AppDatabase
    private lateinit var layoutEmptyState: View
    
    private lateinit var txtProgressSubtitle: TextView
    private lateinit var progressCircle: ProgressBar
    
    private lateinit var sensorManager: SensorManager
    private var acceleration = 0f
    private var currentAcceleration = 0f
    private var lastAcceleration = 0f

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_home, container, false)

        database = AppDatabase.getDatabase(requireContext())
        
        txtWelcome = view.findViewById(R.id.txtWelcome)
        btnAddRoutine = view.findViewById(R.id.btnAddRoutine)
        layoutEmptyState = view.findViewById(R.id.layoutEmptyState)
        txtProgressSubtitle = view.findViewById(R.id.txtProgressSubtitle)
        progressCircle = view.findViewById(R.id.progressCircle)

        sensorManager = requireContext().getSystemService(Context.SENSOR_SERVICE) as SensorManager
        acceleration = 10f
        currentAcceleration = SensorManager.GRAVITY_EARTH
        lastAcceleration = SensorManager.GRAVITY_EARTH

        val sharedPreferences = requireActivity().getSharedPreferences("FitLifePrefs", Context.MODE_PRIVATE)
        val userName = sharedPreferences.getString("fullName", "John")
        txtWelcome.text = "Hi, $userName"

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
                            deleteRoutine(routine)
                        }
                    )
                    recyclerMyRoutines.adapter = routineAdapter
                    attachItemTouchHelper()
                }
                updateUIState(routines)
                updateProgressDashboard(routines)
            }
        }

        recyclerRecommended = view.findViewById(R.id.recyclerRecommended)
        recyclerRecommended.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        
        val recommendedRoutines = listOf(
            RecommendedRoutine("Full-Body Strength", R.drawable.ic_dumbbell, "Dumbbells, Bench"),
            RecommendedRoutine("HIIT Cardio", R.drawable.ic_fire, "No equipment"),
            RecommendedRoutine("Morning Yoga Flow", R.drawable.ic_yoga_lotus, "Yoga Mat")
        )
        
        recommendedAdapter = RecommendedRoutineAdapter(recommendedRoutines) { routine ->
            saveRecommendedToDatabase(routine)
        }
        recyclerRecommended.adapter = recommendedAdapter

        btnAddRoutine.setOnClickListener {
            startActivity(Intent(requireContext(), AddEditRoutineActivity::class.java))
        }

        return view
    }

    private fun saveRecommendedToDatabase(routine: RecommendedRoutine) {
        viewLifecycleOwner.lifecycleScope.launch {
            val newRoutine = Routine(name = routine.title, dayOfWeek = "Monday")
            val routineId = database.routineDao().insert(newRoutine)
            
            val exercise = Exercise(
                routineId = routineId.toInt(),
                name = "Main Set",
                sets = 3,
                reps = 12,
                equipment = routine.equipment,
                instructions = "Follow the ${routine.title} program."
            )
            database.exerciseDao().insert(exercise)
            
            if (isAdded) {
                Toast.makeText(requireContext(), "${routine.title} added!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun deleteRoutine(routine: Routine) {
        viewLifecycleOwner.lifecycleScope.launch {
            database.routineDao().delete(routine)
            if (isAdded) {
                Snackbar.make(recyclerMyRoutines, "Routine deleted", Snackbar.LENGTH_LONG)
                    .setAction("Undo") { 
                        viewLifecycleOwner.lifecycleScope.launch { database.routineDao().insert(routine) } 
                    }
                    .show()
            }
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

    private fun updateUIState(routines: List<Routine>) {
        layoutEmptyState.visibility = if (routines.isEmpty()) View.VISIBLE else View.GONE
        recyclerMyRoutines.visibility = if (routines.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun updateProgressDashboard(routines: List<Routine>) {
        viewLifecycleOwner.lifecycleScope.launch {
            var totalExercises = 0
            var completedExercises = 0
            routines.forEach { routine ->
                val exercises = database.exerciseDao().getExercisesForRoutine(routine.id).first()
                totalExercises += exercises.size
                completedExercises += exercises.count { it.isCompleted }
            }

            if (isAdded) {
                if (totalExercises > 0) {
                    val percent = (completedExercises.toFloat() / totalExercises.toFloat() * 100).toInt()
                    progressCircle.progress = percent
                    txtProgressSubtitle.text = "$completedExercises of $totalExercises completed"
                } else {
                    progressCircle.progress = 0
                    txtProgressSubtitle.text = "No exercises added yet"
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        sensorManager.registerListener(this, sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_NORMAL)
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        lastAcceleration = currentAcceleration
        currentAcceleration = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
        val delta = currentAcceleration - lastAcceleration
        acceleration = acceleration * 0.9f + delta
        if (acceleration > 12) {
            resetWorkoutProgress()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun resetWorkoutProgress() {
        viewLifecycleOwner.lifecycleScope.launch {
            val routines = database.routineDao().getAllRoutines().first()
            routines.forEach { routine ->
                val exercises = database.exerciseDao().getExercisesForRoutine(routine.id).first()
                exercises.forEach { database.exerciseDao().update(it.copy(isCompleted = false)) }
                database.routineDao().update(routine.copy(isCompleted = false))
            }
            if (isAdded) Toast.makeText(requireContext(), "Workout reset!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showCompletionPopup() {
        if (!isAdded) return
        val context = context ?: return
        
        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle("Workout Completed!")
            .setMessage("Great job, stay consistent!")
            .setPositiveButton("Awesome", null)
            .create()
        
        dialog.show()
        
        Handler(Looper.getMainLooper()).postDelayed({ 
            if (isAdded && dialog.isShowing) {
                dialog.dismiss()
            }
        }, 1500)
    }

    private fun attachItemTouchHelper() {
        val itemTouchHelperCallback = object : ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP or ItemTouchHelper.DOWN, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder): Boolean {
                val fromPosition = viewHolder.bindingAdapterPosition
                val toPosition = target.bindingAdapterPosition
                if (fromPosition == RecyclerView.NO_POSITION || toPosition == RecyclerView.NO_POSITION) return false
                routineAdapter?.let {
                    val updatedList = it.moveItem(fromPosition, toPosition)
                    viewLifecycleOwner.lifecycleScope.launch {
                        updatedList.forEachIndexed { index, routine -> database.routineDao().update(routine.copy(orderIndex = index)) }
                    }
                }
                return true
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return
                val routine = routineAdapter?.getRoutineAt(position) ?: return
                viewLifecycleOwner.lifecycleScope.launch {
                    when (direction) {
                        ItemTouchHelper.LEFT -> deleteRoutine(routine)
                        ItemTouchHelper.RIGHT -> {
                            database.routineDao().update(routine.copy(isCompleted = true))
                            val exercises = database.exerciseDao().getExercisesForRoutine(routine.id).first()
                            exercises.forEach { database.exerciseDao().update(it.copy(isCompleted = true)) }
                            if (isAdded) showCompletionPopup()
                        }
                    }
                }
            }
        }
        ItemTouchHelper(itemTouchHelperCallback).attachToRecyclerView(recyclerMyRoutines)
    }
}
