package com.example.wear_os

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var audioHelper: AudioHelper
    private lateinit var audioManager: AudioManager
    private lateinit var speakerStatusText: TextView
    private lateinit var bluetoothStatusText: TextView
    private lateinit var openBluetoothButton: Button
    private lateinit var playAudioButton: Button
    private lateinit var stopAudioButton: Button
    private lateinit var testAlarmButton: Button
    private lateinit var readMessageButton: Button
    private lateinit var securityAlertButton: Button
    private lateinit var voiceFeedbackButton: Button

    private var mediaPlayer: MediaPlayer? = null
    private var textToSpeech: TextToSpeech? = null
    private var audioDeviceCallback: AudioDeviceCallback? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.all { it.value }
        if (allGranted) {
            setupAudioDeviceCallback()
        } else {
            Toast.makeText(
                this,
                "Permissões necessárias para detecção de dispositivos de áudio",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        audioHelper = AudioHelper(this)
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager

        initializeViews()
        checkPermissions()
        initializeTextToSpeech()
        updateDeviceStatus()
        setupButtons()
    }

    private fun initializeViews() {
        speakerStatusText = findViewById(R.id.speakerStatusText)
        bluetoothStatusText = findViewById(R.id.bluetoothStatusText)
        openBluetoothButton = findViewById(R.id.openBluetoothButton)
        playAudioButton = findViewById(R.id.playAudioButton)
        stopAudioButton = findViewById(R.id.stopAudioButton)
        testAlarmButton = findViewById(R.id.testAlarmButton)
        readMessageButton = findViewById(R.id.readMessageButton)
        securityAlertButton = findViewById(R.id.securityAlertButton)
        voiceFeedbackButton = findViewById(R.id.voiceFeedbackButton)
    }

    private fun checkPermissions() {
        val permissions = mutableListOf<String>()
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            permissions.add(Manifest.permission.BLUETOOTH)
            permissions.add(Manifest.permission.BLUETOOTH_ADMIN)
        }

        val permissionsToRequest = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (permissionsToRequest.isNotEmpty()) {
            requestPermissionLauncher.launch(permissionsToRequest.toTypedArray())
        } else {
            setupAudioDeviceCallback()
        }
    }

    private fun setupAudioDeviceCallback() {
        audioDeviceCallback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                runOnUiThread {
                    updateDeviceStatus()
                    if (audioHelper.audioOutputAvailable(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)) {
                        Toast.makeText(
                            this@MainActivity,
                            "Bluetooth conectado",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                runOnUiThread {
                    updateDeviceStatus()
                    if (!audioHelper.audioOutputAvailable(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)) {
                        Toast.makeText(
                            this@MainActivity,
                            "Bluetooth desconectado",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }

        audioManager.registerAudioDeviceCallback(audioDeviceCallback, null)
    }

    private fun updateDeviceStatus() {
        val hasSpeaker = audioHelper.hasSpeaker()
        val hasBluetooth = audioHelper.hasBluetooth()

        speakerStatusText.text = getString(
            R.string.speaker_status,
            if (hasSpeaker) getString(R.string.available) else getString(R.string.unavailable)
        )

        bluetoothStatusText.text = getString(
            R.string.bluetooth_status,
            if (hasBluetooth) getString(R.string.available) else getString(R.string.unavailable)
        )
    }

    private fun setupButtons() {
        openBluetoothButton.setOnClickListener {
            openBluetoothSettings()
        }

        playAudioButton.setOnClickListener {
            playAudio()
        }

        stopAudioButton.setOnClickListener {
            stopAudio()
        }

        testAlarmButton.setOnClickListener {
            playAlarmSound()
        }

        readMessageButton.setOnClickListener {
            readMessage()
        }

        securityAlertButton.setOnClickListener {
            playSecurityAlert()
        }

        voiceFeedbackButton.setOnClickListener {
            playVoiceFeedback()
        }
    }

    private fun openBluetoothSettings() {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            putExtra("EXTRA_CONNECTION_ONLY", true)
            putExtra("EXTRA_CLOSE_ON_CONNECT", true)
            putExtra("android.bluetooth.devicepicker.extra.FILTER_TYPE", 1)
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Não foi possível abrir as configurações Bluetooth",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun playAudio() {
        try {
            stopAudio()
            // Criando um tom de exemplo usando ToneGenerator ou MediaPlayer
            // Para um arquivo real, você precisaria adicionar um arquivo de áudio em res/raw
            mediaPlayer = MediaPlayer.create(this, android.R.raw.alarm_alert)
            mediaPlayer?.apply {
                setOnCompletionListener {
                    stopAudio()
                }
                start()
                Toast.makeText(this@MainActivity, "Reproduzindo áudio", Toast.LENGTH_SHORT).show()
            } ?: run {
                Toast.makeText(
                    this@MainActivity,
                    "Erro ao criar MediaPlayer",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } catch (e: Exception) {
            Toast.makeText(
                this@MainActivity,
                "Erro ao reproduzir áudio: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun stopAudio() {
        mediaPlayer?.apply {
            if (isPlaying) {
                stop()
            }
            release()
        }
        mediaPlayer = null
    }

    private fun playAlarmSound() {
        try {
            stopAudio()
            mediaPlayer = MediaPlayer.create(this, android.R.raw.alarm_alert)
            mediaPlayer?.apply {
                isLooping = true
                setOnCompletionListener {
                    stopAudio()
                }
                start()
                Toast.makeText(
                    this@MainActivity,
                    "Alarme ativado",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } catch (e: Exception) {
            Toast.makeText(
                this@MainActivity,
                "Erro ao tocar alarme: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun readMessage() {
        val message = getString(R.string.sample_message)
        textToSpeech?.speak(message, TextToSpeech.QUEUE_FLUSH, null, null)
        Toast.makeText(this, "Lendo mensagem", Toast.LENGTH_SHORT).show()
    }

    private fun playSecurityAlert() {
        val alertMessage = getString(R.string.security_message)
        textToSpeech?.speak(alertMessage, TextToSpeech.QUEUE_FLUSH, null, null)
        
        // Tocar som de alerta também
        try {
            stopAudio()
            mediaPlayer = MediaPlayer.create(this, android.R.raw.alarm_alert)
            mediaPlayer?.apply {
                setOnCompletionListener {
                    stopAudio()
                }
                start()
            }
        } catch (e: Exception) {
            // Ignorar erro de áudio, TTS já está funcionando
        }
        
        Toast.makeText(this, "Alerta de segurança ativado", Toast.LENGTH_SHORT).show()
    }

    private fun playVoiceFeedback() {
        val instruction = getString(R.string.instruction_message)
        textToSpeech?.speak(instruction, TextToSpeech.QUEUE_FLUSH, null, null)
        Toast.makeText(this, "Feedback por voz", Toast.LENGTH_SHORT).show()
    }

    private fun initializeTextToSpeech() {
        textToSpeech = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = textToSpeech?.setLanguage(Locale("pt", "BR"))
                if (result == TextToSpeech.LANG_MISSING_DATA || 
                    result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Toast.makeText(
                        this,
                        "Idioma português não suportado",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } else {
                Toast.makeText(
                    this,
                    "Falha ao inicializar Text-to-Speech",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        audioDeviceCallback?.let {
            audioManager.unregisterAudioDeviceCallback(it)
        }
        stopAudio()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
    }
}

