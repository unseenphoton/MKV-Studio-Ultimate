package com.rahul.mkvstudioapp

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri

fun persistReadUriPermission(resolver: ContentResolver, uri: Uri) {
    try {
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } catch (_: SecurityException) {
        // Some providers do not grant persistable permissions; cached copy still protects media
    }
}

fun persistTreeUriPermission(resolver: ContentResolver, treeUri: Uri) {
    try {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        resolver.takePersistableUriPermission(treeUri, flags)
    } catch (_: SecurityException) {
    }
}