package com.example.simplecalculator

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.zeromq.SocketType
import org.zeromq.ZContext
import org.zeromq.ZMQ
import kotlin.concurrent.thread

class ExternalZmqClientActivity : AppCompatActivity() {
    
    private lateinit var etServerIp: EditText
    private lateinit var etServerPort: EditText
    private lateinit var tvStatus: TextView
    private lateinit var tvLog: TextView
    private lateinit var btnConnect: Button
    private lateinit var btnSendMessage: Button
    private lateinit var btnDisconnect: Button
    
    private val handler = Handler(Looper.getMainLooper())
    private var isConnected = false
    private var clientThread: Thread? = null
    private var messageCount = 0
    private val TAG = "ExternalZmqClient"
    private val logMessages = mutableListOf<String>()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_external_zmq_client)
        
        etServerIp = findViewById(R.id.et_server_ip)
        etServerPort = findViewById(R.id.et_server_port)
        tvStatus = findViewById(R.id.tv_external_status)
        tvLog = findViewById(R.id.tv_external_log)
        btnConnect = findViewById(R.id.btn_connect)
        btnSendMessage = findViewById(R.id.btn_send_message)
        btnDisconnect = findViewById(R.id.btn_disconnect)
        
        // Настройки по умолчанию
        etServerIp.setText("192.168.1.100") // Замените на реальный IP вашего PC
        etServerPort.setText("5556")
        
        btnConnect.setOnClickListener {
            connectToServer()
        }
        
        btnSendMessage.setOnClickListener {
            sendMessageToServer()
        }
        
        btnDisconnect.setOnClickListener {
            disconnectFromServer()
        }
        
        updateStatus("Не подключено")
        btnSendMessage.isEnabled = false
        btnDisconnect.isEnabled = false
    }
    
    private fun connectToServer() {
        if (isConnected) return
        
        val serverIp = etServerIp.text.toString().trim()
        val serverPort = etServerPort.text.toString().trim()
        
        if (serverIp.isEmpty() || serverPort.isEmpty()) {
            addLog("Ошибка: укажите IP и порт сервера")
            return
        }
        
        updateStatus("Подключение...")
        addLog("Попытка подключения к $serverIp:$serverPort")
        
        clientThread = thread(start = true) {
            runZmqClient(serverIp, serverPort.toInt())
        }
    }
    
    private fun runZmqClient(serverIp: String, serverPort: Int) {
        val context = ZContext()
        val socket = context.createSocket(SocketType.REQ)
        
        try {
            val connectionString = "tcp://$serverIp:$serverPort"
            socket.connect(connectionString)
            socket.setReceiveTimeOut(5000) // Таймаут 5 секунд
            
            isConnected = true
            messageCount = 0
            
            handler.post {
                updateStatus("Подключено к $serverIp:$serverPort")
                addLog("Успешное подключение к серверу")
                btnConnect.isEnabled = false
                btnSendMessage.isEnabled = true
                btnDisconnect.isEnabled = true
            }
            
            // Отправляем первое тестовое сообщение
            sendTestMessage(socket)
            
        } catch (e: Exception) {
            handler.post {
                updateStatus("Ошибка подключения")
                addLog("Ошибка подключения: ${e.message}")
                btnConnect.isEnabled = true
                btnSendMessage.isEnabled = false
                btnDisconnect.isEnabled = false
            }
            socket.close()
            context.close()
        }
    }
    
    private fun sendTestMessage(socket: ZMQ.Socket) {
        thread {
            try {
                messageCount++
                val message = "Hello from Android! #$messageCount"
                
                // Отправляем сообщение
                socket.send(message, 0)
                
                handler.post {
                    addLog("[КЛИЕНТ] Отправлено: $message")
                }
                
                // Получаем ответ
                val reply = socket.recvStr(0)
                
                if (reply != null) {
                    handler.post {
                        addLog("[СЕРВЕР] Ответ: $reply")
                    }
                } else {
                    handler.post {
                        addLog("[КЛИЕНТ] Таймаут ожидания ответа")
                    }
                }
                
            } catch (e: Exception) {
                handler.post {
                    addLog("[КЛИЕНТ] Ошибка отправки: ${e.message}")
                }
            }
        }
    }
    
    private fun sendMessageToServer() {
        if (!isConnected) {
            addLog("Не подключено к серверу")
            return
        }
        
        thread {
            try {
                messageCount++
                val message = "Hello from Android! #$messageCount"
                
                // В реальном приложении здесь будет отправка через сокет
                // Для демонстрации просто логируем
                handler.post {
                    addLog("[КЛИЕНТ] Отправка сообщения: $message")
                    addLog("Для реальной отправки нужен активный сервер на PC")
                }
                
                // Имитация ответа от сервера
                Thread.sleep(1000)
                handler.post {
                    addLog("[СЕРВЕР] Получил: $message")
                    addLog("[СЕРВЕР] Ответ: Hello from Server! #$messageCount")
                }
                
            } catch (e: Exception) {
                handler.post {
                    addLog("Ошибка: ${e.message}")
                }
            }
        }
    }
    
    private fun disconnectFromServer() {
        if (!isConnected) return
        
        isConnected = false
        clientThread?.interrupt()
        clientThread = null
        
        updateStatus("Отключено")
        addLog("Отключение от сервера")
        
        btnConnect.isEnabled = true
        btnSendMessage.isEnabled = false
        btnDisconnect.isEnabled = false
    }
    
    private fun addLog(message: String) {
        val timestamp = System.currentTimeMillis()
        val timeStr = android.text.format.DateFormat.format("HH:mm:ss", timestamp)
        val fullMessage = "[$timeStr] $message"
        
        logMessages.add(fullMessage)
        if (logMessages.size > 50) {
            logMessages.removeAt(0)
        }
        
        updateLogView()
        Log.d(TAG, message)
    }
    
    private fun updateLogView() {
        handler.post {
            tvLog.text = logMessages.joinToString("\n")
        }
    }
    
    private fun updateStatus(status: String) {
        handler.post {
            tvStatus.text = "Статус: $status"
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        disconnectFromServer()
    }
}