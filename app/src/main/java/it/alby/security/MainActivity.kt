package it.alby.security

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*

class MainActivity : Activity() {
    // Palette and camera order intentionally preserved.
    private val bg = Color.rgb(13, 19, 29)
    private val panel = Color.rgb(25, 35, 49)
    private val accent = Color.rgb(38, 190, 145)
    private val prefs by lazy { getSharedPreferences("alby_security_settings", MODE_PRIVATE) }

    private fun saved(key: String, fallback: String = ""): String =
        prefs.getString(key, fallback) ?: fallback

    private fun store(key: String, value: String) {
        prefs.edit().putString(key, value.trim()).apply()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showDashboard()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun showDashboard() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(18), dp(18))
            setBackgroundColor(bg)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val menuButton = TextView(this).apply {
            text = "☰"
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(bg)
            setBackgroundColor(accent)
            contentDescription = "Apri menu"
            isClickable = true
            isFocusable = true
            setOnClickListener { showSideMenu() }
        }
        header.addView(menuButton, LinearLayout.LayoutParams(dp(54), dp(48)))
        header.addView(TextView(this).apply {
            text = "ALBY SECURITY"
            textSize = 25f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(12), 0, 0, 0)
        })
        root.addView(header)
        root.addView(TextView(this).apply {
            text = "Il tuo sistema di videosorveglianza"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(4), 0, dp(18))
        })

        val status = TextView(this).apply {
            text = "URMET  •  ${saved("nvr_ip", "192.168.1.8")}:${saved("nvr_port", "554")}\\nParametri salvati sul dispositivo"
            textSize = 13f
            setTextColor(accent)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(panel)
        }
        root.addView(status)

        val systemSettings = Button(this).apply {
            text = "CONFIGURA SISTEMA"
            setOnClickListener { showSystemSettings() }
        }
        root.addView(systemSettings)

        root.addView(sectionTitle("TELECAMERE URMET"))
        val grid = GridLayout(this).apply { columnCount = 2 }
        for (i in 1..4) {
            val tile = cameraTile("URMET $i", "Canale $i", "Tocca per configurare") {
                showCameraSettings("urmet_$i", "URMET $i", "Canale $i", false)
            }
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = dp(132)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(4), dp(4), dp(4), dp(4))
            }
            grid.addView(tile, params)
        }
        root.addView(grid)

        root.addView(sectionTitle("TELECAMERE NOORIO"))
        val noorio = GridLayout(this).apply { columnCount = 2 }
        for (i in 1..3) {
            val tile = cameraTile("NOORIO $i", "B200-SE", "Tocca per configurare") {
                showCameraSettings("noorio_$i", "NOORIO $i", "B200-SE", true)
            }
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = dp(112)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(4), dp(4), dp(4), dp(4))
            }
            noorio.addView(tile, params)
        }
        root.addView(noorio)

        val note = TextView(this).apply {
            text = "Tocca una telecamera per configurarla. Video live non ancora collegato."
            textSize = 11f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
        }
        root.addView(note)
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun showSideMenu() {
        val dialog = Dialog(this)
        val menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(30), dp(16), dp(20))
            setBackgroundColor(panel)
        }
        menu.addView(TextView(this).apply {
            text = "ALBY SECURITY"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(8))
        })
        menu.addView(TextView(this).apply {
            text = "MENU PRINCIPALE"
            textSize = 11f
            setTextColor(accent)
            setPadding(0, 0, 0, dp(22))
        })

        fun menuItem(label: String, action: () -> Unit) {
            menu.addView(TextView(this).apply {
                text = label
                textSize = 16f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), 0, dp(8), 0)
                minHeight = dp(52)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    dialog.dismiss()
                    action()
                }
            })
            menu.addView(View(this).apply {
                setBackgroundColor(Color.rgb(48, 62, 78))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(1)
                )
            })
        }

        menuItem("⌂  Panoramica") { showDashboard() }
        menuItem("⚙  Registratore Urmet") { showSystemSettings() }
        menuItem("◉  Telecamere Urmet") { showCameraMenu(false) }
        menuItem("◉  Telecamere Noorio") { showCameraMenu(true) }
        menuItem("ⓘ  Informazioni") {
            AlertDialog.Builder(this)
                .setTitle("ALBY SECURITY")
                .setMessage("Versione 0.4.0\\nPannello di gestione delle telecamere. La visualizzazione video live sarà attivata dopo la verifica dei collegamenti.")
                .setPositiveButton("OK", null)
                .show()
        }

        dialog.setContentView(menu)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(dp(285), WindowManager.LayoutParams.MATCH_PARENT)
            setGravity(Gravity.START)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            attributes = attributes.apply { dimAmount = 0.55f }
        }
        dialog.show()
        dialog.window?.setLayout(dp(285), WindowManager.LayoutParams.MATCH_PARENT)
        dialog.window?.setGravity(Gravity.START)
    }

    private fun showCameraMenu(isNoorio: Boolean) {
        val names = if (isNoorio) {
            arrayOf("NOORIO 1", "NOORIO 2", "NOORIO 3")
        } else {
            arrayOf("URMET 1", "URMET 2", "URMET 3", "URMET 4")
        }
        AlertDialog.Builder(this)
            .setTitle(if (isNoorio) "Telecamere Noorio" else "Telecamere Urmet")
            .setItems(names) { _, which ->
                val number = which + 1
                if (isNoorio) {
                    showCameraSettings("noorio_$number", names[which], "B200-SE", true)
                } else {
                    showCameraSettings("urmet_$number", names[which], "Canale $number", false)
                }
            }
            .setNegativeButton("Chiudi", null)
            .show()
    }

    private fun sectionTitle(value: String) = TextView(this).apply {
        text = value
        textSize = 13f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        setPadding(dp(2), dp(18), 0, dp(6))
    }

    private fun cameraTile(
        name: String,
        subtitle: String,
        state: String,
        onTap: () -> Unit
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackgroundColor(panel)
            isClickable = true
            isFocusable = true
            setOnClickListener { onTap() }
            addView(TextView(this@MainActivity).apply {
                text = "◉"
                textSize = 23f
                setTextColor(accent)
            })
            addView(TextView(this@MainActivity).apply {
                text = name
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
            })
            addView(TextView(this@MainActivity).apply {
                text = subtitle
                textSize = 11f
                setTextColor(Color.LTGRAY)
            })
            addView(TextView(this@MainActivity).apply {
                text = state
                textSize = 10f
                setTextColor(Color.rgb(240, 190, 95))
            })
        }
    }

    private fun field(label: String, value: String, type: Int = InputType.TYPE_CLASS_TEXT): EditText {
        return EditText(this).apply {
            hint = label
            inputType = type
            setSingleLine()
            setText(value)
        }
    }

    private fun showSystemSettings() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val ip = field("IP del registratore Urmet", saved("nvr_ip", "192.168.1.8"))
        val port = field("Porta RTSP (spesso 554)", saved("nvr_port", "554"), InputType.TYPE_CLASS_NUMBER)
        val user = field("Nome utente NVR", saved("nvr_user"))
        layout.addView(ip)
        layout.addView(port)
        layout.addView(user)
        AlertDialog.Builder(this)
            .setTitle("Configurazione Urmet")
            .setMessage("Inserisci i dati del registratore. La porta e il protocollo esatti dipendono dal modello e dalle impostazioni dell'NVR.")
            .setView(layout)
            .setNegativeButton("Annulla", null)
            .setPositiveButton("Salva") { _, _ ->
                store("nvr_ip", ip.text.toString())
                store("nvr_port", port.text.toString().ifBlank { "554" })
                store("nvr_user", user.text.toString())
                showDashboard()
            }
            .show()
    }

    private fun showCameraSettings(key: String, title: String, subtitle: String, isNoorio: Boolean) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val host = field("Indirizzo IP / host (se disponibile)", saved("${key}_host"))
        val port = field("Porta RTSP", saved("${key}_port", "554"), InputType.TYPE_CLASS_NUMBER)
        val username = field("Nome utente (se richiesto)", saved("${key}_user"))
        val stream = field("Percorso stream (opzionale)", saved("${key}_stream"))
        layout.addView(host)
        layout.addView(port)
        layout.addView(username)
        if (!isNoorio) layout.addView(stream)

        val message = if (isNoorio) {
            "Modello $subtitle. Il collegamento diretto delle Noorio B200-SE deve ancora essere verificato: non è confermato il supporto RTSP/ONVIF. Qui puoi preparare i parametri, senza modificare la configurazione originale delle telecamere."
        } else {
            "Impostazioni del canale sul registratore Urmet. L'indirizzo e il percorso effettivo dello stream vanno verificati sul tuo NVR."
        }

        AlertDialog.Builder(this)
            .setTitle("Configura $title")
            .setMessage(message)
            .setView(layout)
            .setNegativeButton("Annulla", null)
            .setPositiveButton("Salva") { _, _ ->
                store("${key}_host", host.text.toString())
                store("${key}_port", port.text.toString().ifBlank { "554" })
                store("${key}_user", username.text.toString())
                if (!isNoorio) store("${key}_stream", stream.text.toString())
                Toast.makeText(this, "Parametri salvati sul telefono", Toast.LENGTH_SHORT).show()
            }
            .show()
    }
}
