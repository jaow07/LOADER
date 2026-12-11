package com.dev.opener

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == 1001 && grantResult == PackageManager.PERMISSION_GRANTED) {
            updateStatus("Shizuku autorizado")
            openWithShizuku()
        } else {
            updateStatus("Permissao Shizuku negada")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(permissionListener)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        statusText = TextView(this).apply {
            text = "Pronto"
            setPadding(0, 0, 0, 32)
        }

        val openBtn = Button(this).apply {
            text = "Abrir Opcoes do Desenvolvedor (Shizuku)"
            setOnClickListener { checkAndRun() }
        }

        val offBtn = Button(this).apply {
            text = "Desativar Modo Desenvolvedor"
            setOnClickListener {
                runShizukuCmd("settings put global development_settings_enabled 0")
                updateStatus("Modo desenvolvedor desativado (0)")
            }
        }

        layout.addView(statusText)
        layout.addView(openBtn)
        layout.addView(offBtn)
        setContentView(layout)
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeRequestPermissionResultListener(permissionListener)
    }

    private fun updateStatus(msg: String) {
        statusText.text = msg
    }

    private fun checkAndRun() {
        if (!Shizuku.pingBinder()) {
            updateStatus("Shizuku nao esta rodando")
            Toast.makeText(this, "Inicie o Shizuku primeiro", Toast.LENGTH_SHORT).show()
            return
        }
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            openWithShizuku()
        } else {
            Shizuku.requestPermission(1001)
        }
    }

    private fun runShizukuCmd(cmd: String) {
        try {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }
            val proc = method.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
            proc.waitFor()
        } catch (e: Throwable) {
            Toast.makeText(this, "Erro Shizuku: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun openWithShizuku() {
        runShizukuCmd("settings put global development_settings_enabled 1")
        updateStatus("Abrindo Opcoes do Desenvolvedor...")
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (_: Throwable) {
            try {
                val miuiIntent = Intent().apply {
                    component = ComponentName(
                        "com.android.settings",
                        "com.android.settings.Settings\$DevelopmentSettingsDashboardActivity"
                    )
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(miuiIntent)
            } catch (e: Throwable) {
                Toast.makeText(this, "Erro ao abrir: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
