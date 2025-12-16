package com.example.simplecalculator

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


data class LocationData(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double?,
    val time: Long,
    val provider: String,
    val accuracy: Float
)

class LocationActivity : AppCompatActivity(), LocationListener {

    private lateinit var locationManager: LocationManager
    private lateinit var tvLat: TextView
    private lateinit var tvLon: TextView
    private lateinit var tvAlt: TextView
    private lateinit var tvTime: TextView
    private lateinit var btnGetLocation: Button
    private lateinit var btnStartUpdates: Button
    private lateinit var btnStopUpdates: Button
    private lateinit var btnBackToMain: Button

    private val gson = Gson()
    private val locationFile = "location_data.json"

    companion object {
        private const val PERMISSION_REQUEST_ACCESS_LOCATION = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_location)

        initViews()
        setupClickListeners()
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }

    private fun initViews() {
        tvLat = findViewById(R.id.tv_lat)
        tvLon = findViewById(R.id.tv_lon)
        tvAlt = findViewById(R.id.tv_alt)
        tvTime = findViewById(R.id.tv_time)
        btnGetLocation = findViewById(R.id.btn_get_location)
        btnStartUpdates = findViewById(R.id.btn_start_updates)
        btnStopUpdates = findViewById(R.id.btn_stop_updates)
        btnBackToMain = findViewById(R.id.btn_back_to_main)
    }

    private fun setupClickListeners() {
        btnGetLocation.setOnClickListener {
            getLastKnownLocation()
        }

        btnStartUpdates.setOnClickListener {
            startLocationUpdates()
        }

        btnStopUpdates.setOnClickListener {
            stopLocationUpdates()
        }

        btnBackToMain.setOnClickListener {
            finish()
        }
    }

    private fun getLastKnownLocation() {
        if (checkPermissions()) {
            if (isLocationEnabled()) {
                try {
                    if (ActivityCompat.checkSelfPermission(
                            this,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        val lastKnownLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                        if (lastKnownLocation != null) {
                            updateLocationUI(lastKnownLocation)
                            saveLocationToFile(lastKnownLocation)
                        } else {
                            val networkLocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                            if (networkLocation != null) {
                                updateLocationUI(networkLocation)
                                saveLocationToFile(networkLocation)
                            } else {
                                Toast.makeText(this, "No last known location available", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                } catch (e: SecurityException) {
                    Toast.makeText(this, "Security exception: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Please enable location services", Toast.LENGTH_SHORT).show()
                val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                startActivity(intent)
            }
        } else {
            requestPermissions()
        }
    }

    private fun startLocationUpdates() {
        if (checkPermissions()) {
            if (isLocationEnabled()) {
                try {
                    if (ActivityCompat.checkSelfPermission(
                            this,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        locationManager.requestLocationUpdates(
                            LocationManager.GPS_PROVIDER,
                            10000L,
                            10f,
                            this
                        )
                        Toast.makeText(this, "Location updates started", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: SecurityException) {
                    Toast.makeText(this, "Security exception: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Please enable location services", Toast.LENGTH_SHORT).show()
            }
        } else {
            requestPermissions()
        }
    }

    private fun stopLocationUpdates() {
        locationManager.removeUpdates(this)
        Toast.makeText(this, "Location updates stopped", Toast.LENGTH_SHORT).show()
    }

    override fun onLocationChanged(location: Location) {
        updateLocationUI(location)
        saveLocationToFile(location)
    }

    private fun updateLocationUI(location: Location) {
        tvLat.text = "Latitude: ${location.latitude}"
        tvLon.text = "Longitude: ${location.longitude}"
        tvAlt.text = "Altitude: ${if (location.hasAltitude()) location.altitude else "N/A"}"

        val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val timeString = timeFormat.format(Date(location.time))
        tvTime.text = "Time: $timeString"
    }

    private fun saveLocationToFile(location: Location) {
        try {
            val locationData = JsonObject().apply {
                addProperty("latitude", location.latitude)
                addProperty("longitude", location.longitude)
                addProperty("altitude", if (location.hasAltitude()) location.altitude else null)
                addProperty("time", location.time)
                addProperty("provider", location.provider)
                addProperty("accuracy", location.accuracy)
            }
            val existingLocations = loadExistingLocations()
            existingLocations.add(locationData)
            val jsonString = gson.toJson(existingLocations)
            val file = File(filesDir, "location_data.json")
            FileOutputStream(file).use { fos ->
                fos.write(jsonString.toByteArray())
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error saving location: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadExistingLocations(): JsonArray {
        return try {
            val file = File(filesDir, "location_data.json")
            if (file.exists()) {
                val jsonString = file.readText()
                if (jsonString.isNotBlank()) {
                    gson.fromJson(jsonString, JsonArray::class.java)
                } else {
                    JsonArray()
                }
            } else {
                JsonArray()
            }
        } catch (e: Exception) {
            JsonArray()
        }
    }

    private fun checkPermissions(): Boolean {
        return (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED)
    }

    private fun requestPermissions() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ),
            PERMISSION_REQUEST_ACCESS_LOCATION
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_ACCESS_LOCATION) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                Toast.makeText(this, "Location permissions granted", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Location permissions denied", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun isLocationEnabled(): Boolean {
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    override fun onProviderEnabled(provider: String) {
        Toast.makeText(this, "Provider enabled: $provider", Toast.LENGTH_SHORT).show()
    }

    override fun onProviderDisabled(provider: String) {
        Toast.makeText(this, "Provider disabled: $provider", Toast.LENGTH_SHORT).show()
    }

    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {
        // Обработка изменения статуса провайдера
    }

    override fun onDestroy() {
        super.onDestroy()
        stopLocationUpdates()
    }
}