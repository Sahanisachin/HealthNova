package com.example.chatbothealthcare

data class UserProfile(
    val uid: String = "",
    val fullName: String = "",
    val age: String = "",
    val gender: String = "",
    val bloodGroup: String = "",
    val height: String = "",
    val weight: String = "",
    val allergies: String = "",
    val medicalConditions: String = "",
    val medications: String = "",
    val emergencyContact: String = "",
    val fitnessGoal: String = "",
    val dietPreference: String = "",
    val phoneNumber: String = "",
    val email: String = "",
    val profilePhotoUrl: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    
    // Health Tracking Data
    val dailyWaterGoal: Int = 2000,
    val currentWaterIntake: Int = 0,
    val dailyStepGoal: Int = 6000,
    val currentSteps: Int = 0,
    val lastHeartRate: Int = 0,
    val sleepHours: Float = 0f,
    val systolicBP: Int = 0,
    val diastolicBP: Int = 0,
    val healthScore: Int = 75,
    
    // Reminders
    val reminders: List<MedicineReminder> = emptyList()
)
