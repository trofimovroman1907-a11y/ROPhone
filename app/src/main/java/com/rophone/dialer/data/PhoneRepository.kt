package com.rophone.dialer.data

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.content.ContentProviderOperation
import android.provider.ContactsContract
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat

class PhoneRepository(private val context: Context) {
    private val resolver = context.contentResolver
    private val telecom: TelecomManager? = context.getSystemService(TelecomManager::class.java)
    private val preferences = context.getSharedPreferences("rophone_preferences", Context.MODE_PRIVATE)
    private val blockedPreferences = context.getSharedPreferences("rophone_blocked", Context.MODE_PRIVATE)
    private val localCallHistory = LocalCallHistory(context)

    fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun hasContactsPermission(): Boolean = hasPermission(Manifest.permission.READ_CONTACTS)
    fun hasPhoneStatePermission(): Boolean = hasPermission(Manifest.permission.READ_PHONE_STATE)

    fun loadCallHistory(): List<CallLogItem> = localCallHistory.loadAll()
    fun deleteCallHistoryEntry(id: String): Boolean = localCallHistory.delete(id)

    fun loadContacts(): List<ContactItem> {
        if (!hasContactsPermission()) return emptyList()
        val result = mutableListOf<ContactItem>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
            ContactsContract.Contacts.STARRED
        )
        try {
            resolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE LOCALIZED ASC"
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                val starColumn = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.STARRED)
                val seen = mutableSetOf<String>()
                while (cursor.moveToNext()) {
                    val id = cursor.getString(idColumn) ?: continue
                    val number = cursor.getString(numberColumn).orEmpty()
                    val key = "$id|${normalizePhoneNumber(number)}"
                    if (!seen.add(key)) continue
                    result += ContactItem(
                        id = id,
                        name = cursor.getString(nameColumn).orEmpty().ifBlank { number },
                        number = number,
                        photoUri = cursor.getString(photoColumn),
                        starred = cursor.getInt(starColumn) == 1
                    )
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        } catch (_: IllegalArgumentException) {
            return emptyList()
        }
        return result
    }

    fun simOptions(): List<SimOption> {
        if (!hasPhoneStatePermission()) return emptyList()
        return try {
            telecom?.callCapablePhoneAccounts.orEmpty().mapIndexed { index, handle ->
                val accountLabel = telecom?.getPhoneAccount(handle)?.label?.toString()
                SimOption(handle, accountLabel?.takeIf { it.isNotBlank() } ?: "SIM ${index + 1}")
            }
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    fun preferredSim(options: List<SimOption>): SimOption? {
        val savedComponent = preferences.getString("preferred_sim_component", null) ?: return null
        val savedId = preferences.getString("preferred_sim_id", null) ?: return null
        return options.firstOrNull {
            it.handle.componentName.flattenToString() == savedComponent && it.handle.id == savedId
        }
    }

    fun rememberSim(handle: PhoneAccountHandle) {
        preferences.edit()
            .putString("preferred_sim_component", handle.componentName.flattenToString())
            .putString("preferred_sim_id", handle.id)
            .apply()
    }

    fun forgetPreferredSim() {
        preferences.edit().remove("preferred_sim_component").remove("preferred_sim_id").apply()
    }

    fun placeCall(number: String, sim: PhoneAccountHandle? = null): Boolean {
        val cleanNumber = number.trim()
        if (cleanNumber.isBlank()) return false
        return try {
            val extras = android.os.Bundle().apply {
                if (sim != null) putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, sim)
            }
            telecom?.placeCall(Uri.fromParts("tel", cleanNumber, null), extras)
            telecom != null
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    fun saveContact(contactId: String?, name: String, number: String): Boolean {
        if (!hasPermission(Manifest.permission.WRITE_CONTACTS) ||
            !hasPermission(Manifest.permission.READ_CONTACTS)
        ) return false

        val cleanName = name.trim()
        val cleanNumber = number.trim()
        if (cleanName.isBlank() || cleanNumber.isBlank()) return false

        return try {
            if (contactId.isNullOrBlank()) {
                val operations = arrayListOf(
                    ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                        .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                        .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                        .build(),
                    ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, cleanName)
                        .build(),
                    ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, cleanNumber)
                        .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                        .build()
                )
                resolver.applyBatch(ContactsContract.AUTHORITY, operations)
            } else {
                val rawId = resolver.query(
                    ContactsContract.RawContacts.CONTENT_URI,
                    arrayOf(ContactsContract.RawContacts._ID),
                    "${ContactsContract.RawContacts.CONTACT_ID}=?",
                    arrayOf(contactId),
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                } ?: return false

                val nameValues = ContentValues().apply {
                    put(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                    put(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, cleanName)
                }
                val nameUpdated = resolver.update(
                    ContactsContract.Data.CONTENT_URI,
                    nameValues,
                    "${ContactsContract.Data.RAW_CONTACT_ID}=? AND ${ContactsContract.Data.MIMETYPE}=?",
                    arrayOf(rawId, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                )
                if (nameUpdated == 0) {
                    nameValues.put(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                    resolver.insert(ContactsContract.Data.CONTENT_URI, nameValues)
                }

                val phoneValues = ContentValues().apply {
                    put(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    put(ContactsContract.CommonDataKinds.Phone.NUMBER, cleanNumber)
                    put(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                }
                val phoneId = resolver.query(
                    ContactsContract.Data.CONTENT_URI,
                    arrayOf(ContactsContract.Data._ID),
                    "${ContactsContract.Data.RAW_CONTACT_ID}=? AND ${ContactsContract.Data.MIMETYPE}=?",
                    arrayOf(rawId, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE),
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
                if (phoneId != null) {
                    resolver.update(
                        ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, phoneId.toLong()),
                        phoneValues,
                        null,
                        null
                    )
                } else {
                    phoneValues.put(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                    resolver.insert(ContactsContract.Data.CONTENT_URI, phoneValues)
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun deleteContact(contactId: String): Boolean {
        if (!hasPermission(Manifest.permission.WRITE_CONTACTS)) return false
        return try {
            resolver.delete(
                ContactsContract.RawContacts.CONTENT_URI,
                "${ContactsContract.RawContacts.CONTACT_ID}=?",
                arrayOf(contactId)
            ) > 0
        } catch (_: Exception) {
            false
        }
    }

    fun toggleStar(contactId: String, starred: Boolean): Boolean {
        if (!hasPermission(Manifest.permission.WRITE_CONTACTS)) return false
        return try {
            val values = ContentValues().apply { put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0) }
            resolver.update(
                ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId.toLong()),
                values,
                null,
                null
            ) > 0
        } catch (_: Exception) {
            false
        }
    }

    fun blockedNumbers(): Set<String> = blockedPreferences.getStringSet("numbers", emptySet()).orEmpty().toSet()

    fun isBlocked(number: String): Boolean {
        val normalized = normalizePhoneNumber(number)
        return normalized.isNotBlank() && normalized in blockedNumbers()
    }

    fun blockNumber(number: String) {
        val normalized = normalizePhoneNumber(number)
        if (normalized.isBlank()) return
        val updated = blockedNumbers().toMutableSet().apply { add(normalized) }
        blockedPreferences.edit().putStringSet("numbers", updated).apply()
    }

    fun unblockNumber(number: String) {
        val normalized = normalizePhoneNumber(number)
        val updated = blockedNumbers().toMutableSet().apply { remove(normalized) }
        blockedPreferences.edit().putStringSet("numbers", updated).apply()
    }

    fun themeMode(): String = preferences.getString("theme_mode", "system") ?: "system"
    fun setThemeMode(mode: String) { preferences.edit().putString("theme_mode", mode).apply() }

    companion object {
        fun normalizePhoneNumber(number: String): String = number.filter { it.isDigit() || it == '+' }
    }
}
