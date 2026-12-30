package it.alby.security

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.Network
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.net.ConnectException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.util.Locale
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import androidx.media3.ui.PlayerView
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.text.InputType
import android.view.Gravity
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.media3.common.VideoSize
import kotlin.math.max
import kotlin.math.min
import android.view.View
import android.view.WindowManager
import android.widget.*

class MainActivity : Activity() {
    // Palette and camera order intentionally preserved.
    private val bg = Color.rgb(13, 19, 29)
    private val panel = Color.rgb(25, 35, 49)
    private val accent = Color.rgb(38, 190, 145)
    private val prefs by lazy { getSharedPreferences("alby_security_settings", MODE_PRIVATE) }

    private var liveDialog: Dialog? = null
    private var sessionPassword: String? = null

    override fun onStop() {
        liveDialog?.dismiss()
        super.onStop()
    }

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
        menuButton.textSize = 22f
        val menuYellow = Color.rgb(240, 190, 95)
        menuButton.setTextColor(bg)
        menuButton.background = android.graphics.drawable.GradientDrawable().apply {
            setColor(menuYellow)
            cornerRadius = dp(9).toFloat()
        }
        header.addView(menuButton, LinearLayout.LayoutParams(dp(40), dp(40)))
        header.addView(TextView(this).apply {
            text = "ALBY SECURITY"
            textSize = 23f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(12), 0, 0, 0)
        })
        root.addView(header)
        root.addView(sectionTitle("TELECAMERE URMET", accent))
        val grid = GridLayout(this).apply { columnCount = 2 }
        for (i in 1..4) {
            val tile = cameraTile("URMET $i", "Canale " + channelAt(i))
            tile.isFocusable = true
            tile.contentDescription = "URMET $i, video dal vivo"
            tile.setOnClickListener { showUrmetPosition(i) }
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
            val tile = cameraTile("NOORIO $i", "Portale video")
            tile.isFocusable = true
            tile.contentDescription = "NOORIO $i, apri portale video e scegli la telecamera"
            tile.setOnClickListener { openNoorioPortal() }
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
            text = "Tocca una Urmet per il video live. Vista 4 Urmet dal menu."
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
        menuItem("⚙  Parametri NVR") { showSystemSettings() }
        menuItem("▣  Vista 4 Urmet") { showUrmetGrid() }
        menuItem("▣  Ordine telecamere Urmet") { showUrmetOrderSettings() }
        menuItem(if (urmetVpnActive()) "◉  Disattiva VPN" else "◉  Attiva VPN") {
            controlTailscale(!urmetVpnActive())
        }
        menuItem("⚙  Diagnosi Urmet") { showLocalDiagnostics(configHost()) }
        menuItem("◉  Telecamere Noorio") { openNoorioPortal() }
        menuItem("ⓘ  Informazioni") {
            AlertDialog.Builder(this)
                .setTitle("ALBY SECURITY")
                .setMessage("Versione " + packageManager.getPackageInfo(packageName, 0).versionName + "\nVideo Urmet: 4 canali, Wi-Fi o VPN privata configurata. La connessione VPN richiede un ponte a casa. Noorio: portale ufficiale tramite scheda Chrome integrata, con ritorno all'app; seleziona la telecamera nel portale.")
                .setPositiveButton("OK", null)
                .show()
        }

        dialog.setContentView(menu)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(dp(245), WindowManager.LayoutParams.MATCH_PARENT)
            setGravity(Gravity.START)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            attributes = attributes.apply { dimAmount = 0.55f }
        }
        dialog.show()
        dialog.window?.setLayout(dp(245), WindowManager.LayoutParams.MATCH_PARENT)
        dialog.window?.setGravity(Gravity.END)
    }

    private fun openNoorioPortal() {
        // Chrome Custom Tabs use the real browser engine and its existing
        // authenticated session. The app never reads portal credentials.
        val uri = Uri.parse("https://webclient.noorio.com/")
        val session = Bundle().apply {
            putBinder("android.support.customtabs.extra.SESSION", null)
        }
        val browser = Intent(Intent.ACTION_VIEW, uri).apply {
            putExtras(session)
            putExtra("android.support.customtabs.extra.TOOLBAR_COLOR", bg)
            putExtra("android.support.customtabs.extra.TITLE_VISIBILITY", 1)
            setPackage("com.android.chrome")
        }
        try {
            startActivity(browser)
        } catch (_: android.content.ActivityNotFoundException) {
            // Use another installed browser capable of handling Custom Tabs.
            try {
                startActivity(browser.setPackage(null))
            } catch (_: android.content.ActivityNotFoundException) {
                Toast.makeText(this, "Installa Chrome per visualizzare Noorio", Toast.LENGTH_LONG).show()
            }
        }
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

    private fun sectionTitle(value: String, color: Int = Color.WHITE) = TextView(this).apply {
        text = value
        textSize = 13f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(color)
        setPadding(dp(2), dp(18), 0, dp(6))
    }

    private fun cameraTile(
        name: String,
        subtitle: String
    ): LinearLayout {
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


    // The NVR stores one credential for all channels; password stays in memory unless the
    // owner selects local encrypted storage. The AES key cannot be exported from Android Keystore.
    private val nvrKeyAlias = "alby_nvr_aes_v1"
    private fun configHost() = saved("nvr_ip", "").ifBlank { saved("urmet_1_host", "192.168.1.8") }
    private fun configPort(): Int = if (prefs.getBoolean("nvr_configured", false)) {
        saved("nvr_port", "80").toIntOrNull() ?: 80
    } else saved("urmet_test_port", "80").toIntOrNull() ?: 80
    private fun configUser() = saved("nvr_user").ifBlank { saved("urmet_1_user") }

    private fun getNvrKey(create: Boolean): SecretKey? {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = ks.getKey(nvrKeyAlias, null) as? SecretKey
        if (existing != null || !create) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(nvrKeyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build())
        return generator.generateKey()
    }

    private fun encryptNvrPassword(password: String): Pair<String, String> {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, requireNotNull(getNvrKey(true)))
        return Pair(Base64.encodeToString(cipher.iv, Base64.NO_WRAP),
            Base64.encodeToString(cipher.doFinal(password.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP))
    }

    private fun storedNvrPassword(): String? = runCatching {
        val blob = saved("nvr_secret_cipher")
        val iv = saved("nvr_secret_iv")
        if (blob.isBlank() || iv.isBlank()) return@runCatching null
        val key = getNvrKey(false) ?: return@runCatching null
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
        String(cipher.doFinal(Base64.decode(blob, Base64.NO_WRAP)), Charsets.UTF_8)
    }.getOrNull()

    private fun showSystemSettings() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }
        val ip = field("IP del registratore Urmet", configHost())
        val port = field("Porta RTSP", configPort().toString(), InputType.TYPE_CLASS_NUMBER)
        val user = field("Nome utente NVR", configUser())
        val previous = sessionPassword ?: storedNvrPassword()
        val password = field(if (previous == null) "Password del registratore" else "Password già impostata (lascia vuoto)", "",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD).apply {
            isSaveEnabled = false
            if (android.os.Build.VERSION.SDK_INT >= 26) importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
        }
        val remember = CheckBox(this).apply {
            text = "Ricorda password in modo protetto sul telefono"
            isChecked = prefs.contains("nvr_secret_cipher") || !prefs.getBoolean("nvr_configured", false)
        }
        layout.addView(ip)
        layout.addView(port)
        layout.addView(user)
        layout.addView(password)
        layout.addView(remember)
        val d = AlertDialog.Builder(this).setTitle("Parametri Urmet")
            .setMessage("Una sola configurazione per tutte e quattro le telecamere. La password non viene inviata né condivisa.")
            .setView(ScrollView(this).apply { addView(layout) })
            .setNegativeButton("Annulla", null)
            .setPositiveButton("Salva", null).create()
        d.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        d.setOnDismissListener { password.text?.clear() }
        d.show()
        d.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val address = ip.text.toString().trim()
            val p = port.text.toString().toIntOrNull()
            val name = user.text.toString().trim()
            val entered = password.text.toString()
            if (!privateIpv4(address)) { ip.error = "IP della rete privata non valido"; return@setOnClickListener }
            if (p == null || p !in 1..65535) { port.error = "Porta non valida"; return@setOnClickListener }
            if (name.isBlank()) { user.error = "Inserisci il nome utente"; return@setOnClickListener }
            val changed = address != configHost() || name != configUser() || p != configPort()
            val pass = if (entered.isNotEmpty()) entered else if (!changed) previous else null
            if (pass.isNullOrEmpty()) { password.error = "Inserisci la password del registratore"; return@setOnClickListener }
            val editor = prefs.edit()
            var savedSecurely = false
            if (remember.isChecked) {
                val protected = runCatching { encryptNvrPassword(pass) }.getOrNull()
                if (protected != null) {
                    editor.putString("nvr_secret_iv", protected.first)
                        .putString("nvr_secret_cipher", protected.second)
                    savedSecurely = true
                } else {
                    editor.remove("nvr_secret_iv").remove("nvr_secret_cipher")
                }
            } else {
                editor.remove("nvr_secret_iv").remove("nvr_secret_cipher")
            }
            sessionPassword = pass
            editor.putString("nvr_ip", address).putString("nvr_port", p.toString())
                .putString("nvr_user", name).putBoolean("nvr_configured", true).apply()
            val warning = remember.isChecked && !savedSecurely
            d.dismiss()
            showDashboard()
            Toast.makeText(this, if (warning) "Password disponibile solo per questa sessione" else "Parametri Urmet salvati", Toast.LENGTH_LONG).show()
        }
    }

    private fun channelAt(position: Int): Int = prefs.getInt("urmet_order_" + position, position).coerceIn(1, 4)

    private fun showUrmetOrderSettings() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }
        val labels = listOf("Canale 1", "Canale 2", "Canale 3", "Canale 4")
        val controls = (1..4).map { position ->
            box.addView(TextView(this).apply { text = "Riquadro URMET " + position })
            Spinner(this).apply {
                adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, labels)
                setSelection(channelAt(position)-1)
                box.addView(this)
            }
        }
        val d = AlertDialog.Builder(this).setTitle("Ordine dei riquadri Urmet")
            .setMessage("Assegna ogni canale a una posizione diversa. Non cambia la configurazione sul registratore.")
            .setView(box).setNegativeButton("Annulla", null).setPositiveButton("Salva", null).create()
        d.show()
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val order = controls.map { it.selectedItemPosition + 1 }
            if (order.distinct().size != 4) {
                Toast.makeText(this, "Assegna ciascun canale una sola volta", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            val editor = prefs.edit()
            order.forEachIndexed { index, ch -> editor.putInt("urmet_order_" + (index + 1), ch) }
            editor.apply()
            d.dismiss()
            showDashboard()
        }
    }

    private class UrmetCredentials(val host: String, val port: Int, val user: String, val password: String)
    private fun configuredNvr(): UrmetCredentials? {
        val address = configHost()
        if (nvrNetwork(address) == null) {
            Toast.makeText(this, "Collegati al Wi-Fi di casa o alla VPN privata", Toast.LENGTH_LONG).show()
            return null
        }
        val port = configPort()
        val user = configUser()
        val pass = sessionPassword ?: storedNvrPassword()
        if (!privateIpv4(address) || port !in 1..65535 || user.isBlank() || pass.isNullOrEmpty()) {
            Toast.makeText(this, "Imposta i Parametri NVR dal menu laterale", Toast.LENGTH_LONG).show()
            return null
        }
        return UrmetCredentials(address, port, user, pass)
    }

    private fun channelUri(settings: UrmetCredentials, channel: Int, subtype: Int): Uri =
        Uri.parse("rtsp://" + settings.host + ":" + settings.port + "/rtsp/streaming?channel=" +
            String.format(Locale.US, "%02d", channel) + "&subtype=" + subtype)

    private fun showUrmetPosition(position: Int) {
        val settings = configuredNvr() ?: return
        showUrmetLive(channelUri(settings, channelAt(position), 0), settings.user, settings.password, position)
    }

    // Read-only access is limited to a private IPv4 address, via local Wi-Fi or
    // an active VPN that explicitly routes the recorder address.
    private fun privateIpv4(host: String): Boolean {
        val parts = host.split(".")
        if (parts.size != 4) return false
        val numbers = parts.map { it.toIntOrNull() ?: return false }
        if (numbers.any { it !in 0..255 }) return false
        return numbers[0] == 10 ||
            (numbers[0] == 172 && numbers[1] in 16..31) ||
            (numbers[0] == 192 && numbers[1] == 168)
    }

    private fun nvrNetwork(host: String): Network? {
        if (!privateIpv4(host)) return null
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return null
        val caps = cm.getNetworkCapabilities(network) ?: return null
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
            val address = InetAddress.getByAddress(host.split(".").map { it.toInt().toByte() }.toByteArray())
            // A generic internet VPN or unconfigured tunnel is not sufficient.
            // Require an explicit private subnet/host route, not a default route.
            val routes = cm.getLinkProperties(network)?.routes ?: return null
            val route = routes.filter { it.matches(address) }.maxByOrNull { it.destination.prefixLength }
            return if (route != null && route.destination.prefixLength >= 8) network else null
        }
        return if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) network else null
    }

    private val tailscalePackage = "com.tailscale.ipn"

    private fun hasActiveVpn(): Boolean {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        return cm.getNetworkCapabilities(cm.activeNetwork)
            ?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
    }

    private fun urmetVpnActive(): Boolean =
        hasActiveVpn() && nvrNetwork(configHost()) != null

    private fun openTailscale() {
        val launch = packageManager.getLaunchIntentForPackage(tailscalePackage)
        if (launch != null) {
            runCatching { startActivity(launch) }.onFailure {
                Toast.makeText(this, "Apri Tailscale dal telefono", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(this, "Installa Tailscale dal Play Store", Toast.LENGTH_LONG).show()
        }
    }

    private fun controlTailscale(connect: Boolean) {
        if (packageManager.getLaunchIntentForPackage(tailscalePackage) == null) {
            Toast.makeText(this, "Installa e configura Tailscale sul telefono", Toast.LENGTH_LONG).show()
            return
        }
        if (connect && hasActiveVpn() && !urmetVpnActive()) {
            AlertDialog.Builder(this).setTitle("VPN già attiva")
                .setMessage("La VPN corrente non ha un percorso per Urmet. Verifica Tailscale prima di cambiare collegamento.")
                .setPositiveButton("Apri Tailscale") { _, _ -> openTailscale() }
                .setNegativeButton("Annulla", null).show()
            return
        }

        // Tailscale exposes these official Android automation actions. Scope every
        // request to Tailscale; the button never controls an unrelated VPN.
        val command = if (connect) "com.tailscale.ipn.CONNECT_VPN" else "com.tailscale.ipn.DISCONNECT_VPN"
        val intent = Intent(command).setPackage(tailscalePackage)
        val launched = runCatching { startActivity(intent) }.isSuccess
        if (!launched) {
            // Compatibility with earlier Tailscale releases using IPNReceiver.
            runCatching {
                sendBroadcast(Intent(command).setClassName(tailscalePackage, "com.tailscale.ipn.IPNReceiver"))
            }
        }
        val handler = Handler(Looper.getMainLooper())
        val dialog = AlertDialog.Builder(this).setTitle(if (connect) "Attiva VPN" else "Disattiva VPN")
            .setMessage(if (connect) "Connessione a Tailscale in corso…" else "Disconnessione da Tailscale in corso…")
            .setNegativeButton("Chiudi", null)
            .setPositiveButton("Apri Tailscale") { _, _ -> openTailscale() }.create()
        dialog.setOnDismissListener { handler.removeCallbacksAndMessages(null) }
        dialog.show()
        var attempts = 0
        val check = object : Runnable {
            override fun run() {
                if (!dialog.isShowing || isFinishing || isDestroyed) return
                val done = if (connect) urmetVpnActive() else !hasActiveVpn()
                if (done) {
                    dialog.dismiss()
                    Toast.makeText(this@MainActivity,
                        if (connect) "VPN attiva per Urmet" else "VPN disattivata", Toast.LENGTH_LONG).show()
                } else if (++attempts < 40) {
                    handler.postDelayed(this, 500L)
                } else {
                    dialog.setMessage("Stato non confermato. Apri Tailscale e verifica il collegamento.")
                }
            }
        }
        handler.postDelayed(check, 500L)
    }

    private fun showUrmetLiveSetup() {
        if (nvrNetwork(configHost()) == null) {
            AlertDialog.Builder(this).setTitle("URMET 1")
                .setMessage("Collega il telefono al Wi-Fi di casa o alla VPN privata e riprova.")
                .setPositiveButton("OK", null).show()
            return
        }
        val fields = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }
        val host = field("IP locale NVR", saved("urmet_1_host").ifBlank { saved("nvr_ip", "192.168.1.8") })
        val port = field("Porta (554 o 80)", saved("urmet_test_port").ifBlank {
            saved("urmet_1_port").ifBlank { saved("nvr_port", "554") }
        }, InputType.TYPE_CLASS_NUMBER)
        val user = field("Utente NVR", saved("urmet_1_user").ifBlank { saved("nvr_user") })
        val password = field("Password del NVR (non salvata)", "",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD).apply {
            isSaveEnabled = false
            if (android.os.Build.VERSION.SDK_INT >= 26) importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
        }
        val path = field("Percorso RTSP", saved("urmet_test_path").ifBlank {
            saved("urmet_1_stream").ifBlank { "/ip01/1" }
        })
        fields.addView(Button(this).apply {
            text = "Diagnosi collegamento (senza password)"
            setOnClickListener {
                val address = host.text.toString().trim()
                if (!privateIpv4(address)) host.error = "Inserisci un IPv4 della rete privata"
                else showLocalDiagnostics(address)
            }
        })
        fields.addView(host)
        fields.addView(port)
        fields.addView(user)
        fields.addView(password)
        fields.addView(TextView(this).apply {
            text = "Percorso video (modello NVR o alternativa)"
            setPadding(0, dp(8), 0, 0)
        })
        val presets = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("Mantieni percorso", "Urmet NVR — /ip01/1", "Urmet NVR — /ip01/0",
                    "Alternativa — /live/0/SUB", "Alternativa — /ch01/1"))
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: AdapterView<*>?) {}
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    val options = listOf("", "/ip01/1", "/ip01/0", "/live/0/SUB", "/ch01/1")
                    if (position in 1..4) path.setText(options[position])
                }
            }
        }
        fields.addView(presets)
        fields.addView(path)
        val dialog = AlertDialog.Builder(this)
            .setTitle("Prova video URMET 1")
            .setMessage("Solo su Wi-Fi di casa o VPN privata. Usa un utente autorizzato alla visione. La password resta in memoria solo durante la prova. Il registratore non verrà modificato.")
            .setView(ScrollView(this).apply { addView(fields) })
            .setNegativeButton("Annulla", null)
            .setPositiveButton("Avvia prova", null)
            .create()
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        dialog.setOnDismissListener { password.text?.clear() }
        dialog.show()
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val address = host.text.toString().trim()
            val portNumber = port.text.toString().toIntOrNull()
            val username = user.text.toString().trim()
            val secret = password.text.toString()
            val stream = path.text.toString().trim()
            if (!privateIpv4(address)) { host.error = "Inserisci un IPv4 della rete privata"; return@setOnClickListener }
            if (portNumber == null || portNumber !in 1..65535) { port.error = "Porta non valida"; return@setOnClickListener }
            if (stream.isBlank() || !stream.startsWith("/") || stream.contains("://") ||
                stream.contains('@') || stream.any { it.isWhitespace() }) {
                path.error = "Inserisci solo il percorso, ad esempio /live/0/SUB"; return@setOnClickListener
            }
            if (username.isBlank() || secret.isEmpty()) {
                if (username.isBlank()) user.error = "Inserisci il nome utente"
                if (secret.isEmpty()) password.error = "Inserisci la password"
                return@setOnClickListener
            }
            if (nvrNetwork(address) == null) {
                Toast.makeText(this, "Collegati al Wi-Fi di casa o alla VPN privata", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            store("urmet_test_port", portNumber.toString())
            store("urmet_test_path", stream)
            store("urmet_1_host", address)
            store("urmet_1_user", username)
            val uri = Uri.parse("rtsp://" + address + ":" + portNumber + stream)
            dialog.dismiss()
            showUrmetLive(uri, username, secret)
        }
    }


    // Read-only checks of the recorder selected by the user. No credentials, port forwarding
    // or discovery of other devices. Bind the connections to the approved active network.
    private fun showLocalDiagnostics(host: String) {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = nvrNetwork(host)
        if (network == null) {
            Toast.makeText(this, "Collegati al Wi-Fi di casa o alla VPN privata", Toast.LENGTH_LONG).show()
            return
        }
        val connectionLabel = if (cm.getNetworkCapabilities(network)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true) "VPN privata" else "Wi-Fi"
        val report = TextView(this).apply {
            text = "Controllo in corso…\nAttendi qualche secondo."
            setPadding(dp(20), dp(12), dp(20), dp(12))
            setTextIsSelectable(true)
        }
        val d = AlertDialog.Builder(this).setTitle("Diagnosi URMET 1")
            .setView(ScrollView(this).apply { addView(report) })
            .setNegativeButton("Chiudi", null)
            .setPositiveButton("Copia risultato", null).create()
        d.show()
        val copy = d.getButton(AlertDialog.BUTTON_POSITIVE)
        copy.isEnabled = false
        copy.setOnClickListener {
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Diagnosi Urmet", report.text))
            Toast.makeText(this, "Risultato copiato", Toast.LENGTH_SHORT).show()
        }
        Thread {
            val lines = mutableListOf(connectionLabel + ": collegata", "NVR: " + host)
            lines.add("80 HTTP: " + probeLocal(network, host, 80, false))
            lines.add("80 RTSP: " + probeLocal(network, host, 80, true))
            lines.add("554 RTSP: " + probeLocal(network, host, 554, true))
            lines.add("9000 client: " + probeLocal(network, host, 9000, null))
            lines.add("Nessuna password trasmessa. Il registratore non è stato modificato.")
            runOnUiThread {
                if (d.isShowing && !isFinishing && !isDestroyed) {
                    report.text = lines.joinToString("\n\n")
                    copy.isEnabled = true
                }
            }
        }.start()
    }

    private fun probeLocal(network: Network, host: String, port: Int, rtsp: Boolean?): String {
        var connected = false
        try {
            network.socketFactory.createSocket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 1800)
                connected = true
                if (rtsp == null) return "TCP aperta"
                socket.soTimeout = 1800
                val request = if (rtsp) {
                    "DESCRIBE rtsp://" + host + ":" + port +
                        "/rtsp/streaming?channel=01&subtype=0 RTSP/1.0\r\nCSeq: 1\r\nAccept: application/sdp\r\nUser-Agent: AlbySecurity\r\n\r\n"
                } else {
                    "GET / HTTP/1.0\r\nHost: " + host + "\r\nConnection: close\r\n\r\n"
                }
                socket.getOutputStream().write(request.toByteArray(Charsets.US_ASCII))
                socket.getOutputStream().flush()
                val status = StringBuilder()
                val input = socket.getInputStream()
                repeat(160) {
                    val b = input.read()
                    if (b == -1 || b == 10) return parseDiagnosticStatus(status.toString())
                    if (b != 13) status.append(b.toChar())
                }
                return parseDiagnosticStatus(status.toString())
            }
        } catch (_: SocketTimeoutException) {
            return if (connected) "TCP aperta, nessuna risposta al protocollo" else "nessuna risposta (timeout)"
        } catch (_: ConnectException) {
            return "connessione rifiutata"
        } catch (_: Exception) {
            return if (connected) "TCP aperta, connessione interrotta" else "non raggiungibile"
        }
    }

    private fun parseDiagnosticStatus(raw: String): String {
        val match = Regex("^(RTSP|HTTP)/[0-9.]+ ([0-9]{3})").find(raw)
        if (match == null) return if (raw.isEmpty()) "TCP aperta, connessione chiusa" else "TCP aperta, risposta non riconosciuta"
        val protocol = match.groupValues[1]
        val code = match.groupValues[2]
        return protocol + " " + code + when (code) {
            "200" -> " — servizio risponde"
            "401" -> " — autenticazione richiesta"
            "403" -> " — accesso negato"
            "404" -> " — percorso non trovato"
            else -> ""
        }
    }

    @androidx.media3.common.util.UnstableApi
    private fun showUrmetLive(uri: Uri, username: String, password: String, position: Int = 1) {
        val network = uri.host?.let { nvrNetwork(it) }
        if (network == null) {
            Toast.makeText(this, "Collegati al Wi-Fi di casa o alla VPN privata", Toast.LENGTH_LONG).show()
            return
        }
        liveDialog?.dismiss()
        val dialog = Dialog(this, android.R.style.Theme_Material_NoActionBar_Fullscreen)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            fitsSystemWindows = true
        }
        val status = TextView(this).apply {
            text = "URMET " + position + " — Connessione in corso…"
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(dp(12), dp(12), dp(12), dp(8))
        }
        box.addView(status)
        val viewport = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            clipChildren = true
            clipToPadding = true
        }
        // TextureView instead of SurfaceView keeps the video transformable and clipped.
        val videoLayout = layoutInflater.inflate(R.layout.urmet_zoom_player, viewport, false) as PlayerView
        viewport.addView(videoLayout, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        val gestureLayer = View(this).apply {
            isClickable = true
            contentDescription = "Video Urmet. Allarga due dita per zoom, trascina per spostare l'immagine."
        }
        viewport.addView(gestureLayer, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        box.addView(viewport, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        val zoomLabel = TextView(this).apply {
            text = "1,0×"
            setTextColor(accent)
            gravity = Gravity.CENTER
            textSize = 13f
        }
        var zoom = 1f
        var panX = 0f
        var panY = 0f
        var aspect = 16f / 9f
        fun fitSize(): Pair<Float, Float> {
            val width = viewport.width.toFloat().coerceAtLeast(1f)
            val height = viewport.height.toFloat().coerceAtLeast(1f)
            val fitW = min(width, height * aspect)
            return Pair(fitW, fitW / aspect)
        }
        fun applyZoom() {
            if (viewport.width <= 0 || viewport.height <= 0) return
            val (fitW, fitH) = fitSize()
            val limitX = max(0f, (fitW * zoom - viewport.width) / 2f)
            val limitY = max(0f, (fitH * zoom - viewport.height) / 2f)
            panX = panX.coerceIn(-limitX, limitX)
            panY = panY.coerceIn(-limitY, limitY)
            videoLayout.pivotX = videoLayout.width / 2f
            videoLayout.pivotY = videoLayout.height / 2f
            videoLayout.scaleX = zoom
            videoLayout.scaleY = zoom
            videoLayout.translationX = panX
            videoLayout.translationY = panY
            zoomLabel.text = String.format(Locale.ITALY, "%.1f×", zoom)
        }
        fun zoomAt(newZoom: Float, focusX: Float, focusY: Float) {
            val next = newZoom.coerceIn(1f, 5f)
            val factor = next / zoom
            val x = focusX - viewport.width / 2f
            val y = focusY - viewport.height / 2f
            panX = x - (x - panX) * factor
            panY = y - (y - panY) * factor
            zoom = next
            applyZoom()
        }
        fun resetZoom() {
            zoom = 1f
            panX = 0f
            panY = 0f
            applyZoom()
        }
        val scaling = ScaleGestureDetector(this, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                zoomAt(zoom * detector.scaleFactor, detector.focusX, detector.focusY)
                return true
            }
        }).apply { setQuickScaleEnabled(false) }
        val gesture = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true
            override fun onScroll(e1: MotionEvent?, e2: MotionEvent, distanceX: Float, distanceY: Float): Boolean {
                if (zoom > 1f) {
                    panX -= distanceX
                    panY -= distanceY
                    applyZoom()
                }
                return true
            }
            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (zoom > 1f) resetZoom() else zoomAt(2f, e.x, e.y)
                return true
            }
        })
        var hadMultipleFingers = false
        gestureLayer.setOnTouchListener { v, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) hadMultipleFingers = false
            if (event.pointerCount > 1) hadMultipleFingers = true
            scaling.onTouchEvent(event)
            if (!hadMultipleFingers) gesture.onTouchEvent(event)
            else if (event.actionMasked == MotionEvent.ACTION_POINTER_DOWN) {
                val cancel = MotionEvent.obtain(event)
                cancel.action = MotionEvent.ACTION_CANCEL
                gesture.onTouchEvent(cancel)
                cancel.recycle()
            }
            if (event.actionMasked == MotionEvent.ACTION_UP && !hadMultipleFingers) v.performClick()
            true
        }
        viewport.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> applyZoom() }

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(4), dp(6), dp(4))
            setBackgroundColor(panel)
        }
        fun button(label: String, action: () -> Unit) {
            actions.addView(Button(this).apply {
                text = label
                textSize = 12f
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(0, dp(48), 1f))
        }
        button("Adatta") { resetZoom() }
        button("Riempi") {
            val (fitW, fitH) = fitSize()
            zoomAt(max(viewport.width / fitW, viewport.height / fitH), viewport.width / 2f, viewport.height / 2f)
        }
        actions.addView(zoomLabel, LinearLayout.LayoutParams(dp(54), dp(48)))
        button("Chiudi") { dialog.dismiss() }
        box.addView(actions)
        box.addView(TextView(this).apply {
            text = "Due dita per lo zoom • Trascina per spostare"
            textSize = 11f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(8))
        })
        dialog.setContentView(box)
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val handler = Handler(Looper.getMainLooper())
        var player: ExoPlayer? = null
        var active = true
        var outputReady = false

        fun releasePlayback() {
            handler.removeCallbacksAndMessages(null)
            val oldPlayer = player
            player = null
            videoLayout.player = null
            if (oldPlayer != null) runCatching { oldPlayer.release() }
        }
        fun fail(message: String) {
            if (!active) return
            status.text = message
            releasePlayback()
        }
        dialog.setOnDismissListener {
            active = false
            releasePlayback()
            if (liveDialog === dialog) liveDialog = null
        }
        liveDialog = dialog
        dialog.show()
        dialog.window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        try {
            val p = ExoPlayer.Builder(this).build()
            player = p
            videoLayout.player = p
            p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true).build()
            p.addListener(object : Player.Listener {
                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    if (videoSize.width > 0 && videoSize.height > 0) {
                        aspect = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio /
                            videoSize.height.toFloat()).coerceAtLeast(0.1f)
                        applyZoom()
                    }
                }
                override fun onRenderedFirstFrame() {
                    if (active && player === p) {
                        outputReady = true
                        status.text = "URMET " + position + " — Video collegato"
                    }
                }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (!active || player !== p) return
                    when (playbackState) {
                        Player.STATE_READY -> if (!outputReady) status.text = "URMET " + position + " — Attendo immagini…"
                        Player.STATE_ENDED -> fail("Flusso interrotto. Chiudi e riprova.")
                    }
                }
                override fun onPlayerError(error: PlaybackException) {
                    if (!active || player !== p) return
                    fail("Collegamento non riuscito (codice " + error.errorCode +
                        "). Verifica utente, password, porta e percorso.")
                }
            })
            // RTSP authentication is passed in memory only, escaped and never saved or displayed.
            val safeUri = uri.buildUpon().encodedAuthority(Uri.encode(username) + ":" +
                Uri.encode(password) + "@" + uri.encodedAuthority).build()
            val source = RtspMediaSource.Factory()
                .setSocketFactory(network.socketFactory)
                .setForceUseRtpTcp(true)
                .setTimeoutMs(10000L)
                .createMediaSource(MediaItem.fromUri(safeUri))
            p.setMediaSource(source)
            p.prepare()
            p.playWhenReady = true
            handler.postDelayed({
                if (!outputReady && player === p) fail("Nessuna immagine ricevuta. Chiudi e prova un'altra porta o percorso.")
            }, 20000L)
        } catch (_: Exception) {
            fail("Impossibile avviare il lettore video.")
        }
    }


    @androidx.media3.common.util.UnstableApi
    private fun showUrmetGrid() {
        val settings = configuredNvr() ?: return
        val network = nvrNetwork(settings.host) ?: return
        liveDialog?.dismiss()
        val d = Dialog(this)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(12), dp(10), dp(12))
            setBackgroundColor(bg)
        }
        box.addView(sectionTitle("TELECAMERE URMET", accent))
        val cells = mutableListOf<Triple<Int, PlayerView, TextView>>()
        for (row in 0..1) {
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (col in 0..1) {
                val i = row * 2 + col + 1
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(5), dp(5), dp(5), dp(5))
                    setBackgroundColor(panel)
                }
                card.addView(TextView(this).apply {
                    text = "URMET " + i + " • CH " + channelAt(i)
                    textSize = 13f
                    setTextColor(accent)
                    typeface = Typeface.DEFAULT_BOLD
                    setPadding(dp(2), dp(2), 0, dp(4))
                })
                val v = PlayerView(this).apply {
                    useController = false
                    setBackgroundColor(Color.BLACK)
                }
                val status = TextView(this).apply {
                    text = "Connessione…"
                    setTextColor(Color.LTGRAY)
                    textSize = 11f
                }
                val open = TextView(this).apply {
                    text = "Ingrandisci"
                    setTextColor(Color.WHITE)
                    textSize = 12f
                    gravity = Gravity.CENTER
                    minHeight = dp(32)
                    setOnClickListener {
                        d.dismiss()
                        showUrmetPosition(i)
                    }
                }
                card.addView(v, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(105)))
                card.addView(status)
                card.addView(open)
                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(dp(3), dp(3), dp(3), dp(3))
                }
                line.addView(card, lp)
                cells.add(Triple(i, v, status))
            }
            box.addView(line)
        }
        box.addView(TextView(this).apply {
            text = "Anteprime a bassa risoluzione. Ingrandisci per il video principale."
            textSize = 11f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(6), 0, 0)
        })
        box.addView(Button(this).apply {
            text = "Chiudi"
            setOnClickListener { d.dismiss() }
        })
        val players = mutableMapOf<Int, ExoPlayer>()
        val handler = Handler(Looper.getMainLooper())
        var active = true
        d.setContentView(ScrollView(this).apply { addView(box) })
        d.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        d.setOnDismissListener {
            active = false
            handler.removeCallbacksAndMessages(null)
            cells.forEach { (_, v, _) -> v.player = null }
            players.values.forEach { runCatching { it.release() } }
            players.clear()
            if (liveDialog === d) liveDialog = null
        }
        liveDialog = d
        d.show()
        d.window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT)
        d.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        cells.forEachIndexed { index, (position, view, status) ->
            // Stagger initial connections. Each player owns one independent secondary stream.
            handler.postDelayed({
                if (!active) return@postDelayed
                var ready = false
                fun fail(message: String) {
                    status.text = message
                    view.player = null
                    players.remove(position)?.let { runCatching { it.release() } }
                }
                try {
                    val p = ExoPlayer.Builder(this).build()
                    players[position] = p
                    view.player = p
                    p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true).build()
                    p.addListener(object : Player.Listener {
                        override fun onRenderedFirstFrame() {
                            if (active && players[position] === p) {
                                ready = true
                                status.text = "Live"
                            }
                        }
                        override fun onPlayerError(error: PlaybackException) {
                            if (active && players[position] === p) fail("Anteprima non disponibile")
                        }
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            if (active && players[position] === p && playbackState == Player.STATE_ENDED)
                                fail("Flusso interrotto")
                        }
                    })
                    val uri = channelUri(settings, channelAt(position), 1)
                    val privateUri = uri.buildUpon().encodedAuthority(Uri.encode(settings.user) + ":" +
                        Uri.encode(settings.password) + "@" + uri.encodedAuthority).build()
                    val source = RtspMediaSource.Factory().setSocketFactory(network.socketFactory).setForceUseRtpTcp(true)
                        .setTimeoutMs(10000L).createMediaSource(MediaItem.fromUri(privateUri))
                    p.setMediaSource(source)
                    p.prepare()
                    p.playWhenReady = true
                    handler.postDelayed({
                        if (active && !ready && players[position] === p) fail("Nessuna immagine")
                    }, 20000L)
                } catch (_: Exception) {
                    if (active) fail("Anteprima non disponibile")
                }
            }, index * 250L)
        }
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
