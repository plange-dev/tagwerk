# Tagwerk – Roadmap

Was fertig ist, was als Nächstes kommt und was geplant ist – für die **Tagwerk-App** und den **[Tagwerk Server](https://github.com/plange-dev/tagwerk-server)**.
Feste Termine gibt es nicht; die Reihenfolge der Etappen ist die geplante Reihenfolge.

**Legende:** ✅ fertig · 🧪 in der Nightly-Testversion · 🔜 als Nächstes · 📋 geplant

---

## ✅ Fertig

### App
- ✅ Monat, Woche, Tag und Liste · Suche · Feiertage · wiederkehrende Termine
- ✅ Schnell eintragen in normaler Sprache („Freitag 15 Uhr Zahnarzt“)
- ✅ Adresse antippen → Navigation in Google Maps · Adresse aus den Kontakten einfügen
- ✅ Synchronisation mit Handy-Konten (Google & Co.) und **CalDAV** (Nextcloud, Tagwerk Server, mailbox.org …)
- ✅ Benachrichtigungen mit mehreren Erinnerungen, Tagesübersicht, Startbildschirm-Widget
- ✅ Fahrzeit-Erinnerung – berechnet die Fahrzeit und erinnert rechtzeitig (auf 15 Min. gerundet)
- ✅ Import (.ics, Google-Export) und Export
- ✅ **Aufgaben** (To-dos) mit Fälligkeit und Erinnerung, synchronisiert per CalDAV
- ✅ Farbdesigns: hell, dunkel, 7 Farbschemata, eigene Akzentfarbe
- ✅ Kalender im CalDAV-Konto anlegen, umbenennen, umfärben, löschen
- ✅ QR-Code vom Tagwerk Server scannen und verbinden
- ✅ Updates direkt in der App (Release und Nightly)
- ✅ **Kalender abonnieren** (ICS-/webcal-Link) – Schulferien, Müllabfuhr, Vereine; aktualisiert sich selbst
- ✅ **Geburtstage** aus Handy-Kontakten und CardDAV-Adressbüchern, mit Alter und Erinnerung
- ✅ **Jahresansicht** und Kalenderwochen in allen Ansichten
- ✅ **„Später erinnern“** – „In 10 Min. nochmal“, „In 1 Std.“ und bei Aufgaben „Erledigt“ in der Benachrichtigung
- ✅ **Notizen** in Markdown mit Checklisten – Sync mit dem Notizen-Ordner im Tagwerk Server (wird automatisch erkannt) oder einem WebDAV-Ordner wie Nextcloud „Notes“
- ✅ **Termine ziehen** – lange drücken und verschieben, unten am Termin die Dauer ziehen; im Monat auf einen anderen Tag ziehen
- ✅ **Videokonferenz-Links** – Teams, Zoom, Meet, Webex, Jitsi, Nextcloud Talk u. a. erkennen → Knopf „Beitreten“
- ✅ **Wetter** – Vorhersage im Kopf jedes Tages, bei Terminen mit Ort das Wetter zur Uhrzeit dort (Open-Meteo, ohne Konto)
- ✅ **Zeitzonen** – Beginn und Ende in eigener Zeitzone, z. B. Abflug Frankfurt → Landung New York; auch per CalDAV
- ✅ **Vom System als vollständige Kalender-App erkannt** – auch per APK installiert: Uhr/Widgets öffnen Tagwerk, „Zum Kalender hinzufügen“ aus Mail und Browser, Termine anzeigen, .ics-Dateien öffnen und teilen, webcal-Abos
- ✅ **Als Standard-Kalender festlegen** – Optionen → „Als Standard-Kalender festlegen“ zeigt, welche App gerade Standard ist, und führt durch das Umstellen
- ✅ **Kurzbefehle am App-Symbol** – Neuer Termin, Neue Aufgabe, Neue Notiz, Heute
- ✅ **Updates wie aus dem Store** – Tagwerk installiert seine Updates selbst, ab Android 12 ohne Rückfrage
- ✅ **Geteilte Kalender** – der Admin legt z. B. einen Familienkalender, eine Aufgabenliste oder ein Adressbuch für mehrere Benutzer an; je Benutzer „nur lesen“ oder „lesen und schreiben“ · Server v0.4.2
- ✅ **Raspberry-Pi-Image** – `tagwerk-server-pi-….img.xz` mit dem Raspberry Pi Imager auf die SD-Karte schreiben, einstecken, fertig; Einrichtungscode steht in `TAGWERK-SERVER.txt` auf der Karte · Server v0.4.2
- ✅ **Kontakte** – eigener Bereich in der App: Adressbücher per CardDAV ansehen, anlegen, bearbeiten; anrufen, Mail, Route, Termin mit Adresse · Release 1.0.36
- 🧪 **Kontakte importieren** – aus einer Datei (vCard/.vcf, CSV von Google oder Outlook), von den Konten auf dem Handy (z. B. Google) oder aus einem Online-Konto per CardDAV (iCloud, Nextcloud, mailbox.org, Posteo, GMX, WEB.DE); Doppelte werden erkannt · in Nightly

### Tagwerk Server
- ✅ Kalender, Aufgaben und Kontakte selbst hosten (CalDAV/CardDAV)
- ✅ Einrichtung im Browser: Benutzer, Passwörter, eigene Kalender verwalten, QR-Code
- ✅ Installation als **Proxmox-LXC** (Menü wie die Community-Scripts, Debian oder Ubuntu LTS)
- ✅ Docker-Image (amd64 + arm64) · Installation auf Debian/Raspberry Pi OS mit einem Befehl
- ✅ Zwei Kanäle: Stabil und Nightly, Update mit einem Befehl

---

## 🔜 Etappe 5 – Zusammenarbeit & Extras · als Nächstes
- 📋 **Einladungen** – Personen einladen, Zu- und Absage per E-Mail
- 📋 **Freie Zeit finden** – Vorschlag, wann alle Beteiligten Zeit haben
- 📋 **Auswertung** – Zeit pro Kalender, z. B. Arbeit oder Sport
- 📋 **Wear OS** – die nächsten Termine auf der Uhr

---

Ideen und Wünsche? Gern als [Issue](https://github.com/plange-dev/tagwerk/issues) einreichen.
