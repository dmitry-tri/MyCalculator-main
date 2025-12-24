package com.example.simplecalculator

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.zeromq.SocketType
import org.zeromq.ZContext
import org.zeromq.ZMQ
import kotlin.concurrent.thread

class InternalZmqActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvLog: TextView
    private lateinit var btnStartTest: Button
    private lateinit var btnStopTest: Button
    private lateinit var btnClearLog: Button

    private val handler = Handler(Looper.getMainLooper())
    private var isRunning = false
    private var serverThread: Thread? = null
    private var clientThread: Thread? = null
    private val TAG = "InternalZmqActivity"
    private val logMessages = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_internal_zmq)

        tvStatus = findViewById(R.id.tv_internal_status)
        tvLog = findViewById(R.id.tv_internal_log)
        btnStartTest = findViewById(R.id.btn_start_internal_test)
        btnStopTest = findViewById(R.id.btn_stop_internal_test)
        btnClearLog = findViewById(R.id.btn_clear_log)

        btnStartTest.setOnClickListener {
            startZmqTest()
        }

        btnStopTest.setOnClickListener {
            stopZmqTest()
        }

        btnClearLog.setOnClickListener {
            logMessages.clear()
            updateLogView()
        }

        addLog("Готов к внутреннему тесту ZMQ")
        updateStatus("Остановлено")
    }

    private fun startZmqTest() {
        if (isRunning) return

        isRunning = true
        updateStatus("Запуск теста...")
        addLog("Запуск внутреннего ZMQ теста")

        // Запускаем сервер в отдельном потоке
        serverThread = thread(start = true) {
            runInternalZmqServer()
        }

        // Даем серверу время на запуск
        Thread.sleep(1000)

        // Запускаем клиент в отдельном потоке
        clientThread = thread(start = true) {
            runInternalZmqClient()
        }

        updateStatus("Тест запущен")
    }

    private fun stopZmqTest() {
        if (!isRunning) return

        isRunning = false
        updateStatus("Остановка теста...")
        addLog("Остановка ZMQ теста")

        // Прерываем потоки
        serverThread?.interrupt()
        clientThread?.interrupt()

        serverThread = null
        clientThread = null

        updateStatus("Остановлено")
    }

    private fun runInternalZmqServer() {
        val context = ZContext()
        val socket = context.createSocket(SocketType.REP)

        try {
            socket.bind("tcp://*:5555")
            addLog("[СЕРВЕР] Запущен на порту 5555")

            var messageCount = 0

            while (isRunning && !Thread.currentThread().isInterrupted) {
                try {
                    // Получаем сообщение от клиента
                    val request = socket.recvStr(0)
                    messageCount++

                    handler.post {
                        addLog("[СЕРВЕР] Получено: $request (всего: $messageCount)")
                    }

                    // Имитируем обработку
                    Thread.sleep(500)

                    // Отправляем ответ
                    val response = "Ответ сервера на: $request (#$messageCount)"
                    socket.send(response, 0)

                } catch (e: Exception) {
                    if (isRunning) {
                        handler.post {
                            addLog("[СЕРВЕР] Ошибка: ${e.message}")
                        }
                    }
                    break
                }
            }
        } catch (e: Exception) {
            handler.post {
                addLog("[СЕРВЕР] Критическая ошибка: ${e.message}")
            }
        } finally {
            socket.close()
            context.close()
            handler.post {
                addLog("[СЕРВЕР] Остановлен")
            }
        }
    }

    private fun runInternalZmqClient() {
        val context = ZContext()
        val socket = context.createSocket(SocketType.REQ)

        try {
            socket.connect("tcp://127.0.0.1:5555")
            addLog("[КЛИЕНТ] Подключен к серверу")

            var messageNumber = 0

            while (isRunning && !Thread.currentThread().isInterrupted) {
                try {
                    messageNumber++

                    // Отправляем сообщение
                    val message = "Сообщение от клиента #$messageNumber"
                    socket.send(message, 0)

                    handler.post {
                        addLog("[КЛИЕНТ] Отправлено: $message")
                    }

                    // Получаем ответ
                    val reply = socket.recvStr(0)

                    handler.post {
                        addLog("[КЛИЕНТ] Получен ответ: $reply")
                    }

                    // Ждем перед отправкой следующего сообщения
                    Thread.sleep(2000)

                } catch (e: Exception) {
                    if (isRunning) {
                        handler.post {
                            addLog("[КЛИЕНТ] Ошибка: ${e.message}")
                        }
                    }
                    break
                }
            }
        } catch (e: Exception) {
            handler.post {
                addLog("[КЛИЕНТ] Критическая ошибка: ${e.message}")
            }
        } finally {
            socket.close()
            context.close()
            handler.post {
                addLog("[КЛИЕНТ] Отключен")
            }
        }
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
        stopZmqTest()
    }
}