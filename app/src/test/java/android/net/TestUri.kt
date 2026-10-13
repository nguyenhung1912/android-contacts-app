package android.net

import android.os.Parcel

class TestUri : Uri() {
    override fun isHierarchical() = false
    override fun isRelative() = false
    override fun getScheme() = "content"
    override fun getSchemeSpecificPart() = "//com.contactsapp.provider/contacts"
    override fun getEncodedSchemeSpecificPart() = "//com.contactsapp.provider/contacts"
    override fun getAuthority() = "com.contactsapp.provider"
    override fun getEncodedAuthority() = "com.contactsapp.provider"
    override fun getUserInfo() = null
    override fun getEncodedUserInfo() = null
    override fun getHost() = "com.contactsapp.provider"
    override fun getPort() = -1
    override fun getPath() = "/contacts"
    override fun getEncodedPath() = "/contacts"
    override fun getQuery() = null
    override fun getEncodedQuery() = null
    override fun getFragment() = null
    override fun getEncodedFragment() = null
    override fun getPathSegments() = listOf("contacts")
    override fun getLastPathSegment() = "contacts"
    override fun toString() = "content://com.contactsapp.provider/contacts"
    override fun buildUpon() = null
    override fun describeContents() = 0
    override fun writeToParcel(dest: Parcel, flags: Int) {}
}
