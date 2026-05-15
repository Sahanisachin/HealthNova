package com.example.chatbothealthcare

class RateLimiter(private val maxRequests: Int, private val perTimeMillis: Long) {
    private val requestTimestamps = mutableListOf<Long>()

    @Synchronized
    fun canRequest(): Boolean {
        val currentTime = System.currentTimeMillis()
        // Remove timestamps older than the period
        requestTimestamps.removeAll { it < (currentTime - perTimeMillis) }
        
        return if (requestTimestamps.size < maxRequests) {
            requestTimestamps.add(currentTime)
            true
        } else {
            false
        }
    }

    fun getRemainingTimeMillis(): Long {
        if (requestTimestamps.isEmpty()) return 0
        val oldest = requestTimestamps.first()
        val currentTime = System.currentTimeMillis()
        val expiry = oldest + perTimeMillis
        return (expiry - currentTime).coerceAtLeast(0)
    }
}
