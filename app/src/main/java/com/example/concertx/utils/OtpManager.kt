package com.example.concertx.utils

import android.content.Context
import android.telephony.SmsManager
import android.util.Log
import kotlin.random.Random

object OtpManager {
    const val OTP_EXPIRY_MS = 3 * 60 * 1000L   // 3 minutes
    const val RESEND_COOLDOWN_MS = 30 * 1000L  // 30 seconds
    const val MAX_RESEND_ATTEMPTS = 3

    fun generateOtp(): String {
        return Random.nextInt(100000, 1000000).toString()
    }

    fun sendOtpSms(context: Context, phoneNumber: String, otpCode: String): Boolean {
        Log.d("DEBUG_OTP", "Sending OTP [$otpCode] to $phoneNumber")
        return try {
            val smsManager = context.getSystemService(SmsManager::class.java)
            val message = "Your ConcertX verification code is: $otpCode. Valid for 3 minutes."
            smsManager.sendTextMessage(phoneNumber, null, message, null, null)
            Log.d("DEBUG_OTP", "sendTextMessage() succeeded")
            true
        } catch (e: Exception) {
            Log.e("DEBUG_OTP", "sendTextMessage() failed: ${e.message}", e)
            false
        }
    }
}