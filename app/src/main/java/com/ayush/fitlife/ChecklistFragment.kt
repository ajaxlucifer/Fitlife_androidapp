package com.ayush.fitlife

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.switchMap
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.launch
import java.util.*

class ChecklistFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: RoutineAdapter
    private lateinit var database: AppDatabase
    private lateinit var dayTabLayout: TabLayout
    private lateinit var txtTodayHeader: TextView
    private lateinit var txtEmptyMessage: TextView
    private lateinit var btnDelegateSMS: MaterialButton

    private val selectedDayTrigger = MutableLiveData<String>()
    private val daysOfWeek = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_checklist, container, false)

        database = AppDatabase.getDatabase(requireContext())

        // Initialize UI Elements
        dayTabLayout = view.findViewById(R.id.dayTabLayout)
        recyclerView = view.findViewById(R.id.rvChecklist)
        txtTodayHeader = view.findViewById(R.id.txtTodayHeader)
        txtEmptyMessage = view.findViewById(R.id.txtEmptyMessage)
        btnDelegateSMS = view.findViewById(R.id.btnDelegateSMS)

        setupTabLayout()
        setupRecyclerView()
        setupObservers()

        // SET UP THE SMS BUTTON
        btnDelegateSMS.setOnClickListener {
            delegateWorkoutViaSMS()
        }

        return view
    }

    private fun delegateWorkoutViaSMS() {
        val currentDay = selectedDayTrigger.value ?: "Today"
        val routines = adapter.getCurrentRoutines()

        if (routines.isEmpty()) {
            Toast.makeText(requireContext(), "No routines to share for $currentDay", Toast.LENGTH_SHORT).show()
            return
        }

        // 1. Format the Workout List into a String
        val messageBuilder = StringBuilder()
        messageBuilder.append("🏋️ My FitLife Routine for $currentDay:\n\n")

        routines.forEachIndexed { index, routine ->
            val status = if (routine.isCompleted) "✅" else "⬜"
            messageBuilder.append("${index + 1}. $status ${routine.name}\n")
        }

        messageBuilder.append("\nCan you help me stay on track?")

        // 2. Open SMS Intent
        val smsIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:") // Only SMS apps will handle this
            putExtra("sms_body", messageBuilder.toString())
        }

        try {
            startActivity(smsIntent)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "SMS app not found", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupTabLayout() {
        for (day in daysOfWeek) {
            val tab = dayTabLayout.newTab()
            tab.text = day.substring(0, 3).uppercase()
            dayTabLayout.addTab(tab)
        }

        dayTabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                val dayName = daysOfWeek[tab?.position ?: 0]
                txtTodayHeader.text = "Routines for $dayName"
                selectedDayTrigger.value = dayName
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        val calendar = Calendar.getInstance()
        val currentDayIndex = calendar.get(Calendar.DAY_OF_WEEK) - 1
        dayTabLayout.getTabAt(currentDayIndex)?.select()
        selectedDayTrigger.value = daysOfWeek[currentDayIndex]
    }

    private fun setupRecyclerView() {
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.isNestedScrollingEnabled = false

        adapter = RoutineAdapter(emptyList(),
            onItemClick = { routine ->
                val intent = Intent(requireContext(), AddEditRoutineActivity::class.java)
                intent.putExtra("ROUTINE_ID", routine.id)
                startActivity(intent)
            },
            onDoubleTap = { routine ->
                lifecycleScope.launch {
                    database.routineDao().update(routine.copy(isCompleted = !routine.isCompleted))
                }
            },
            onDeleteClick = { routine ->
                lifecycleScope.launch {
                    database.routineDao().delete(routine)
                }
            }
        )
        recyclerView.adapter = adapter
    }

    private fun setupObservers() {
        selectedDayTrigger.switchMap { dayName ->
            database.routineDao().getRoutinesByDay(dayName)
        }.observe(viewLifecycleOwner) { routines ->
            if (routines.isNullOrEmpty()) {
                recyclerView.visibility = View.GONE
                txtEmptyMessage.visibility = View.VISIBLE
                txtEmptyMessage.text = "No routines for ${selectedDayTrigger.value}"
            } else {
                recyclerView.visibility = View.VISIBLE
                txtEmptyMessage.visibility = View.GONE
                adapter.updateRoutines(routines)
            }
        }
    }
}