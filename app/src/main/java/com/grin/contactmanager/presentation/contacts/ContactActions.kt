package com.grin.contactmanager.presentation.contacts

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.grin.contactmanager.R

/**
 * Hands a contact off to the dialer, SMS or mail app. These intents only pre-fill the other app, so
 * no CALL_PHONE or SEND_SMS permission is needed and nothing happens until the user confirms there.
 */
object ContactActions {
    fun call(context: Context, phone: String) = open(context, Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null))

    fun message(context: Context, phone: String) = open(context, Intent.ACTION_SENDTO, Uri.fromParts("smsto", phone, null))

    fun email(context: Context, address: String) = open(context, Intent.ACTION_SENDTO, Uri.fromParts("mailto", address, null))

    private fun open(context: Context, action: String, uri: Uri) {
        try {
            context.startActivity(Intent(action, uri))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, R.string.contact_no_app, Toast.LENGTH_SHORT).show()
        }
    }
}
