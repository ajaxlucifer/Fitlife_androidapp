package com.ayush.fitlife

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CalendarView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.switchMap
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// CHANGE 1: Rename the class to match the filename
class CalendarFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: RoutineAdapter
    private lateinit var database: AppDatabase
    private lateinit var calendarView: CalendarView
    private lateinit var txtTodayHeader: TextView
    private lateinit var txtEmptyMessage: TextView

    private val selectedDayTrigger = MutableLiveData<String>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_checklist, container, false)

        database = AppDatabase.getDatabase(requireContext())

        calendarView = view.findViewById(R.id.checklistCalendar)
        recyclerView = view.findViewById(R.id.rvChecklist)
        txtTodayHeader = view.findViewById(R.id.txtTodayHeader)
        txtEmptyMessage = view.findViewById(R.id.txtEmptyMessage)

        recyclerView.layoutManager = LinearLayoutManager(context)

        // Assuming your RoutineAdapter is already set up correctly elsewhere
        adapter = RoutineAdapter(emptyList(), { /* click */ }, { /* double tap */ }, { /* delete */ })
        recyclerView.adapter = adapter

        selectedDayTrigger.switchMap { dayName ->
            database.routineDao().getRoutinesByDay(dayName)
        }.observe(viewLifecycleOwner) { routines ->
            if (routines.isNullOrEmpty()) {
                recyclerView.visibility = View.GONE
                txtEmptyMessage.visibility = View.VISIBLE
                // CHANGE 2: Fix unresolved dayName by using the LiveData value
                txtEmptyMessage.text = "No routines for ${selectedDayTrigger.value}"
            } else {
                recyclerView.visibility = View.VISIBLE
                txtEmptyMessage.visibility = View.GONE
                adapter.updateRoutines(routines)
            }
        }

        calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance()
            cal.set(year, month, dayOfMonth)
            val dayName = SimpleDateFormat("EEEE", Locale.getDefault()).format(cal.time)
            txtTodayHeader.text = "Routines for $dayName"
            selectedDayTrigger.value = dayName
        }

        selectedDayTrigger.value = SimpleDateFormat("EEEE", Locale.getDefault()).format(Date())

        return view
    }
}