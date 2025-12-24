package com.example.simplecalculator

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class ZmqActivity : AppCompatActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_zmq)
        
        val tvStatus = findViewById<TextView>(R.id.tv_zmq_status)
        val btnInternalTest = findViewById<Button>(R.id.btn_internal_test)
        val btnConnectToServer = findViewById<Button>(R.id.btn_connect_to_server)
        val btnGoBack = findViewById<Button>(R.id.btn_go_back)
        
        tvStatus.text = "ZMQ Activity готов к работе"
        
        // Кнопка для внутреннего тестирования
        btnInternalTest.setOnClickListener {
            val intent = Intent(this, InternalZmqActivity::class.java)
            startActivity(intent)
        }
        
        // Кнопка для подключения к серверу на PC
        btnConnectToServer.setOnClickListener {
            val intent = Intent(this, ExternalZmqClientActivity::class.java)
            startActivity(intent)
        }
        
        // Кнопка для возврата
        btnGoBack.setOnClickListener {
            finish()
        }
    }
}