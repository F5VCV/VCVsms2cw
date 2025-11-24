package com.f5vcv.vcvsms2cw

data class RecentSms(val sender: String, val body: String, val timestamp: Long)

object RecentSmsStore {
    private val lock = Any()
    private var last: RecentSms? = null

    fun save(sender: String, body: String) {
        val now = System.currentTimeMillis()
        synchronized(lock) {
            last = RecentSms(sender, body, now)
        }
    }

    /**
     * Return and clear the stored message if it is not older than maxAgeMs.
     * Default max age is 10 seconds.
     */
    fun takeRecent(maxAgeMs: Long = 10_000L): RecentSms? {
        val now = System.currentTimeMillis()
        synchronized(lock) {
            val m = last
            if (m != null && now - m.timestamp <= maxAgeMs) {
                last = null
                return m
            }
            return null
        }
    }
}
