package com.example.clockapp.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.clockapp.R
import com.example.clockapp.data.local.ClockItemEntity
import com.example.clockapp.databinding.LayoutClockItemBinding
import com.example.clockapp.util.ClockTimeUtils

class ClockAdapter(
    private val onItemClick: (ClockItemEntity) -> Unit,
    private val onToggleEnabled: (ClockItemEntity, Boolean) -> Unit,
    private val onToggleFavorite: (ClockItemEntity, Boolean) -> Unit,
    private val onDelete: (ClockItemEntity) -> Unit
) : ListAdapter<ClockItemEntity, ClockAdapter.ClockViewHolder>(ClockDiffCallback()) {

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long {
        return getItem(position).id
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ClockViewHolder {
        val binding = LayoutClockItemBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ClockViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ClockViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ClockViewHolder(
        private val binding: LayoutClockItemBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(alarm: ClockItemEntity) {
            val context = itemView.context

            binding.tvAlarmTime.text = ClockTimeUtils.formatTime(alarm.hour, alarm.minute)
            binding.tvAlarmAmPm.text = ClockTimeUtils.getAmPm(alarm.hour)

            binding.tvAlarmLabel.text = if (alarm.title.isNotBlank()) {
                alarm.title
            } else {
                context.getString(R.string.str_clock_app_name)
            }

            binding.tvAlarmDays.text = ClockTimeUtils.formatRepeatDays(
                context,
                alarm.repeatDays,
                alarm.oneTimeYear,
                alarm.oneTimeMonth,
                alarm.oneTimeDay
            )

            if (alarm.isFavorite) {
                binding.btnFavorite.setImageResource(R.drawable.res_ic_star_filled)
            } else {
                binding.btnFavorite.setImageResource(R.drawable.res_ic_star_outline)
            }

            if (alarm.isEnabled) {
                val nextTrigger = ClockTimeUtils.calculateNextTriggerTime(alarm)
                binding.tvAlarmCountdown.text = "Alarm in " + ClockTimeUtils.getTimeRemainingText(nextTrigger)
                binding.tvAlarmCountdown.visibility = View.VISIBLE
                binding.layoutItemContent.alpha = 1.0f
            } else {
                binding.tvAlarmCountdown.visibility = View.GONE
                binding.layoutItemContent.alpha = 0.5f
            }

            binding.switchAlarm.setOnCheckedChangeListener(null)
            binding.switchAlarm.isChecked = alarm.isEnabled
            binding.switchAlarm.setOnCheckedChangeListener { _, isChecked ->
                onToggleEnabled(alarm, isChecked)
            }

            binding.btnFavorite.setOnClickListener {
                onToggleFavorite(alarm, !alarm.isFavorite)
            }

            binding.btnDelete.setOnClickListener {
                onDelete(alarm)
            }

            binding.cardAlarm.setOnClickListener {
                onItemClick(alarm)
            }
        }
    }
}
