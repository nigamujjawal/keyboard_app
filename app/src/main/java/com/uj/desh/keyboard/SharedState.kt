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

    // Callback to reset the keyboard layout/screen to main characters when shown
    var onResetKeyboard: (() -> Unit)? = null

    // Callback to notify selection state changes
    var onSelectionChanged: ((Boolean) -> Unit)? = null
}
