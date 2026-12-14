package com.example.concertx.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.data.model.Concert
import com.example.concertx.databinding.ItemConcertBinding
import com.example.concertx.utils.loadPoster

class ConcertAdapter(
    private var concerts: List<Concert>,
    private val onItemClick: (Concert) -> Unit
) : RecyclerView.Adapter<ConcertAdapter.ConcertViewHolder>() {

    class ConcertViewHolder(val binding: ItemConcertBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ConcertViewHolder {
        val binding = ItemConcertBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ConcertViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ConcertViewHolder, position: Int) {
        val concert = concerts[position]
        with(holder.binding) {
            tvTitle.text = concert.title
            tvVenueCity.text = "${concert.venue}, ${concert.city}"
            tvDate.text = concert.date
            ivPoster.loadPoster(concert.image)
        }
        holder.itemView.setOnClickListener { onItemClick(concert) }
    }

    override fun getItemCount(): Int = concerts.size

    fun updateData(newList: List<Concert>) {
        concerts = newList
        notifyDataSetChanged()
    }
}