package com.example.concertx.ui.auth

import android.os.Bundle
import android.util.Patterns
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.data.db.DatabaseHelper
import com.example.concertx.data.model.User
import com.example.concertx.databinding.ActivityRegisterBinding
import com.example.concertx.utils.toast

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var dbHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = DatabaseHelper(this)

        binding.btnRegister.setOnClickListener { handleRegister() }
        binding.tvLoginLink.setOnClickListener { finish() }
    }

    private fun handleRegister() {
        val username = binding.etUsername.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val password = binding.etPassword.text.toString()

        when {
            username.isEmpty() || email.isEmpty() || phone.isEmpty() || password.isBlank() -> {
                toast("All fields must be filled")
                return
            }
            dbHelper.isUsernameTaken(username) -> {
                toast("Username is already registered")
                return
            }
            password.length < 5 -> {
                toast("Password must be at least 5 characters")
                return
            }
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                toast("Please enter a valid email address")
                return
            }
            !phone.all { it.isDigit() } || phone.length !in 10..13 -> {
                toast("Phone number must be 10-13 digits only")
                return
            }
        }

        val result = dbHelper.registerUser(
            User(email = email, username = username, phoneNumber = phone, password = password)
        )

        if (result != -1L) {
            toast("Registration successful! Please login.")
            finish()
        } else {
            toast("Registration failed. Please try again.")
        }
    }
}