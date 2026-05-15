package com.example.chatbothealthcare

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class UserViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    
    private val _userProfile = mutableStateOf<UserProfile?>(null)
    val userProfile: State<UserProfile?> = _userProfile
    
    private val _isLoading = mutableStateOf(false)
    val isLoading: State<Boolean> = _isLoading

    fun fetchProfile() {
        val uid = auth.currentUser?.uid ?: return
        _isLoading.value = true
        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                _userProfile.value = doc.toObject(UserProfile::class.java)
                _isLoading.value = false
            }
            .addOnFailureListener {
                _isLoading.value = false
            }
    }

    fun updateProfile(profile: UserProfile, onComplete: (Boolean) -> Unit = {}) {
        val uid = auth.currentUser?.uid ?: return
        _isLoading.value = true
        db.collection("users").document(uid).set(profile)
            .addOnSuccessListener {
                _userProfile.value = profile
                _isLoading.value = false
                onComplete(true)
            }
            .addOnFailureListener {
                _isLoading.value = false
                onComplete(false)
            }
    }

    fun addReminder(reminder: MedicineReminder) {
        val current = _userProfile.value ?: return
        val updatedReminders = current.reminders + reminder
        updateProfile(current.copy(reminders = updatedReminders))
    }

    fun updateReminderStatus(reminderId: String, isEnabled: Boolean) {
        val current = _userProfile.value ?: return
        val updatedReminders = current.reminders.map {
            if (it.id == reminderId) it.copy(isEnabled = isEnabled) else it
        }
        updateProfile(current.copy(reminders = updatedReminders))
    }

    fun deleteReminder(reminderId: String) {
        val current = _userProfile.value ?: return
        val updatedReminders = current.reminders.filter { it.id != reminderId }
        updateProfile(current.copy(reminders = updatedReminders))
    }

    fun addWater(ml: Int) {
        val current = _userProfile.value ?: return
        val updated = current.copy(currentWaterIntake = current.currentWaterIntake + ml)
        updateProfile(updated)
    }

    fun updateHeartRate(bpm: Int) {
        val current = _userProfile.value ?: return
        val updated = current.copy(lastHeartRate = bpm)
        updateProfile(updated)
    }
    
    fun updateBP(systolic: Int, diastolic: Int) {
        val current = _userProfile.value ?: return
        val updated = current.copy(systolicBP = systolic, diastolicBP = diastolic)
        updateProfile(updated)
    }

    fun calculateBMI(): Double? {
        val p = _userProfile.value ?: return null
        val h = p.height.toDoubleOrNull() ?: return null
        val w = p.weight.toDoubleOrNull() ?: return null
        if (h <= 0 || w <= 0) return null
        return w / ((h / 100) * (h / 100))
    }

    fun getBMICategory(bmi: Double): String {
        return when {
            bmi < 18.5 -> "Underweight"
            bmi < 25 -> "Normal"
            bmi < 30 -> "Overweight"
            else -> "Obese"
        }
    }
    
    fun calculateDailyCalories(): Int {
        val p = _userProfile.value ?: return 2000
        val weight = p.weight.toDoubleOrNull() ?: 70.0
        val height = p.height.toDoubleOrNull() ?: 170.0
        val age = p.age.toIntOrNull() ?: 25
        
        return if (p.gender.equals("Female", ignoreCase = true)) {
            (10 * weight + 6.25 * height - 5 * age - 161).toInt()
        } else {
            (10 * weight + 6.25 * height - 5 * age + 5).toInt()
        }
    }
}
