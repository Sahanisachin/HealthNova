package com.example.chatbothealthcare

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d("BootReceiver", "Device rebooted, rescheduling alarms...")
            val pendingResult = goAsync()
            val auth = FirebaseAuth.getInstance()
            val db = FirebaseFirestore.getInstance()
            val uid = auth.currentUser?.uid
            
            if (uid == null) {
                pendingResult.finish()
                return
            }

            db.collection("users").document(uid).get()
                .addOnSuccessListener { doc ->
                    val profile = doc.toObject(UserProfile::class.java)
                    profile?.reminders?.forEach { reminder ->
                        if (reminder.isEnabled) {
                            scheduleMedicineAlarms(context, reminder)
                        }
                    }
                    pendingResult.finish()
                }
                .addOnFailureListener { e ->
                    Log.e("BootReceiver", "Failed to fetch reminders on boot: ${e.message}")
                    pendingResult.finish()
                }
        }
    }
}
