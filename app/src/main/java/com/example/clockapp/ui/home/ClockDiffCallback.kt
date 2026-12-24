package com.example.clockapp.ui.home

import androidx.recyclerview.widget.DiffUtil
import com.example.clockapp.data.local.ClockItemEntity

class ClockDiffCallback : DiffUtil.ItemCallback<ClockItemEntity>() {
    override fun areItemsTheSame(oldItem: ClockItemEntity, newItem: ClockItemEntity): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: ClockItemEntity, newItem: ClockItemEntity): Boolean {
        return oldItem == newItem
    }
}
