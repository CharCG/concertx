package com.example.concertx.ui.auth

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.concertx.data.db.DatabaseHelper
import com.example.concertx.data.model.User
import com.example.concertx.databinding.ActivityLoginBinding
import com.example.concertx.ui.main.MainActivity
import com.example.concertx.utils.OtpManager
import com.example.concertx.utils.SessionManager
import com.example.concertx.utils.toast

class LoginActivity : AppCompatActivity() {

    companion object {
        private const val STATE_PENDING_USER_ID = "state_pending_user_id"
    }

    private lateinit var binding: ActivityLoginBinding
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private var pendingUserId: Int = -1

    private val smsPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        val user = dbHelper.getUserById(pendingUserId) ?: return@registerForActivityResult
        if (isGranted) {
            sendOtpAndNavigate(user)
        } else if (!shouldShowRequestPermissionRationale(Manifest.permission.SEND_SMS)) {
            toast("Enable SMS permission in Settings to receive OTP")
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            )
        } else {
            toast("SMS permission is required to receive OTP")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        dbHelper = DatabaseHelper(this)
        sessionManager = SessionManager(this)
        if (sessionManager.isLoggedIn()) {
            if (dbHelper.getUserById(sessionManager.getLoggedInUserId()) != null) {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
                return
            }
            sessionManager.clearSession()
        }

        pendingUserId = savedInstanceState?.getInt(STATE_PENDING_USER_ID, -1) ?: -1

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogin.setOnClickListener { handleLogin() }
        binding.tvRegisterLink.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun handleLogin() {
        val username = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString()

        if (username.isEmpty()) {
            toast("Username must be filled")
            return
        }
        if (password.isEmpty()) {
            toast("Password must be filled")
            return
        }

        val user = dbHelper.authenticateUser(username, password)
        if (user == null) {
            toast("Invalid username or password")
            return
        }

        pendingUserId = user.userId
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED) {
            sendOtpAndNavigate(user)
        } else {
            smsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
        }
    }

    private fun sendOtpAndNavigate(user: User) {
        val otpCode = OtpManager.generateOtp()
        val sent = OtpManager.sendOtpSms(this, user.phoneNumber, otpCode)
        if (!sent) {
            toast("Failed to send OTP SMS")
            return
        }

        val intent = Intent(this, OtpActivity::class.java).apply {
            putExtra(OtpActivity.EXTRA_USER_ID, user.userId)
            putExtra(OtpActivity.EXTRA_PHONE, user.phoneNumber)
            putExtra(OtpActivity.EXTRA_OTP_CODE, otpCode)
            putExtra(OtpActivity.EXTRA_OTP_TIMESTAMP, System.currentTimeMillis())
        }
        startActivity(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_PENDING_USER_ID, pendingUserId)
    }
}