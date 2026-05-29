package com.uj.desh.keyboard

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.google.android.gms.common.api.ResolvableApiException

class PermissionRequestActivity : ComponentActivity() {

    private var isMicRequest = false

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.entries.all { it.value }
        if (granted) {
            if (isMicRequest) {
                notifyMicAndFinish()
            } else {
                checkLocationSettings()
            }
        } else {
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Ensure transparency and no animation
        window.setBackgroundDrawableResource(android.R.color.transparent)
        overridePendingTransition(0, 0)

        isMicRequest = intent.getBooleanExtra("request_mic", false)

        val permissionsToRequest = if (isMicRequest) {
            arrayOf(Manifest.permission.RECORD_AUDIO)
        } else {
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        }

        val allGranted = permissionsToRequest.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }

        if (allGranted) {
            if (isMicRequest) {
                notifyMicAndFinish()
            } else {
                checkLocationSettings()
            }
        } else {
            requestPermissionLauncher.launch(permissionsToRequest)
        }
    }

    private fun notifyMicAndFinish() {
        sendBroadcast(Intent("com.uj.desh.MIC_READY"))
        overridePendingTransition(0, 0)
        finish()
    }

    private fun checkLocationSettings() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000).build()
        val builder = LocationSettingsRequest.Builder().addLocationRequest(locationRequest)
        val client = LocationServices.getSettingsClient(this)
        val task = client.checkLocationSettings(builder.build())

        task.addOnSuccessListener {
            notifyAndFinish()
        }

        task.addOnFailureListener { exception ->
            if (exception is ResolvableApiException) {
                try {
                    val intentSenderRequest = androidx.activity.result.IntentSenderRequest.Builder(exception.resolution).build()
                    locationSettingsLauncher.launch(intentSenderRequest)
                } catch (sendEx: Exception) {
                    finish()
                }
            } else {
                finish()
            }
        }
    }

    private val locationSettingsLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            notifyAndFinish()
        } else {
            finish()
        }
    }

    private fun notifyAndFinish() {
        // Send broadcast to keyboard service to retry location sharing
        sendBroadcast(Intent("com.uj.desh.LOCATION_READY"))
        overridePendingTransition(0, 0)
        finish()
    }

    override fun finish() {
        super.finish()
        overridePendingTransition(0, 0)
    }
}
