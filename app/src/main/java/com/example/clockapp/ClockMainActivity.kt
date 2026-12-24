package com.example.clockapp

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.clockapp.data.local.ClockItemEntity
import com.example.clockapp.databinding.LayoutClockMainBinding
import com.example.clockapp.ui.addedit.ClockAddEditActivity
import com.example.clockapp.ui.home.ClockAdapter
import com.example.clockapp.ui.home.ClockFilter
import com.example.clockapp.ui.home.ClockHomeViewModel
import com.example.clockapp.util.ClockConstants
import com.example.clockapp.util.ClockPermissionUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ClockMainActivity : AppCompatActivity() {

    private lateinit var binding: LayoutClockMainBinding
    private val viewModel: ClockHomeViewModel by viewModels()
    private lateinit var clockAdapter: ClockAdapter

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (!isGranted) {
                Toast.makeText(
                    this,
                    R.string.str_clock_perm_notif_desc,
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = LayoutClockMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.mainCoordinator) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            binding.fabAddAlarm.translationY = -systemBars.bottom.toFloat()
            insets
        }

        setupRecyclerView()
        setupListeners()
        observeAlarms()
        checkAndRequestPermissions()
    }

    private fun setupRecyclerView() {
        clockAdapter = ClockAdapter(
            onItemClick = { alarm ->
                val intent = Intent(this, ClockAddEditActivity::class.java).apply {
                    putExtra(ClockConstants.EXTRA_ALARM_ID, alarm.id)
                }
                startActivity(intent)
            },
            onToggleEnabled = { alarm, isEnabled ->
                viewModel.toggleAlarm(alarm, isEnabled)
            },
            onToggleFavorite = { alarm, isFavorite ->
                viewModel.toggleFavorite(alarm, isFavorite)
            },
            onDelete = { alarm ->
                showDeleteConfirmDialog(alarm)
            }
        )

        binding.rvAlarms.apply {
            layoutManager = LinearLayoutManager(this@ClockMainActivity)
            adapter = clockAdapter
            setHasFixedSize(true)
            itemAnimator = null
        }
    }

    private fun setupListeners() {
        binding.fabAddAlarm.setOnClickListener {
            val intent = Intent(this, ClockAddEditActivity::class.java)
            startActivity(intent)
        }

        binding.chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            when (checkedIds.first()) {
                R.id.chipFilterAll -> viewModel.setFilter(ClockFilter.ALL)
                R.id.chipFilterFavorites -> viewModel.setFilter(ClockFilter.FAVORITES)
            }
        }
    }

    private fun observeAlarms() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.alarms.collect { alarms ->
                    clockAdapter.submitList(alarms) {
                        if (alarms.isEmpty()) {
                            binding.layoutEmptyState.visibility = View.VISIBLE
                            binding.rvAlarms.visibility = View.GONE
                        } else {
                            binding.layoutEmptyState.visibility = View.GONE
                            binding.rvAlarms.visibility = View.VISIBLE
                        }
                    }
                }
            }
        }
    }

    private fun showDeleteConfirmDialog(alarm: ClockItemEntity) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.str_clock_delete_title)
            .setMessage(R.string.str_clock_delete_confirm)
            .setPositiveButton(R.string.str_clock_delete) { _, _ ->
                viewModel.deleteAlarm(alarm)
                Toast.makeText(this, R.string.str_clock_deleted_toast, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.str_clock_cancel, null)
            .show()
    }

    private fun checkAndRequestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!ClockPermissionUtils.hasNotificationPermission(this)) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (!ClockPermissionUtils.canScheduleExactAlarms(this)) {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.str_clock_perm_exact_title)
                .setMessage(R.string.str_clock_perm_exact_desc)
                .setPositiveButton(R.string.str_clock_open_settings) { _, _ ->
                    ClockPermissionUtils.openExactAlarmSettings(this)
                }
                .setNegativeButton(R.string.str_clock_cancel, null)
                .show()
        }
    }
}
