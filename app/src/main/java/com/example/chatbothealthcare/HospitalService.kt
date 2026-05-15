package com.example.chatbothealthcare

import android.location.Location
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

@Serializable
data class PlacesResponse(
    val results: List<PlaceResult>,
    val status: String
)

@Serializable
data class PlaceResult(
    val name: String,
    val vicinity: String,
    val geometry: Geometry,
    val rating: Double? = null
)

@Serializable
data class Geometry(
    val location: LocationData
)

@Serializable
data class LocationData(
    val lat: Double,
    val lng: Double
)

data class Hospital(
    val name: String,
    val address: String,
    val distance: Float, // in meters
    val rating: Double?
)

class HospitalService(private val apiKey: String) {
    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun getNearbyHospitals(lat: Double, lng: Double): List<Hospital> = withContext(Dispatchers.IO) {
        val url = "https://maps.googleapis.com/maps/api/place/nearbysearch/json" +
                "?location=$lat,$lng" +
                "&radius=5000" +
                "&type=hospital" +
                "&key=$apiKey"

        val request = Request.Builder().url(url).build()

        try {
            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string() ?: ""
                if (!response.isSuccessful || responseBody.isEmpty()) return@withContext emptyList()

                val placesResponse = json.decodeFromString<PlacesResponse>(responseBody)
                
                placesResponse.results.map { result ->
                    val hospitalLocation = Location("").apply {
                        latitude = result.geometry.location.lat
                        longitude = result.geometry.location.lng
                    }
                    val userLocation = Location("").apply {
                        latitude = lat
                        longitude = lng
                    }
                    val distance = userLocation.distanceTo(hospitalLocation)

                    Hospital(
                        name = result.name,
                        address = result.vicinity,
                        distance = distance,
                        rating = result.rating
                    )
                }.sortedBy { it.distance }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
