package com.example.concertx.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.concertx.data.db.DatabaseHelper
import com.example.concertx.databinding.FragmentProfileBinding
import com.example.concertx.ui.auth.LoginActivity
import com.example.concertx.utils.SessionManager
import com.example.concertx.utils.applyTopBarInsets

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.toolbar.applyTopBarInsets()

        dbHelper = DatabaseHelper(requireContext())
        sessionManager = SessionManager(requireContext())

        val user = dbHelper.getUserById(sessionManager.getLoggedInUserId())
        if (user == null) {
            logoutAndRedirect()
            return
        }
        binding.tvUsername.text = user.username
        binding.tvEmail.text = user.email
        binding.tvPhone.text = user.phoneNumber

        binding.btnLogout.setOnClickListener { showLogoutConfirmation() }
    }

    private fun showLogoutConfirmation() {
        AlertDialog.Builder(requireContext())
            .setTitle("Logout")
            .setMessage("Are you sure you want to log out of your account?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Logout") { _, _ -> logoutAndRedirect() }
            .show()
    }

    private fun logoutAndRedirect() {
        sessionManager.clearSession()
        val intent = Intent(requireContext(), LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        requireActivity().finish()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}