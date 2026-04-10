package com.uj.desh.keyboard

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LocationViewModel(private val repository: LocationRepository) : ViewModel() {

    var isLoading by mutableStateOf(false)
        private set

    fun shareLocation(context: Context, onLocationFetched: (String) -> Unit, onPermissionRequired: () -> Unit) {
        if (!hasLocationPermission(context) || !isLocationEnabled(context)) {
            onPermissionRequired()
            return
        }

        isLoading = true
        viewModelScope.launch {
            val location = repository.getCurrentLocation()
            if (location != null) {
                val address = withContext(Dispatchers.IO) {
                    repository.getAddressFromLocation(location)
                }
                
                val lat = location.latitude
                val lng = location.longitude
                val mapsUrl = "http://maps.google.com/maps?q=loc:$lat,$lng"
                
                val message = StringBuilder()
                message.append("Current Location: ${address ?: "Unknown Address"}\n\n")
                message.append(mapsUrl)
                message.append("\nLatitude: $lat, Longitude: $lng")
                
                onLocationFetched(message.toString())
            } else {
                // If getCurrentLocation failed even with permissions, trigger prompt as fallback
                onPermissionRequired()
            }
            isLoading = false
        }
    }

    private fun hasLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun isLocationEnabled(context: Context): Boolean {
        val locationManager = context.getSystemService("location") as LocationManager
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
               locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }
}
