package com.example.concertx.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.data.model.Transaction
import com.example.concertx.databinding.ItemTransactionBinding
import com.example.concertx.utils.loadPoster

class TransactionAdapter(
    private var transactions: List<Transaction>,
    private val onUpdateClick: (Transaction, Int) -> String?,
    private val onDeleteClick: (Transaction) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder>() {

    class TransactionViewHolder(val binding: ItemTransactionBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val binding = ItemTransactionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return TransactionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        val transaction = transactions[position]
        with(holder.binding) {
            tvTitle.text = transaction.concertTitle
            tvVenue.text = transaction.venue
            tvDate.text = transaction.date
            tvQuantity.text = "Tickets: ${transaction.quantity}"

            etQuantity.error = null
            etQuantity.setText(transaction.quantity.toString())
            ivPoster.loadPoster(transaction.image)

            btnUpdate.setOnClickListener {
                val input = etQuantity.text?.toString()?.trim().orEmpty()
                if (input.isEmpty()) {
                    etQuantity.error = "Quantity must be filled"
                    return@setOnClickListener
                }
                
                val newQty = input.toIntOrNull()
                if (newQty == null) {
                    etQuantity.error = "Quantity must be a valid number"
                    return@setOnClickListener
                }
                if (newQty <= 0) {
                    etQuantity.error = "Quantity must be greater than 0"
                    return@setOnClickListener
                }

                val error = onUpdateClick(transaction, newQty)
                etQuantity.error = error
            }

            btnDelete.setOnClickListener { onDeleteClick(transaction) }
        }
    }

    override fun getItemCount(): Int = transactions.size

    fun updateData(newList: List<Transaction>) {
        transactions = newList
        notifyDataSetChanged()
    }
}