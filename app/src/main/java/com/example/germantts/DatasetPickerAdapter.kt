package com.example.germantts

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.io.File

class DatasetPickerAdapter(
    private var datasets: List<File>,
    private val onDatasetSelected: (File) -> Unit,
    private val onDatasetDeleted: (File) -> Unit,
    private val onDatasetLongClick: (File) -> Unit
) : RecyclerView.Adapter<DatasetPickerAdapter.DatasetViewHolder>() {

    class DatasetViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivIcon: android.widget.ImageView = view.findViewById(R.id.ivIcon)
        val tvName: TextView = view.findViewById(R.id.tvDatasetName)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DatasetViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.list_item_dataset, parent, false)
        return DatasetViewHolder(view)
    }

    override fun onBindViewHolder(holder: DatasetViewHolder, position: Int) {
        val item = datasets[position]
        holder.tvName.text = item.name
        
        if (item.isDirectory) {
            holder.ivIcon.setImageResource(android.R.drawable.ic_menu_agenda)
            holder.btnDelete.visibility = View.GONE
        } else {
            holder.ivIcon.setImageResource(android.R.drawable.ic_menu_sort_by_size)
            holder.btnDelete.visibility = View.VISIBLE
        }

        holder.itemView.setOnClickListener {
            onDatasetSelected(item)
        }

        holder.itemView.setOnLongClickListener {
            onDatasetLongClick(item)
            true
        }

        holder.btnDelete.setOnClickListener {
            onDatasetDeleted(item)
        }
    }

    override fun getItemCount() = datasets.size

    fun updateData(newDatasets: List<File>) {
        datasets = newDatasets
        notifyDataSetChanged()
    }
}
