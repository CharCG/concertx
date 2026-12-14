package com.example.concertx.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.concertx.data.db.DatabaseHelper
import com.example.concertx.data.model.Transaction
import com.example.concertx.databinding.FragmentTransactionBinding
import com.example.concertx.ui.adapter.TransactionAdapter
import com.example.concertx.utils.SessionManager
import com.example.concertx.utils.applyTopBarInsets
import com.example.concertx.utils.toast

class TransactionFragment : Fragment() {

    private var _binding: FragmentTransactionBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var adapter: TransactionAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.toolbar.applyTopBarInsets()

        dbHelper = DatabaseHelper(requireContext())
        sessionManager = SessionManager(requireContext())

        adapter = TransactionAdapter(
            transactions = emptyList(),
            onUpdateClick = { transaction, newQty ->
                val error = dbHelper.updateTransactionQuantity(transaction.transactionId, newQty)
                if (error == null) {
                    requireContext().toast("Quantity updated")
                    loadTransactions()
                }
                error
            },
            onDeleteClick = ::confirmDelete
        )

        binding.rvTransactions.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTransactions.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        loadTransactions()
    }

    private fun loadTransactions() {
        val list = dbHelper.getUserTransactions(sessionManager.getLoggedInUserId())
        binding.rvTransactions.isVisible = list.isNotEmpty()
        binding.tvEmptyState.isVisible = list.isEmpty()
        adapter.updateData(list)
    }

    private fun confirmDelete(transaction: Transaction) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Transaction")
            .setMessage("Are you sure you want to delete your booking for ${transaction.concertTitle}?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                if (dbHelper.deleteTransaction(transaction.transactionId)) {
                    requireContext().toast("Transaction deleted")
                    loadTransactions()
                }
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}