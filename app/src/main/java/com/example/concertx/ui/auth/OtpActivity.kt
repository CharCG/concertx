package com.example.concertx.ui.auth

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.databinding.ActivityOtpBinding
import com.example.concertx.ui.main.MainActivity
import com.example.concertx.utils.OtpManager
import com.example.concertx.utils.SessionManager
import com.example.concertx.utils.toast

class OtpActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_USER_ID = "extra_user_id"
        const val EXTRA_PHONE = "extra_phone"
        const val EXTRA_OTP_CODE = "extra_otp_code"
        const val EXTRA_OTP_TIMESTAMP = "extra_otp_timestamp"

        private const val STATE_OTP_CODE = "state_otp_code"
        private const val STATE_OTP_TIMESTAMP = "state_otp_timestamp"
        private const val STATE_RESEND_ATTEMPTS = "state_resend_attempts"
        private const val STATE_COOLDOWN_END = "state_cooldown_end"
    }

    private lateinit var binding: ActivityOtpBinding
    private lateinit var sessionManager: SessionManager

    private var userId: Int = -1
    private var phoneNumber: String = ""
    private var currentOtp: String = ""
    private var otpSentTimestamp: Long = 0L
    private var resendAttempts: Int = 0
    private var cooldownEndTimestamp: Long = 0L
    private var cooldownTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOtpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)

        userId = intent.getIntExtra(EXTRA_USER_ID, -1)
        if (userId == -1) {
            finish()
            return
        }
        
        phoneNumber = intent.getStringExtra(EXTRA_PHONE).orEmpty()
        if (savedInstanceState != null) {
            currentOtp = savedInstanceState.getString(STATE_OTP_CODE).orEmpty()
            otpSentTimestamp = savedInstanceState.getLong(STATE_OTP_TIMESTAMP, 0L)
            resendAttempts = savedInstanceState.getInt(STATE_RESEND_ATTEMPTS, 0)
            cooldownEndTimestamp = savedInstanceState.getLong(STATE_COOLDOWN_END, 0L)
        } else {
            currentOtp = intent.getStringExtra(EXTRA_OTP_CODE).orEmpty()
            otpSentTimestamp = intent.getLongExtra(EXTRA_OTP_TIMESTAMP, 0L)
        }

        binding.tvOtpSubtitle.text = "Enter the 6-digit code sent to $phoneNumber"

        val remainingCooldown = cooldownEndTimestamp - System.currentTimeMillis()
        if (remainingCooldown > 0L) {
            startResendCooldown(remainingCooldown)
        } else if (resendAttempts >= OtpManager.MAX_RESEND_ATTEMPTS) {
            binding.tvResendCode.text = "No resend attempts left"
            binding.tvResendCode.isEnabled = false
        }

        binding.btnVerify.setOnClickListener { handleVerify() }
        binding.tvResendCode.setOnClickListener { handleResend() }
    }

    private fun handleVerify() {
        val enteredOtp = binding.etOtp.text.toString().trim()

        if (enteredOtp.isEmpty()) {
            toast("OTP code must be filled")
            return
        }

        val elapsed = System.currentTimeMillis() - otpSentTimestamp
        if (elapsed > OtpManager.OTP_EXPIRY_MS) {
            toast("OTP code has expired. Please resend a new code.")
            return
        }

        if (enteredOtp != currentOtp) {
            toast("Invalid OTP code")
            return
        }

        sessionManager.saveUserSession(userId)
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    private fun handleResend() {
        if (resendAttempts >= OtpManager.MAX_RESEND_ATTEMPTS) {
            toast("Maximum resend attempts reached")
            return
        }

        val newOtp = OtpManager.generateOtp()
        val sent = OtpManager.sendOtpSms(this, phoneNumber, newOtp)
        if (!sent) {
            toast("Failed to resend OTP SMS")
            return
        }

        currentOtp = newOtp
        otpSentTimestamp = System.currentTimeMillis()
        resendAttempts++
        toast("New OTP sent")
        startResendCooldown()
    }

    private fun startResendCooldown(durationMs: Long = OtpManager.RESEND_COOLDOWN_MS) {
        cooldownEndTimestamp = System.currentTimeMillis() + durationMs
        binding.tvResendCode.isEnabled = false
        cooldownTimer?.cancel()
        cooldownTimer = object : CountDownTimer(durationMs, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = (millisUntilFinished / 1000L) + 1
                binding.tvResendCode.text = "Resend Code (${seconds}s)"
            }

            override fun onFinish() {
                cooldownEndTimestamp = 0L
                if (resendAttempts >= OtpManager.MAX_RESEND_ATTEMPTS) {
                    binding.tvResendCode.text = "No resend attempts left"
                    binding.tvResendCode.isEnabled = false
                } else {
                    binding.tvResendCode.text = "Resend Code"
                    binding.tvResendCode.isEnabled = true
                }
            }
        }.start()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_OTP_CODE, currentOtp)
        outState.putLong(STATE_OTP_TIMESTAMP, otpSentTimestamp)
        outState.putInt(STATE_RESEND_ATTEMPTS, resendAttempts)
        outState.putLong(STATE_COOLDOWN_END, cooldownEndTimestamp)
    }

    override fun onDestroy() {
        cooldownTimer?.cancel()
        super.onDestroy()
    }
}