package com.imtrinity94.pitch.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Telephony
import com.imtrinity94.pitch.core.Search

/** Someone in the phone's contacts. [number] is empty when none is saved. */
data class Person(val name: String, val number: String, val card: Uri)

/** One text message that holds the typed words. [text] is cut to the part around them. */
data class Letter(val from: String, val address: String, val text: String)

/** Searches contacts and SMS while the owner types. Nothing is copied, kept or sent. */
object People {
    fun mayContacts(c: Context) = c.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
    fun mayMessages(c: Context) = c.checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    fun contacts(c: Context): List<Person> = runCatching {
        if (!mayContacts(c)) return emptyList()
        val numbers = HashMap<Long, String>()
        val phone = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        c.contentResolver.query(phone, arrayOf(ContactsContract.CommonDataKinds.Phone.CONTACT_ID, ContactsContract.CommonDataKinds.Phone.NUMBER), null, null, ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY + " DESC")?.use { r ->
            while (r.moveToNext()) numbers.putIfAbsent(r.getLong(0), r.getString(1).orEmpty())
        }
        val out = ArrayList<Person>()
        c.contentResolver.query(ContactsContract.Contacts.CONTENT_URI, arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.LOOKUP_KEY, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY), null, null, null)?.use { r ->
            while (r.moveToNext()) {
                val name = r.getString(2)?.trim().orEmpty()
                if (name.isNotEmpty()) out += Person(name, numbers[r.getLong(0)].orEmpty(), ContactsContract.Contacts.getLookupUri(r.getLong(0), r.getString(1)))
            }
        }
        out
    }.getOrDefault(emptyList())

    /** The newest messages that contain [q], in any case. */
    fun messages(c: Context, q: String, people: List<Person>, most: Int = 4): List<Letter> = runCatching {
        if (q.length < 3 || !mayMessages(c)) return emptyList()
        val like = "%" + q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"
        val out = ArrayList<Letter>()
        c.contentResolver.query(Telephony.Sms.CONTENT_URI, arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY), "${Telephony.Sms.BODY} LIKE ? ESCAPE '\\'", arrayOf(like), "${Telephony.Sms.DATE} DESC")?.use { r ->
            while (out.size < most && r.moveToNext()) {
                val address = r.getString(0).orEmpty()
                out += Letter(people.firstOrNull { Search.sameNumber(it.number, address) }?.name ?: address, address, Search.around(r.getString(1).orEmpty(), q))
            }
        }
        out
    }.getOrDefault(emptyList())
}
