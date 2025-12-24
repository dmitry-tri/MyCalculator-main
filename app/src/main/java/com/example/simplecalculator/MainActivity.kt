package com.example.simplecalculator

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.btn_goto_calculator).setOnClickListener {
            val intent = Intent(this, CalculatorActivity::class.java)
            startActivity(intent)
        }

        findViewById<Button>(R.id.btn_go_to_location).setOnClickListener {
            val intent = Intent(this, LocationActivity::class.java)
            startActivity(intent)
        }

        // Новая кнопка для информации о сетях
        findViewById<Button>(R.id.btn_go_to_telephony).setOnClickListener {
            val intent = Intent(this, TelephonyActivity::class.java)
            startActivity(intent)
        }

        // Новая кнопка для ZMQ сокетов
        findViewById<Button>(R.id.btn_go_to_zmq).setOnClickListener {
            val intent = Intent(this, ZmqActivity::class.java)
            startActivity(intent)
        }
    }
}