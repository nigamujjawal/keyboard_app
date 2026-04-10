package com.uj.desh.keyboard

import android.net.Uri

object SharedState {
    @Volatile
    var pendingGifUri: Uri? = null
    
    @Volatile
    var pendingGifDesc: String? = null
    
    // Flag to notify the service that a new GIF is ready to be committed
    @Volatile
    var isNewGifAvailable: Boolean = false
}
