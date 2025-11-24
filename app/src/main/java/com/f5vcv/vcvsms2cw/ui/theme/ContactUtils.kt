package com.f5vcv.vcvsms2cw

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract
import android.util.Log
import androidx.core.content.ContextCompat

object ContactUtils {
    private const val TAG = "ContactUtils"

    private fun normalize(number: String): String = number.replace(Regex("[^+0-9]"), "")

    private fun queryName(context: Context, number: String): String? {
        val trimmed = number.trim()
        if (trimmed.isEmpty()) {
            Log.d(TAG, "queryName: empty number, skipping PhoneLookup")
            return null
        }

        val uri: Uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(trimmed)
        )

        val projection = arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME)
        var cursor: Cursor? = null
        return try {
            cursor = context.contentResolver.query(uri, projection, null, null, null)
            if (cursor != null && cursor.moveToFirst()) cursor.getString(0) else null
        } catch (ex: Exception) {
            Log.w(TAG, "Contact lookup failed for '$number' (uri=$uri)", ex)
            null
        } finally {
            cursor?.close()
        }
    }

    /**
     * Returns display name if found, otherwise null.
     * Checks READ_CONTACTS permission and catches exceptions.
     */
    fun lookupDisplayName(context: Context, rawNumber: String): String? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED) {
            Log.d(TAG, "READ_CONTACTS not granted - skipping lookup")
            return null
        }

        val norm = normalize(rawNumber)
        Log.d(TAG, "lookupDisplayName raw='$rawNumber' normalized='$norm'")

        // try normalized
        queryName(context, norm)?.let { return it }

        // try without leading +
        if (norm.startsWith("+")) {
            queryName(context, norm.removePrefix("+"))?.let { return it }
        }

        // try stripping 1..4 leading digits (simple country-code heuristics)
        for (i in 1..4) {
            if (norm.length > i) {
                queryName(context, norm.substring(i))?.let { return it }
            }
        }

        Log.d(TAG, "No contact match for $rawNumber")
        return null
    }
}

