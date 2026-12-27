# Datenschutzrichtlinie — GlossMark

**Gültig ab:** 27. Dezember 2026  
**Entwickler / Verantwortlicher:** Northfield Software LTD (Maani Singh)  
**Adresse:** 89 Queens Head Road, Birmingham, Großbritannien  
**Support- & Datenschutz-Kontakt:** `maanindersinghsidhu@gmail.com` | `+447821354276`  
**Gehostete Richtlinien-URL:** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#gloss-mark

## 1. Lokale Werkstatt-Architektur
GlossMark wurde entwickelt, um in Aufbereitungsboxen und mobilen Transportern zu 100% offline zu arbeiten. Fahrzeugrundgänge, 16-Zonen-Lackschichtdickenmessungen, Defektmarkierungen, Werkstatt-Stundensätze, Keramik-SKU-Margen und Kundenunterschriften werden lokal auf Ihrem Gerät in einer verschlüsselten app-eigenen SQLite-Datenbank (Room) und Jetpack DataStore-Präferenzen gespeichert. Wir verlangen keine Kontoregistrierung, binden keine Werbe-SDKs ein und führen kein Verhaltens-Tracking durch.

## 2. Optionale Cloud-Synchronisierung & Authentifizierung
Wenn Sie sich freiwillig dafür entscheiden, sich über den Google Credential Manager im Studio-Einstellungsbildschirm anzumelden:
- Die Authentifizierung wird über Google Identity Services und mandantenisolierte Firebase-Authentifizierung (`gloss-mark-83way`) abgewickelt.
- Ihre Werkstattrundgänge und Studio-Tarifeinstellungen werden strikt unter Ihrem authentifizierten Benutzernamenraum (`/users/{uid}/...`) in unserer benannten Cloud Firestore-Datenbank (`gloss-mark`) synchronisiert, geschützt durch strenge mandantengesperrte Firestore-Sicherheitsregeln.
- Sie können sich jederzeit abmelden oder die Synchronisierung sofort stoppen, während die volle lokale Offline-Funktionalität erhalten bleibt.

## 3. Fotos, Kamera & KI-Defektanalyse
- **CameraX Swirl-Finder Taschenlampe:** Die Kameraerlaubnis wird nur angefordert, wenn Sie die optionale Taschenlampen-Inspektionskamera öffnen, um ein Rundgangfoto im app-privaten Cache-Speicher (`FileProvider`) aufzunehmen.
- **System-Fotoauswahl:** Bei der Auswahl vorhandener Rundgangfotos verwendet GlossMark die datenschutzfreundliche Fotoauswahl von Android (`PickMultipleVisualMedia`) und fordert niemals umfassende Galerierspeicherberechtigungen (`READ_MEDIA_IMAGES`) an.
- **Gemini 2.5 Flash Defekt-Analysator:** Nur die bis zu 4 Bereichsfotos, die Sie beim Tippen auf **Bereich analysieren & Stufe schätzen** ausdrücklich übermitteln, werden sicher an Firebase AI Logic (`gemini-2.5-flash`) übertragen, um strukturierte JSON-Defekt-Tags, Korrekturstufenschätzungen und Kundenpflegehinweise zu generieren. Im Offline-Modus verwendet GlossMark stattdessen den deterministischen Schätzer auf dem Gerät.

## 4. Zahlungen & Google Play Billing
Optionale Pro-Abonnements (`glossmark_pro_monthly`, `glossmark_pro_yearly`) und lebenslange Freischaltungen (`glossmark_pro_lifetime`) werden ausschließlich über die Google Play Billing Library v8 abgewickelt. Northfield Software LTD erhält oder speichert niemals Ihre Kreditkarten- oder Zahlungsinstrumentdaten.

## 5. Exporte & Datenkontrolle
CSV-Inspektionsberichte, Textangebote, JSON-Backups und gebrandete PDF-Zertifikate werden lokal auf Ihrem Gerät generiert und nur dann geteilt, wenn Sie das Android-System-Teilen-Sheet oder das Storage Access Framework (`CreateDocument`) starten. CSV-Ausgaben wenden RFC-4180 Formelinjektions-Escaping (`=`, `+`, `-`, `@`) an, um Tabellenkalkulationen zu schützen.

## 6. Privatsphäre von Kindern & Kontakt
GlossMark ist ein kommerzielles B2B-Auto-Aufbereitungswerkzeug, das sich nicht an Kinder unter 13 Jahren richtet. Für Datenlöschungsanfragen oder Datenschutzfragen senden Sie eine E-Mail an `maanindersinghsidhu@gmail.com`.
