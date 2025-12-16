package com.example.simplecalculator

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.telephony.CellInfo
import android.telephony.CellInfoGsm
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.TelephonyManager
import android.util.Log
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.lang.reflect.Method

class TelephonyActivity : AppCompatActivity() {

    private val TAG = "TelephonyActivity"
    private lateinit var tvTelephonyInfo: TextView

    companion object {
        private const val PERMISSION_REQUEST_CODE = 1
        private val REQUIRED_PERMISSIONS = arrayOf(
            android.Manifest.permission.READ_PHONE_STATE,
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_telephony)

        tvTelephonyInfo = findViewById(R.id.tv_telephony_info)

        if (checkPermissions()) {
            getTelephonyInfo()
        } else {
            requestPermissions()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                getTelephonyInfo()
            } else {
                tvTelephonyInfo.text = "Permissions denied. Cannot get telephony info."
            }
        }
    }

    private fun checkPermissions(): Boolean {
        return REQUIRED_PERMISSIONS.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestPermissions() {
        ActivityCompat.requestPermissions(
            this,
            REQUIRED_PERMISSIONS,
            PERMISSION_REQUEST_CODE
        )
    }

    private fun getTelephonyInfo() {
        val telephonyManager = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

        val stringBuilder = StringBuilder()
        stringBuilder.append("=== Telephony Information ===\n\n")

        try {
            val cellInfoList = telephonyManager.allCellInfo
            if (cellInfoList != null && cellInfoList.isNotEmpty()) {
                for ((index, cellInfo) in cellInfoList.withIndex()) {
                    stringBuilder.append("Cell #${index + 1}:\n")
                    when (cellInfo) {
                        is CellInfoLte -> processLteCellInfo(cellInfo, stringBuilder)
                        is CellInfoGsm -> processGsmCellInfo(cellInfo, stringBuilder)
                        else -> {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && cellInfo is CellInfoNr) {
                                processNrCellInfo(cellInfo, stringBuilder)
                            } else {
                                stringBuilder.append("  Unknown cell type\n")
                            }
                        }
                    }
                    stringBuilder.append("\n")
                }
            } else {
                stringBuilder.append("No cell info available\n")
            }
        } catch (e: SecurityException) {
            stringBuilder.append("Security Exception: ${e.message}\n")
            Log.e(TAG, "Security Exception", e)
        } catch (e: Exception) {
            stringBuilder.append("Error: ${e.message}\n")
            Log.e(TAG, "Error getting telephony info", e)
        }

        // Network operator info
        stringBuilder.append("=== Network Operator ===\n")
        stringBuilder.append("Network Operator: ${telephonyManager.networkOperator}\n")
        stringBuilder.append("Network Operator Name: ${telephonyManager.networkOperatorName}\n")
        stringBuilder.append("Network Country: ${telephonyManager.networkCountryIso}\n")
        stringBuilder.append("Network Type: ${getNetworkTypeName(telephonyManager.dataNetworkType)}\n")

        // SIM info
        stringBuilder.append("\n=== SIM Information ===\n")
        stringBuilder.append("SIM Operator: ${telephonyManager.simOperator}\n")
        stringBuilder.append("SIM Operator Name: ${telephonyManager.simOperatorName}\n")
        stringBuilder.append("SIM Country: ${telephonyManager.simCountryIso}\n")
        stringBuilder.append("SIM State: ${getSimStateName(telephonyManager.simState)}\n")

        tvTelephonyInfo.text = stringBuilder.toString()
    }

    private fun processLteCellInfo(cellInfo: CellInfoLte, sb: StringBuilder) {
        sb.append("  Type: LTE\n")

        val cellIdentity = cellInfo.cellIdentity
        val cellSignal = cellInfo.cellSignalStrength

        sb.append("  CellIdentityLte:\n")

        // Используем reflection для полей, которых может не быть в старых API
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                // Для API 28+ используем доступные методы
                val getBandMethod: Method? = try {
                    cellIdentity.javaClass.getMethod("getBand")
                } catch (e: NoSuchMethodException) {
                    null
                }
                val band = getBandMethod?.invoke(cellIdentity) ?: "N/A"
                sb.append("    Band: $band\n")
            } else {
                sb.append("    Band: (requires API 28+)\n")
            }
        } catch (e: Exception) {
            sb.append("    Band: Error\n")
        }

        // Поля, доступные через публичные методы
        sb.append("    Cell Identity (CI): ${cellIdentity.ci}\n")

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val getEarfcnMethod: Method? = try {
                    cellIdentity.javaClass.getMethod("getEarfcn")
                } catch (e: NoSuchMethodException) {
                    null
                }
                val earfcn = getEarfcnMethod?.invoke(cellIdentity) ?: "N/A"
                sb.append("    EARFCN: $earfcn\n")
            } else {
                sb.append("    EARFCN: (requires API 28+)\n")
            }
        } catch (e: Exception) {
            sb.append("    EARFCN: Error\n")
        }

        sb.append("    MCC: ${getMccString(cellIdentity)}\n")
        sb.append("    MNC: ${getMncString(cellIdentity)}\n")
        sb.append("    PCI: ${cellIdentity.pci}\n")
        sb.append("    TAC: ${cellIdentity.tac}\n")

        sb.append("  CellSignalStrengthLte:\n")
        sb.append("    ASU Level: ${cellSignal.asuLevel}\n")

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val getCqiMethod: Method? = try {
                    cellSignal.javaClass.getMethod("getCqi")
                } catch (e: NoSuchMethodException) {
                    null
                }
                val cqi = getCqiMethod?.invoke(cellSignal) ?: "N/A"
                sb.append("    CQI: $cqi\n")
            } else {
                sb.append("    CQI: (requires API 28+)\n")
            }
        } catch (e: Exception) {
            sb.append("    CQI: Error\n")
        }

        sb.append("    RSRP: ${cellSignal.rsrp} dBm\n")
        sb.append("    RSRQ: ${cellSignal.rsrq} dB\n")
        sb.append("    RSSI: ${cellSignal.rssi} dBm\n")

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val getRssnrMethod: Method? = try {
                    cellSignal.javaClass.getMethod("getRssnr")
                } catch (e: NoSuchMethodException) {
                    null
                }
                val rssnr = getRssnrMethod?.invoke(cellSignal) ?: "N/A"
                sb.append("    RSSNR: $rssnr dB\n")
            } else {
                sb.append("    RSSNR: (requires API 28+)\n")
            }
        } catch (e: Exception) {
            sb.append("    RSSNR: Error\n")
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val getTimingAdvanceMethod: Method? = try {
                    cellSignal.javaClass.getMethod("getTimingAdvance")
                } catch (e: NoSuchMethodException) {
                    null
                }
                val timingAdvance = getTimingAdvanceMethod?.invoke(cellSignal) ?: "N/A"
                sb.append("    Timing Advance: $timingAdvance\n")
            } else {
                sb.append("    Timing Advance: (requires API 28+)\n")
            }
        } catch (e: Exception) {
            sb.append("    Timing Advance: Error\n")
        }
    }

    private fun processGsmCellInfo(cellInfo: CellInfoGsm, sb: StringBuilder) {
        sb.append("  Type: GSM\n")

        val cellIdentity = cellInfo.cellIdentity
        val cellSignal = cellInfo.cellSignalStrength

        sb.append("  CellIdentityGSM:\n")
        sb.append("    Cell Identity (CID): ${cellIdentity.cid}\n")

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val getBsicMethod: Method? = try {
                    cellIdentity.javaClass.getMethod("getBsic")
                } catch (e: NoSuchMethodException) {
                    null
                }
                val bsic = getBsicMethod?.invoke(cellIdentity) ?: "N/A"
                sb.append("    BSIC: $bsic\n")
            } else {
                sb.append("    BSIC: (requires API 29+)\n")
            }
        } catch (e: Exception) {
            sb.append("    BSIC: Error\n")
        }

        sb.append("    ARFCN: ${cellIdentity.arfcn}\n")
        sb.append("    LAC: ${cellIdentity.lac}\n")
        sb.append("    MCC: ${getMccString(cellIdentity)}\n")
        sb.append("    MNC: ${getMncString(cellIdentity)}\n")
        sb.append("    PSC: ${cellIdentity.psc}\n")

        sb.append("  CellSignalStrengthGsm:\n")
        sb.append("    Dbm: ${cellSignal.dbm} dBm\n")
        sb.append("    RSSI: ${cellSignal.rssi}\n")

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val getTimingAdvanceMethod: Method? = try {
                    cellSignal.javaClass.getMethod("getTimingAdvance")
                } catch (e: NoSuchMethodException) {
                    null
                }
                val timingAdvance = getTimingAdvanceMethod?.invoke(cellSignal) ?: "N/A"
                sb.append("    Timing Advance: $timingAdvance\n")
            } else {
                sb.append("    Timing Advance: (requires API 28+)\n")
            }
        } catch (e: Exception) {
            sb.append("    Timing Advance: Error\n")
        }
    }

    private fun processNrCellInfo(cellInfo: CellInfoNr, sb: StringBuilder) {
        sb.append("  Type: NR (5G)\n")

        val cellIdentity = cellInfo.cellIdentity
        val cellSignal = cellInfo.cellSignalStrength

        sb.append("  CellIdentityNr:\n")

        try {
            val getBandsMethod: Method? = try {
                cellIdentity.javaClass.getMethod("getBands")
            } catch (e: NoSuchMethodException) {
                null
            }
            val bands = getBandsMethod?.invoke(cellIdentity)
            sb.append("    Band: $bands\n")
        } catch (e: Exception) {
            sb.append("    Band: Error\n")
        }

        try {
            val getNciMethod: Method? = try {
                cellIdentity.javaClass.getMethod("getNci")
            } catch (e: NoSuchMethodException) {
                null
            }
            val nci = getNciMethod?.invoke(cellIdentity) ?: "N/A"
            sb.append("    NCI: $nci\n")
        } catch (e: Exception) {
            sb.append("    NCI: Error\n")
        }

        try {
            val getPciMethod: Method? = try {
                cellIdentity.javaClass.getMethod("getPci")
            } catch (e: NoSuchMethodException) {
                null
            }
            val pci = getPciMethod?.invoke(cellIdentity) ?: "N/A"
            sb.append("    PCI: $pci\n")
        } catch (e: Exception) {
            sb.append("    PCI: Error\n")
        }

        try {
            val getNrarfcnMethod: Method? = try {
                cellIdentity.javaClass.getMethod("getNrarfcn")
            } catch (e: NoSuchMethodException) {
                null
            }
            val nrarfcn = getNrarfcnMethod?.invoke(cellIdentity) ?: "N/A"
            sb.append("    Nrargcn: $nrarfcn\n")
        } catch (e: Exception) {
            sb.append("    Nrargcn: Error\n")
        }

        try {
            val getTacMethod: Method? = try {
                cellIdentity.javaClass.getMethod("getTac")
            } catch (e: NoSuchMethodException) {
                null
            }
            val tac = getTacMethod?.invoke(cellIdentity) ?: "N/A"
            sb.append("    TAC: $tac\n")
        } catch (e: Exception) {
            sb.append("    TAC: Error\n")
        }

        sb.append("    MCC: ${getMccString(cellIdentity)}\n")
        sb.append("    MNC: ${getMncString(cellIdentity)}\n")

        sb.append("  CellSignalStrengthNr:\n")

        try {
            val getSsRsrpMethod: Method? = try {
                cellSignal.javaClass.getMethod("getSsRsrp")
            } catch (e: NoSuchMethodException) {
                null
            }
            val ssRsrp = getSsRsrpMethod?.invoke(cellSignal) ?: "N/A"
            sb.append("    SS-RSRP: $ssRsrp dBm\n")
        } catch (e: Exception) {
            sb.append("    SS-RSRP: Error\n")
        }

        try {
            val getSsRsrqMethod: Method? = try {
                cellSignal.javaClass.getMethod("getSsRsrq")
            } catch (e: NoSuchMethodException) {
                null
            }
            val ssRsrq = getSsRsrqMethod?.invoke(cellSignal) ?: "N/A"
            sb.append("    SS-RSRQ: $ssRsrq dB\n")
        } catch (e: Exception) {
            sb.append("    SS-RSRQ: Error\n")
        }

        try {
            val getSsSinrMethod: Method? = try {
                cellSignal.javaClass.getMethod("getSsSinr")
            } catch (e: NoSuchMethodException) {
                null
            }
            val ssSinr = getSsSinrMethod?.invoke(cellSignal) ?: "N/A"
            sb.append("    SS-SINR: $ssSinr dB\n")
        } catch (e: Exception) {
            sb.append("    SS-SINR: Error\n")
        }

        try {
            val getTimingAdvanceMethod: Method? = try {
                cellSignal.javaClass.getMethod("getTimingAdvance")
            } catch (e: NoSuchMethodException) {
                null
            }
            val timingAdvance = getTimingAdvanceMethod?.invoke(cellSignal) ?: "N/A"
            sb.append("    Timing Advance: $timingAdvance\n")
        } catch (e: Exception) {
            sb.append("    Timing Advance: Error\n")
        }
    }

    // Вспомогательные методы для получения MCC и MNC через reflection
    private fun getMccString(cellIdentity: Any): String {
        return try {
            val getMccStringMethod: Method? = try {
                cellIdentity.javaClass.getMethod("getMccString")
            } catch (e: NoSuchMethodException) {
                try {
                    cellIdentity.javaClass.getMethod("getMcc")
                } catch (e: NoSuchMethodException) {
                    null
                }
            }
            getMccStringMethod?.invoke(cellIdentity)?.toString() ?: "N/A"
        } catch (e: Exception) {
            "Error"
        }
    }

    private fun getMncString(cellIdentity: Any): String {
        return try {
            val getMncStringMethod: Method? = try {
                cellIdentity.javaClass.getMethod("getMncString")
            } catch (e: NoSuchMethodException) {
                try {
                    cellIdentity.javaClass.getMethod("getMnc")
                } catch (e: NoSuchMethodException) {
                    null
                }
            }
            getMncStringMethod?.invoke(cellIdentity)?.toString() ?: "N/A"
        } catch (e: Exception) {
            "Error"
        }
    }

    private fun getNetworkTypeName(networkType: Int): String {
        return when (networkType) {
            TelephonyManager.NETWORK_TYPE_GPRS -> "GPRS"
            TelephonyManager.NETWORK_TYPE_EDGE -> "EDGE"
            TelephonyManager.NETWORK_TYPE_UMTS -> "UMTS"
            TelephonyManager.NETWORK_TYPE_HSDPA -> "HSDPA"
            TelephonyManager.NETWORK_TYPE_HSUPA -> "HSUPA"
            TelephonyManager.NETWORK_TYPE_HSPA -> "HSPA"
            TelephonyManager.NETWORK_TYPE_LTE -> "LTE"
            TelephonyManager.NETWORK_TYPE_GSM -> "GSM"
            TelephonyManager.NETWORK_TYPE_TD_SCDMA -> "TD_SCDMA"
            TelephonyManager.NETWORK_TYPE_IWLAN -> "IWLAN"
            else -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && networkType == 20) {
                    "5G NR"
                } else {
                    "Unknown ($networkType)"
                }
            }
        }
    }

    private fun getSimStateName(simState: Int): String {
        return when (simState) {
            TelephonyManager.SIM_STATE_ABSENT -> "Absent"
            TelephonyManager.SIM_STATE_PIN_REQUIRED -> "PIN Required"
            TelephonyManager.SIM_STATE_PUK_REQUIRED -> "PUK Required"
            TelephonyManager.SIM_STATE_NETWORK_LOCKED -> "Network Locked"
            TelephonyManager.SIM_STATE_READY -> "Ready"
            TelephonyManager.SIM_STATE_NOT_READY -> "Not Ready"
            TelephonyManager.SIM_STATE_PERM_DISABLED -> "Permanently Disabled"
            TelephonyManager.SIM_STATE_CARD_IO_ERROR -> "Card IO Error"
            TelephonyManager.SIM_STATE_CARD_RESTRICTED -> "Card Restricted"
            else -> "Unknown ($simState)"
        }
    }
}