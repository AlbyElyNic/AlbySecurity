package it.alby.security

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val bg = Color.rgb(13, 19, 29)
    private val panel = Color.rgb(25, 35, 49)
    private val accent = Color.rgb(38, 190, 145)
    private var recorderIp = "192.168.1.8"
    private var rtspPort = "80"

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
        val header = TextView(this).apply {
            text = "ALBY SECURITY"
            textSize = 25f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }
        root.addView(header)
        root.addView(TextView(this).apply {
            text = "Il tuo sistema di videosorveglianza"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(4), 0, dp(18))
        })

        val status = TextView(this).apply {
            text = "URMET  •  $recorderIp:$rtspPort\nConnessione video da configurare"
            textSize = 13f
            setTextColor(accent)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(panel)
        }
        root.addView(status)

        root.addView(sectionTitle("TELECAMERE URMET"))
        val grid = GridLayout(this).apply { columnCount = 2 }
        for (i in 1..4) {
            val tile = cameraTile("URMET $i", "Canale $i", "In attesa del flusso video")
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
            val tile = cameraTile("NOORIO $i", "B200-SE", "Integrazione da verificare")
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = dp(112)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(4), dp(4), dp(4), dp(4))
            }
            noorio.addView(tile, params)
        }
        root.addView(noorio)

        val spacer = View(this)
        root.addView(spacer, LinearLayout.LayoutParams(1, 0, 1f))
        val settings = Button(this).apply {
            text = "IMPOSTAZIONI REGISTRATORE"
            setOnClickListener { showRecorderSettings() }
        }
        root.addView(settings)
        val note = TextView(this).apply {
            text = "Versione iniziale 0.1.0 • Anteprima interfaccia: nessun video live ancora collegato"
            textSize = 11f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        }
        root.addView(note)

        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun sectionTitle(value: String) = TextView(this).apply {
        text = value
        textSize = 13f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        setPadding(dp(2), dp(18), 0, dp(6))
    }

    private fun cameraTile(name: String, subtitle: String, state: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackgroundColor(panel)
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

    private fun showRecorderSettings() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val ip = EditText(this).apply {
            hint = "Indirizzo IP"
            setSingleLine()
            setText(recorderIp)
        }
        val port = EditText(this).apply {
            hint = "Porta RTSP"
            inputType = 2
            setSingleLine()
            setText(rtspPort)
        }
        layout.addView(ip)
        layout.addView(port)
        AlertDialog.Builder(this)
            .setTitle("Registratore Urmet")
            .setMessage("Inserisci i parametri locali del registratore. Non inserire qui la password: la gestione protetta delle credenziali sarà aggiunta in una fase successiva.")
            .setView(layout)
            .setNegativeButton("Annulla", null)
            .setPositiveButton("Salva") { _, _ ->
                recorderIp = ip.text.toString().ifBlank { "192.168.1.8" }
                rtspPort = port.text.toString().ifBlank { "80" }
                showDashboard()
            }
            .show()
    }
}
