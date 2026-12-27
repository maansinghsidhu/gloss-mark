# Privacy Policy — GlossMark

**Data di Entrata in Vigore:** 27 dicembre 2026  
**Sviluppatore / Titolare del Trattamento:** Northfield Software LTD (Maani Singh)  
**Indirizzo:** 89 Queens Head Road, Birmingham, Regno Unito  
**Contatto Supporto e Privacy:** `maanindersinghsidhu@gmail.com` | `+447821354276`  
**URL Informativa Ospitata:** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#gloss-mark

## 1. Architettura Garage Local-First
GlossMark è progettata per funzionare al 100% offline all'interno di baie di detailing e furgoni mobili. Le ispezioni dei veicoli, le letture del micrometro dello spessore vernice a 16 zone, i pin dei difetti registrati, le tariffe orarie dell'officina, i margini SKU dei trattamenti ceramici e le firme dei clienti sono memorizzati localmente sul dispositivo in un database SQLite cifrato privato dell'app (Room) e nelle preferenze Jetpack DataStore. Non richiediamo la registrazione di account, non incorporiamo SDK pubblicitari e non eseguiamo tracciamenti comportamentali.

## 2. Sincronizzazione Cloud e Autenticazione Facoltative
Se scegli volontariamente di accedere tramite Google Credential Manager nella schermata Impostazioni Studio:
- L'autenticazione viene elaborata tramite Google Identity Services e autenticazione Firebase isolata per tenant (`gloss-mark-83way`).
- Le ispezioni dell'officina e le impostazioni delle tariffe dello studio sono sincronizzate rigorosamente sotto il tuo namespace utente autenticato (`/users/{uid}/...`) nel nostro database Cloud Firestore denominato (`gloss-mark`), protetto da rigorose regole di sicurezza Firestore bloccate per tenant.
- Puoi disconnetterti in qualsiasi momento o interrompere immediatamente la sincronizzazione mantenendo la piena funzionalità locale offline.

## 3. Foto, Fotocamera e Analisi Difetti con IA
- **Torcia Cerca-Swirl CameraX:** L'autorizzazione per la fotocamera viene richiesta solo se apri la fotocamera opzionale con torcia per l'ispezione per acquisire una foto durante l'ispezione all'interno della memoria cache privata dell'app (`FileProvider`).
- **Selettore Foto di Sistema:** Quando selezioni foto di ispezione esistenti, GlossMark utilizza il selettore di foto di Android che tutela la privacy (`PickMultipleVisualMedia`) e non richiede mai autorizzazioni estese per la galleria (`READ_MEDIA_IMAGES`).
- **Analizzatore Difetti Gemini 2.5 Flash:** Solo le massimo 4 foto dei pannelli che invii esplicitamente quando premi **Analizza Pannello e Stima Fase** vengono trasmesse in modo sicuro a Firebase AI Logic (`gemini-2.5-flash`) per generare tag di difetti JSON strutturati, stime della fase di correzione e note di cura per il cliente. Quando è offline, GlossMark utilizza invece il suo stimatore deterministico on-device.

## 4. Pagamenti e Google Play Billing
Gli abbonamenti Pro facoltativi (`glossmark_pro_monthly`, `glossmark_pro_yearly`) e gli sblocchi a vita (`glossmark_pro_lifetime`) sono gestiti esclusivamente da Google Play Billing Library v8. Northfield Software LTD non riceve né memorizza mai i dettagli della tua carta di credito o dello strumento di pagamento.

## 5. Esportazioni e Controllo dei Dati
I rapporti di ispezione CSV, i preventivi in testo semplice, i backup JSON e i certificati PDF personalizzati vengono generati localmente sul dispositivo e condivisi solo quando avvii il foglio di condivisione di sistema Android o Storage Access Framework (`CreateDocument`). Gli output CSV applicano l'escaping per l'iniezione di formule RFC-4180 (`=`, `+`, `-`, `@`) per proteggere i fogli di calcolo.

## 6. Privacy dei Minori e Contatti
GlossMark è uno strumento commerciale B2B di car detailing non rivolto a minori di 13 anni. Per richieste di cancellazione dei dati o domande sulla privacy, invia un'e-mail a `maanindersinghsidhu@gmail.com`.
