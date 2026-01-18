package com.ayush.fitlife

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.*

class AddEditRoutineActivity : AppCompatActivity() {

    private lateinit var edtRoutineName: EditText
    private lateinit var edtDayOfWeek: EditText
    private lateinit var layoutExercises: LinearLayout
    private lateinit var database: AppDatabase
    private var routineId: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit_routine)

        database = AppDatabase.getDatabase(this)
        routineId = intent.getIntExtra("ROUTINE_ID", 0)

        edtRoutineName = findViewById(R.id.edtRoutineName)
        edtDayOfWeek = findViewById(R.id.edtDayOfWeek)
        layoutExercises = findViewById(R.id.layoutExercises)

        // Prevent keyboard from opening for Day field and show Picker instead
        edtDayOfWeek.isFocusable = false
        edtDayOfWeek.setOnClickListener { showDayPickerDialog() }

        val btnAddExercise = findViewById<MaterialButton>(R.id.btnAddExercise)
        val btnSaveRoutine = findViewById<MaterialButton>(R.id.btnSaveRoutine)

        btnAddExercise.setOnClickListener { addExerciseView() }
        btnSaveRoutine.setOnClickListener { saveRoutine() }

        if (routineId != 0) {
            loadRoutineData()
        } else {
            addExerciseView()
        }
    }

    private fun showDayPickerDialog() {
        val days = arrayOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
        AlertDialog.Builder(this)
            .setTitle("Select Day")
            .setItems(days) { _, which ->
                edtDayOfWeek.setText(days[which])
            }
            .show()
    }

    private fun loadRoutineData() {
        lifecycleScope.launch {
            val routine = database.routineDao().getRoutineById(routineId)
            routine?.let {
                edtRoutineName.setText(it.name)
                edtDayOfWeek.setText(it.dayOfWeek)

                val exercises = database.exerciseDao().getExercisesForRoutine(it.id).first()
                if (exercises.isNotEmpty()) {
                    layoutExercises.removeAllViews()
                    exercises.forEach { exercise -> addExerciseView(exercise) }
                }
            }
        }
    }

    private fun addExerciseView(exercise: Exercise? = null) {
        val exerciseView = LayoutInflater.from(this).inflate(R.layout.item_exercise_edit, layoutExercises, false)

        val btnDeleteExercise = exerciseView.findViewById<View>(R.id.btnDeleteExercise)
        btnDeleteExercise.setOnClickListener { layoutExercises.removeView(exerciseView) }

        exercise?.let {
            exerciseView.findViewById<EditText>(R.id.edtExerciseName).setText(it.name)
            exerciseView.findViewById<EditText>(R.id.edtSets).setText(it.sets.toString())
            exerciseView.findViewById<EditText>(R.id.edtReps).setText(it.reps.toString())
        }

        layoutExercises.addView(exerciseView)
    }

    private fun saveRoutine() {
        val routineName = edtRoutineName.text.toString().trim()
        val dayOfWeek = edtDayOfWeek.text.toString().trim()

        if (routineName.isEmpty() || dayOfWeek.isEmpty()) {
            Toast.makeText(this, "Fill Routine Name and select a Day", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            val routine = Routine(
                id = routineId,
                name = routineName,
                dayOfWeek = dayOfWeek, // This will now match "Monday", "Tuesday", etc.
                isCompleted = false,
                orderIndex = 0,
                isPinned = false
            )

            val currentRoutineId = if (routineId == 0) {
                database.routineDao().insert(routine).toInt()
            } else {
                database.routineDao().update(routine)
                // Refresh exercises for edit mode
                val oldExercises = database.exerciseDao().getExercisesForRoutine(routineId).first()
                oldExercises.forEach { database.exerciseDao().delete(it) }
                routineId
            }

            for (i in 0 until layoutExercises.childCount) {
                val exerciseView = layoutExercises.getChildAt(i)
                val name = exerciseView.findViewById<EditText>(R.id.edtExerciseName).text.toString().trim()

                if (name.isNotEmpty()) {
                    val sets = exerciseView.findViewById<EditText>(R.id.edtSets).text.toString().toIntOrNull() ?: 0
                    val reps = exerciseView.findViewById<EditText>(R.id.edtReps).text.toString().toIntOrNull() ?: 0

                    database.exerciseDao().insert(Exercise(
                        routineId = currentRoutineId,
                        name = name,
                        sets = sets,
                        reps = reps,
                        isCompleted = false
                    ))
                }
            }
            Toast.makeText(this@AddEditRoutineActivity, "Routine Saved", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}