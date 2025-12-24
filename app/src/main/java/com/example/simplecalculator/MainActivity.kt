package com.example.simplecalculator

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button

class MainActivity  AppCompatActivity() {
    override fun onCreate(savedInstanceState Bundle) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewByIdButton(R.id.btn_goto_calculator).setOnClickListener {
            val intent = Intent(this, CalculatorActivityclass.java)
            startActivity(intent)
        }

        findViewByIdButton(R.id.btn_go_to_location).setOnClickListener {
            val intent = Intent(this, LocationActivityclass.java)
            startActivity(intent)
        }

         Новая кнопка для информации о сетях
        findViewByIdButton(R.id.btn_go_to_telephony).setOnClickListener {
            val intent = Intent(this, TelephonyActivityclass.java)
            startActivity(intent)
        }
    }
}