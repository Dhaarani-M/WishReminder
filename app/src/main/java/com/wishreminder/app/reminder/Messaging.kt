package com.wishreminder.app.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.wishreminder.app.data.AppSettings

object Messaging {
    private val whatsAppPackages = listOf("com.whatsapp", "com.whatsapp.w4b")

    /** Converts a phone number to the international digits-only format WhatsApp expects. */
    fun normalizePhone(raw: String, countryCode: String): String {
        val trimmed = raw.trim()
        val digits = trimmed.filter { it.isDigit() }
        return when {
            trimmed.startsWith("+") -> digits
            digits.startsWith("00") -> digits.drop(2)
            digits.startsWith("0") -> countryCode + digits.trimStart('0')
            digits.length <= 10 -> countryCode + digits
            else -> digits
        }
    }

    fun whatsAppIntent(context: Context, phone: String, message: String): Intent {
        val number = normalizePhone(phone, AppSettings(context).countryCode)
        val uri = Uri.parse("https://wa.me/$number?text=" + Uri.encode(message))
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        whatsAppPackages.firstOrNull { isInstalled(context, it) }?.let { intent.setPackage(it) }
        return intent
    }

    fun smsIntent(phone: String, message: String): Intent =
        Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(phone)))
            .putExtra("sms_body", message)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun openWhatsApp(context: Context, phone: String, message: String) {
        val intent = whatsAppIntent(context, phone, message)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            try {
                context.startActivity(intent.setPackage(null))
            } catch (e2: ActivityNotFoundException) {
                Toast.makeText(context, "WhatsApp is not installed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun openSms(context: Context, phone: String, message: String) {
        try {
            context.startActivity(smsIntent(phone, message))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No SMS app found", Toast.LENGTH_SHORT).show()
        }
    }

    fun canSendSms(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) ==
            PackageManager.PERMISSION_GRANTED

    /** Sends an SMS in the background without user interaction. Returns true on success. */
    @SuppressLint("MissingPermission")
    fun sendSmsDirect(context: Context, phone: String, message: String): Boolean {
        if (!canSendSms(context) || phone.isBlank()) return false
        return try {
            val sms: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            val parts = sms.divideMessage(message)
            sms.sendMultipartTextMessage(phone, null, parts, null, null)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun isInstalled(context: Context, pkg: String): Boolean = try {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }
}
