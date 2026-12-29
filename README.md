# ALBY SECURITY — progetto Android iniziale

Versione 0.1.0: base nativa Android con schermata principale, 4 riquadri Urmet, 3 riquadri Noorio e impostazioni IP/porta del registratore.

## Stato
Questa è una prima interfaccia funzionante, **non ancora un'applicazione di videosorveglianza completa**: non visualizza ancora flussi video e non effettua connessioni alle telecamere. Gli indirizzi RTSP effettivi e l'integrazione Noorio devono essere verificati prima di aggiungere il video live.

## Aprire il progetto
1. Installa Android Studio su un computer.
2. Estrai lo ZIP.
3. In Android Studio scegli **Open** e seleziona la cartella `AlbySecurity`.
4. Attendi la sincronizzazione Gradle.
5. Collega il telefono Android con debug USB attivo oppure usa un emulatore.
6. Premi Run per installare la prima versione di prova.

Per creare un APK: **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

## Configurazione iniziale
- Registratore: `192.168.1.8`
- Porta indicata dall'utente per RTSP: `80`
- Canali Urmet: 1–4
- Noorio: 3 dispositivi B200-SE, integrazione da verificare

Non condividere password, QR di associazione o token in chat. La gestione sicura delle credenziali e l'accesso remoto protetto saranno implementati solo dopo la verifica dei flussi.

## Compilazione APK da smartphone (GitHub Actions)
1. Crea/accedi a un account GitHub.
2. Crea un repository nuovo e carica il contenuto di questa cartella (inclusa la cartella nascosta `.github/workflows`).
3. Apri la scheda Actions del repository.
4. Se richiesto, abilita GitHub Actions.
5. Seleziona "Build ALBY SECURITY APK" e premi "Run workflow".
6. Quando il workflow termina con esito verde, apri la sua esecuzione e scarica l'artifact `ALBY-SECURITY-debug-apk`.
7. Estrai lo ZIP dell'artifact e installa `app-debug.apk` sul telefono.

Nota: il progetto è una prima interfaccia dimostrativa, senza streaming video collegato.
