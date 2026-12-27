package com.example.ui.components

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ComplaintTicket

/**
 * Normalizes Bangladesh mobile/WhatsApp numbers to wa.me international format (e.g. 88017XXXXXXXX).
 */
fun normalizeWhatsAppDigits(rawNumber: String): String {
    val digits = rawNumber.filter { it.isDigit() }
    return when {
        digits.isEmpty() -> ""
        digits.startsWith("880") && digits.length >= 13 -> digits
        digits.startsWith("01") && digits.length == 11 -> "88$digits"
        digits.startsWith("1") && digits.length == 10 -> "880$digits"
        else -> digits
    }
}

fun openWhatsApp(context: Context, rawNumber: String, message: String) {
    val waDigits = normalizeWhatsAppDigits(rawNumber)
    if (waDigits.length < 10) {
        Toast.makeText(context, "সঠিক হোয়াটসঅ্যাপ নম্বর পাওয়া যায়নি।", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val uri = Uri.parse("https://wa.me/$waDigits?text=${Uri.encode(message)}")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(
            context,
            "হোয়াটসঅ্যাপ খোলা সম্ভব হচ্ছে না। ফোনে WhatsApp ইনস্টল আছে কিনা দেখুন।",
            Toast.LENGTH_LONG,
        ).show()
    }
}

const val CUSTOMER_COMPLAINT_CONFIRMATION_MESSAGE =
    "আপনার সমস্যার জন্য আমরা দুঃখিত। আপনার অভিযোগ গ্রহন করা হয়েছে। খুব শিঘ্রই আমরা সমাধান করে দেবো ইনশাআল্লাহ ।"

const val CUSTOMER_COMPLAINT_RESOLVED_MESSAGE =
    "আপনার অভিযোগ এর সমাধান করা হয়েছে।"

fun buildNewComplaintWhatsAppMessage(ticket: ComplaintTicket): String = buildString {
    appendLine("মাশফি অনলাইন — নতুন অভিযোগ!")
    if (ticket.customerId.isNotBlank()) {
        appendLine("গ্রাহক আইডি: ${ticket.customerId}")
    }
    appendLine("নাম: ${ticket.customerName}")
    appendLine("মোবাইল: ${ticket.phone}")
    if (ticket.whatsappNumber.isNotBlank()) {
        appendLine("হোয়াটসঅ্যাপ: ${ticket.whatsappNumber}")
    }
    appendLine("এলাকা: ${ticket.area}")
    appendLine("সমস্যার ধরন: ${ticket.category}")
    append("বিবরণ: ${ticket.description}")
}

fun buildCustomerComplaintConfirmationMessage(): String =
    CUSTOMER_COMPLAINT_CONFIRMATION_MESSAGE

fun buildResolvedComplaintWhatsAppMessage(
    ticket: ComplaintTicket,
    resolutionNote: String,
): String = buildString {
    append(CUSTOMER_COMPLAINT_RESOLVED_MESSAGE)
    if (resolutionNote.isNotBlank()) {
        append("\nনোট: $resolutionNote")
    }
    if (ticket.customerId.isNotBlank()) {
        append("\nগ্রাহক আইডি: ${ticket.customerId} • মাশফি অনলাইন")
    } else {
        append("\nমাশফি অনলাইন")
    }
}

object NotificationHelper {
    private const val CHANNEL_ID = "mashfi_complaints_alerts"
    private const val CHANNEL_NAME = "অভিযোগ ও কাজ নোটিফিকেশন"
    private const val CHANNEL_DESC = "নতুন গ্রাহক অভিযোগ আসলে সাথে সাথে নোটিফিকেশন দেখাবে"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showComplaintNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int,
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(context, notificationId, launchIntent, pendingFlags)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}

@Composable
fun NotificationPermissionEffect() {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* User choice respected gracefully */ },
    )

    LaunchedEffect(Unit) {
        NotificationHelper.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
