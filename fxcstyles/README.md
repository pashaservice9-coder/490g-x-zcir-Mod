# 490g x zcir

Fabric-Client-Mod für **Minecraft 1.21.11**. Menü mit **Taste O**.

| Tab | Funktion |
|---|---|
| **Styles** | 34 Kategorien (Schwert, Totem, Endkristall, Respawn-Anker …). Pro Kategorie wählst du, aus welchem Pack die Textur kommt. Identische Varianten aus mehreren Packs werden zusammengefasst („in 2 Packs“). Eigene Modelle und Texturen, auf die ein Pack-Modell verweist, werden automatisch mitgenommen. |
| **Presets** | Setups speichern/laden, als Code (`FXC1:…`) kopieren und einfügen. |
| **Extras** | Kill-Animation (Kurzwahl), Totem-Pop (Form, Farbe, Größe), Item in der Hand (Größe, Position). |
| **Kills** | 9 Kill-Animationen mit Live-Vorschau, bis zu 2 gleichzeitig, Reichweite einstellbar, „Im Spiel testen“. |
| **Sounds** | 9 Sound-Gruppen stummschalten (Explosionen, Totem, Schläge, Streitkolben, Windkugel …). |
| **Design** | 3 Themes + eigenes Theme mit 2-Farben-Verlauf, Farbwähler, Transparenz. |

Alles läuft nur auf dem Client: Es werden keine Pakete an den Server geschickt, nichts wird aus dem Internet geladen.

---

## Die .jar bauen

### Variante A – über GitHub, ohne etwas zu installieren
1. Neues (privates) Repository auf GitHub anlegen und den Inhalt dieses Ordners hochladen.
2. Der Workflow unter `.github/workflows/build.yml` startet automatisch.
3. Unter **Actions → letzter Lauf → Artifacts → `fxcstyles-jar`** die Datei herunterladen.
4. `fxcstyles-1.0.0.jar` zusammen mit der **Fabric API** (Version für 1.21.11) in `.minecraft/mods/` legen.

### Variante B – lokal auf dem PC
1. JDK installieren: **Temurin 25** (https://adoptium.net) ist am sichersten, weil der offizielle Fabric-Build damit läuft. JDK 21 reicht möglicherweise auch.
2. Im Projektordner: `gradlew.bat build` (Windows) bzw. `./gradlew build` (macOS/Linux).
3. Fertige Datei: `build/libs/fxcstyles-1.0.0.jar`

Der erste Build lädt Minecraft und die Mappings herunter. Das dauert ein paar Minuten.

---

## FXC-Packs mitliefern
`.zip`-Packs in `src/main/resources/assets/fxcstyles/bundled_packs/` legen und neu bauen. Sie erscheinen im Menü mit dem Badge **FXC** und funktionieren bei jedem, der die Mod hat.
**Nur Packs verwenden, für die der Ersteller zugestimmt hat.**

Externe Packs: einfach in `.minecraft/resourcepacks/` legen und im Menü auf „Neu scannen“ klicken. Sie müssen dafür **nicht** aktiviert sein.

## So funktioniert's technisch
- Die Mod erzeugt das Pack `config/fxcstyles/generated_pack/` und hängt es immer **ganz oben** in den Pack-Stapel.
- „Übernehmen“ schreibt die Auswahl hinein und lädt die Texturen neu.
- Einstellungen: `config/fxcstyles.json`, Presets: `config/fxcstyles/presets/`.
- Kategorien und Dateipfade stehen in `src/main/resources/assets/fxcstyles/categories.json`. Neue Kategorien lassen sich dort ohne Code-Änderung ergänzen.

---

## Stand der Prüfung – bitte lesen
Der Code wurde **nicht** gegen das echte Minecraft kompiliert, weil Maven und Mojang in der Bauumgebung gesperrt waren. Geprüft wurde Folgendes:
- Alle Minecraft- und Fabric-Signaturen wurden gegen **Fabric API 0.141.6+1.21.11** (Quellcode), **mappings.dev (1.21.11)** und den **NeoForge-Migrationsleitfaden 1.21.11** abgeglichen. Dazu gehören zum Beispiel `Identifier` statt `ResourceLocation`, `SoundInstance#getIdentifier`, die neuen Eingabe-Events und `renderArmWithItem`.
- Der Mod-Code kompiliert fehlerfrei gegen Platzhalter-Klassen mit genau diesen Signaturen.
- Scanner, Duplikat-Erkennung, Abhängigkeiten, Pack-Writer, Presets und Share-Code wurden mit Test-Packs ausgeführt.

**Falls der Build trotzdem einen Fehler meldet:** die Fehlermeldung schicken, das ist dann meist eine einzelne Zeile.

Die Mixins laufen mit `require = 0`. Passt eine Stelle in Minecraft nicht, wird nur diese Funktion still deaktiviert und das Spiel stürzt nicht ab. Betroffen sind:
- Totem-Pop (eigene Formen)
- Sound-Filter
- Item-in-der-Hand
- das virtuelle Pack

## Bewusste Abweichungen vom Video
- **Schrift:** Minecraft-Schrift statt der glatten Sans-Schrift aus dem Video. Eine eigene TTF-Schrift wäre möglich, die Schriftdatei müsste aber mitgeliefert werden.
- **Vorschau rechts:** Das Item dreht sich als „Pseudo-3D“ (Spiegel-Drehung), nicht als echtes 3D-Modell.
- **Kill-Vorschauen:** gezeichnete 2D-Mini-Animationen. Im Spiel sind es echte Partikel und Blitze.
- **Totem-Pop:** Farbe und Größe wirken nur bei eigenen Formen (Herzen, Sterne, Ringe, Spirale). „Standard“ zeigt die Vanilla-Partikel.
- **OptiFine-CIT** (`optifine/cit`) wird nicht ausgewertet, nur normale Texturen und Modelle.
- **Kill-Erkennung:** Ein Kill zählt, wenn ein Ziel stirbt, das du in den letzten 3 Sekunden getroffen hast.

## Server-Hinweis
Kill-Effekte, Texturen und das Design sieht nur der Spieler selbst. Einige PvP-Server verbieten trotzdem Sound-Mods oder eine geänderte Item-Position. Vorher die Regeln des Servers prüfen.

Fully made by Flex1on x Claude
