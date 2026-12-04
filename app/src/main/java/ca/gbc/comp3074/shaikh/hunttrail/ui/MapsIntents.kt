package ca.gbc.comp3074.shaikh.hunttrail.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

// Opens Google Maps, Facebook or X (app or browser) using implicit intents.
object MapsIntents {

    // Route from the user's current location to the address (FR8)
    fun openDirections(context: Context, address: String) {
        open(context, "https://www.google.com/maps/dir/?api=1&destination=" + Uri.encode(address))
    }

    // Just show a place on the map
    fun openLocation(context: Context, query: String) {
        open(context, "https://www.google.com/maps/search/?api=1&query=" + Uri.encode(query))
    }

    // Link to a place on Google Maps (used when sharing a point)
    fun placeLink(address: String): String =
        "https://www.google.com/maps/search/?api=1&query=" + Uri.encode(address)

    // Share on Facebook through its web share page (FR14)
    fun shareOnFacebook(context: Context, address: String) {
        open(context, "https://www.facebook.com/sharer/sharer.php?u=" + Uri.encode(placeLink(address)))
    }

    // Share on X (Twitter) through its web "post" page (FR15)
    fun shareOnX(context: Context, text: String, address: String) {
        open(
            context,
            "https://twitter.com/intent/tweet?text=" + Uri.encode(text) +
                    "&url=" + Uri.encode(placeLink(address))
        )
    }

    private fun open(context: Context, url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No app found to open this link", Toast.LENGTH_SHORT).show()
        }
    }
}