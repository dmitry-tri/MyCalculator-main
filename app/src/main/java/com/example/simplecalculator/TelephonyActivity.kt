package com.example.simplecalculator

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.telephony.*
import android.util.Log
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class TelephonyActivity : AppCompatActivity() {

    private lateinit var tvCellInfo: TextView
    private val TAG = "TelephonyActivity"
    private val PERMISSION_REQUEST_CODE = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_telephony)

        tvCellInfo = findViewById(R.id.tv_cell_info)
        val btnGetCellInfo = findViewById<Button>(R.id.btn_get_cell_info)

        btnGetCellInfo.setOnClickListener {
            if (checkPermissions()) {
                getCellInfo()
            } else {
                requestPermissions()
            }
        }
    }

    private fun checkPermissions(): Boolean {
        val permissionPhoneState = ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.READ_PHONE_STATE
        )
        val permissionCoarseLocation = ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        )
        val permissionFineLocation = ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        )

        return permissionPhoneState == PackageManager.PERMISSION_GRANTED &&
                (permissionCoarseLocation == PackageManager.PERMISSION_GRANTED ||
                        permissionFineLocation == PackageManager.PERMISSION_GRANTED)
    }

    private fun requestPermissions() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(
                android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.ACCESS_COARSE_LOCATION,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ),
            PERMISSION_REQUEST_CODE
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                getCellInfo()
            } else {
                tvCellInfo.text = "Permissions denied"
            }
        }
    }

    private fun getCellInfo() {
        val telephonyManager = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        val cellInfoList = telephonyManager.allCellInfo

        if (cellInfoList == null || cellInfoList.isEmpty()) {
            tvCellInfo.text = "No cell info available"
            return
        }

        val stringBuilder = StringBuilder()

        for (cellInfo in cellInfoList) {
            when (cellInfo) {
                is CellInfoLte -> {
                    stringBuilder.append("=== LTE Cell Info ===\n")
                    val cellIdentity = cellInfo.cellIdentity
                    val cellSignalStrength = cellInfo.cellSignalStrength

                    // CellIdentityLte
                    stringBuilder.append("CellIdentityLte:\n")
                    stringBuilder.append("  Band: ${cellIdentity.bands?.joinToString()}\n")
                    stringBuilder.append("  CellIdentity: ${cellIdentity.ci}\n")
                    stringBuilder.append("  EARFCN: ${cellIdentity.earfcn}\n")
                    stringBuilder.append("  MCC: ${cellIdentity.mccString}\n")
                    stringBuilder.append("  MNC: ${cellIdentity.mncString}\n")
                    stringBuilder.append("  PCI: ${cellIdentity.pci}\n")
                    stringBuilder.append("  TAC: ${cellIdentity.tac}\n")

                    // CellSignalStrengthLte
                    stringBuilder.append("CellSignalStrengthLte:\n")
                    stringBuilder.append("  ASU Level: ${cellSignalStrength.asuLevel}\n")
                    stringBuilder.append("  CQI: ${cellSignalStrength.cqi}\n")
                    stringBuilder.append("  RSRP: ${cellSignalStrength.rsrp} dBm\n")
                    stringBuilder.append("  RSRQ: ${cellSignalStrength.rsrq} dB\n")
                    stringBuilder.append("  RSSI: ${cellSignalStrength.rssi} dBm\n")
                    stringBuilder.append("  RSSNR: ${cellSignalStrength.rssnr} dB\n")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        stringBuilder.append("  Timing Advance: ${cellSignalStrength.timingAdvance}\n")
                    }
                }

                is CellInfoGsm -> {
                    stringBuilder.append("\n=== GSM Cell Info ===\n")
                    val cellIdentity = cellInfo.cellIdentity
                    val cellSignalStrength = cellInfo.cellSignalStrength

                    // CellIdentityGSM
                    stringBuilder.append("CellIdentityGSM:\n")
                    stringBuilder.append("  CellIdentity: ${cellIdentity.cid}\n")
                    stringBuilder.append("  BSIC: ${cellIdentity.bsic}\n")
                    stringBuilder.append("  ARFCN: ${cellIdentity.arfcn}\n")
                    stringBuilder.append("  LAC: ${cellIdentity.lac}\n")
                    stringBuilder.append("  MCC: ${cellIdentity.mccString}\n")
                    stringBuilder.append("  MNC: ${cellIdentity.mncString}\n")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        stringBuilder.append("  PSC: ${cellIdentity.psc}\n")
                    }

                    // CellSignalStrengthGsm
                    stringBuilder.append("CellSignalStrengthGsm:\n")
                    stringBuilder.append("  Dbm: ${cellSignalStrength.dbm} dBm\n")
                    stringBuilder.append("  RSSI: ${cellSignalStrength.rssi}\n")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        stringBuilder.append("  Timing Advance: ${cellSignalStrength.timingAdvance}\n")
                    }
                }

                is CellInfoWcdma -> {
                    stringBuilder.append("\n=== WCDMA (3G) Cell Info ===\n")
                    val cellIdentity = cellInfo.cellIdentity
                    val cellSignalStrength = cellInfo.cellSignalStrength

                    stringBuilder.append("CellIdentityWcdma:\n")
                    stringBuilder.append("  CellIdentity: ${cellIdentity.cid}\n")
                    stringBuilder.append("  LAC: ${cellIdentity.lac}\n")
                    stringBuilder.append("  MCC: ${cellIdentity.mccString}\n")
                    stringBuilder.append("  MNC: ${cellIdentity.mncString}\n")
                    stringBuilder.append("  PSC: ${cellIdentity.psc}\n")
                    stringBuilder.append("  UARFCN: ${cellIdentity.uarfcn}\n")
                }

                else -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && cellInfo is CellInfoNr) {
                        stringBuilder.append("\n=== NR (5G) Cell Info ===\n")
                        val cellIdentity = cellInfo.cellIdentity
                        val cellSignalStrength = cellInfo.cellSignalStrength

                        // CellIdentityNr
                        stringBuilder.append("CellIdentityNr:\n")
                        stringBuilder.append("  Band: ${cellIdentity.bands?.joinToString()}\n")
                        stringBuilder.append("  NCI: ${cellIdentity.nci}\n")
                        stringBuilder.append("  PCI: ${cellIdentity.pci}\n")
                        stringBuilder.append("  NRARFCN: ${cellIdentity.nrarfcn}\n")
                        stringBuilder.append("  TAC: ${cellIdentity.tac}\n")
                        stringBuilder.append("  MCC: ${cellIdentity.mccString}\n")
                        stringBuilder.append("  MNC: ${cellIdentity.mncString}\n")

                        // CellSignalStrengthNr
                        stringBuilder.append("CellSignalStrengthNr:\n")
                        stringBuilder.append("  SS-RSRP: ${cellSignalStrength.ssRsrp} dBm\n")
                        stringBuilder.append("  SS-RSRQ: ${cellSignalStrength.ssRsrq} dB\n")
                        stringBuilder.append("  SS-SINR: ${cellSignalStrength.ssSinr} dB\n")
                        stringBuilder.append("  Timing Advance: ${cellSignalStrength.timingAdvance}\n")
                    } else {
                        stringBuilder.append("\n=== Unknown Cell Type: ${cellInfo::class.simpleName} ===\n")
                    }
                }
            }
            stringBuilder.append("\n")
        }

        tvCellInfo.text = stringBuilder.toString()
        Log.d(TAG, "Cell Info: ${stringBuilder.toString()}")
    }

    override fun onResume() {
        super.onResume()
        if (checkPermissions()) {
            getCellInfo()
        }
    }
}