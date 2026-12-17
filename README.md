# Herdfeuer

**Koop-Survival-Mod für Minecraft Java Edition 1.21.1 (Fabric).**
Ein Herdfeuer schützt eine Basis, heilt Spieler in der Nähe und verbindet sich mit anderen Herdfeuern zu einem gemeinsamen Netzwerk. Der Aschengeist ist die Gegenkraft: Er jagt Spieler und brennt unbeaufsichtigte Herdfeuer nieder.

- Mod-ID: `herdfeuer`
- Version: `1.0.0`
- Fertige Jar: **`build/libs/herdfeuer-1.0.0.jar`** (im Repo zusätzlich unter `releases/`)
- Download: [GitHub Release v1.0.0](https://github.com/BonnyDerCoole/herdfeuer/releases/tag/v1.0.0)
- Sprache: Deutsch (`de_de`) und Englisch (`en_us`)

---

## 1. Was die Mod macht

### Ressourcen und Blöcke

| Inhalt | Verhalten |
|---|---|
| **Glutkristall-Erz** | Generiert in der Oberwelt zwischen **Y = -50 und Y = -1** in allen Oberwelt-Biomen (4 Erzadern pro Chunk, Größe 6). Benötigt eine **Eisen-Spitzhacke** oder besser. Droppt 1–2 **Glutkristalle** (mit Fortune mehr). Leuchtet schwach (Lichtstufe 7). |
| **Glutkristall** | Rohstoff aus dem Erz. Wird zu Glutkernen verarbeitet. |
| **Glutkern** | Entzündet Herdfeuer, wird für Wegsteine und das Glutamulett gebraucht und vom Aschengeist gedroppt. |
| **Glutstein** | Leuchtender Baustein (Lichtstufe 10). **Brennstoff:** brennt 1600 Ticks = 8 Ofen-Items. Benötigt Eisen-Spitzhacke. |
| **Glutglas** | Leuchtender Glasblock (Lichtstufe 15), halbtransparent. |
| **Wegstein** | Kleiner leuchtender Obelisk (Lichtstufe 7). Verbindet Herdfeuer als Relais über größere Entfernungen und öffnet beim Rechtsklick das Netzwerk-Panel. |
| **Herdfeuer** | Der zentrale Block mit Block-Entity. Details siehe unten. |

### Herdfeuer

- **Entzünden:** Herdfeuer platzieren und mit einem **Glutkern in der Haupthand** rechtsklicken. Ein Glutkern wird verbraucht (nicht im Kreativmodus).
- **Brenndauer:** Standard **600 Sekunden (10 Minuten)**. Die Restzeit wird im Panel und in `/herdfeuer list` angezeigt; über dem Feuer steigen Flammen und Rauch auf, es leuchtet mit Lichtstufe 15 und knistert (Vanilla-Sound).
- **Schutzzone:** Im Radius von **16 Blöcken** erhalten Spieler kontinuierlich **Regeneration I**. Natürliche Gegner-Spawns und Spawner-Spawns (Kategorie Monster) werden in diesem Radius verhindert. Spawn-Eier, Befehle und Zucht sind nicht betroffen.
- **Löschen:** **Schleichen + Rechtsklick** löscht das Feuer. Mit 50 % Wahrscheinlichkeit bleibt der Glutkern erhalten und wird zurückgegeben, sonst zerfällt er.
- **Angriff:** Der Aschengeist reduziert die **Glutkraft** (Integrität, Standard 100). Bei 0 erlischt das Feuer und der Glutkern ist verloren. Über Angriffe wird im Chat gewarnt (standardmäßig höchstens alle 10 Sekunden pro Feuer).
- **Abreißen/Abbrennen:** Abbrechen, Abbrennen und Zerstören durch Mobs werden allen Spielern im Chat gemeldet. Ein abgebranntes oder zerstörtes Feuer bleibt als erloschener Eintrag im Netzwerk sichtbar, bis der Block abgebaut wird.
- **Panel öffnen:** Rechtsklick auf ein brennendes Herdfeuer (ohne Glutkern in der Haupthand), auf einen Wegstein oder Benutzen des Glutamuletts.
- **Block-Entity-Sync:** Besitzer, Entzündungszeit, Brennende, Integrität usw. liegen in der Block-Entity, werden in NBT gespeichert und über `toUpdatePacket`/`toInitialChunkDataNbt` plus `updateListeners` an Clients übertragen. Der Server bleibt die einzige Quelle der Wahrheit.

### Netzwerk

- **Direkte Verbindung:** Zwei brennende Herdfeuer im selben Dimensionsraum sind verbunden, wenn ihr Abstand **≤ 32 Blöcke** ist.
- **Über Wegsteine:** Ein Wegstein verbindet Herdfeuer und andere Wegsteine im Umkreis von **≤ 24 Blöcken**. Wegsteine können als Kette wirken (Feuer → Wegstein → Wegstein → Feuer). Nur brennende Feuer sind Teil eines Netzes; erloschene Feuer und Wegsteine allein bilden kein Netz.
- **Netzwerk-Panel (GUI):** Zeigt alle Feuer auf dem Server mit:
  - Besitzer, Status (brennt/erloschen), Dimension und Koordinaten,
  - „brennt seit“ und Restzeit (laufen im GUI lokal weiter, Basis ist die Empfangszeit, daher kein Problem mit unterschiedlichen Uhren),
  - Glutkraft in Prozent,
  - Netzwerkgröße (Anzahl Feuer und Wegsteine im selben Netz),
  - Liste der Wegsteine.
  - Blättern (5 Einträge pro Seite), Aktualisieren, Schließen und **Teleport**-Knopf pro brennendem Feuer.
- **Teleport-Bedingung:** Nur wenn man **selbst an ein brennendes Herdfeuer** (innerhalb von 16 Blöcken) steht **oder ein Glutamulett hält**. Der Teleport geht auch zu Feuern anderer Spieler und in andere Dimensionen.
- **Cooldown:** **60 Sekunden pro Spieler**, wird in den Weltdaten gespeichert und übersteht einen Server-Neustart. Die Prüfung findet immer auf dem Server statt.
- **Zielort:** Der Server sucht einen freien Platz neben dem Feuer (zwei Luftblöcke, fester Boden) und teleportiert dorthin, nicht in den Block hinein.
- **Chat-Meldungen:** Entzünden, manuelles Löschen, Abbrennen, Zerstören/Abbauen und Angreifen werden an alle Spieler gesendet (deutsch/englisch). Nur das Feuer bleibt im Netzwerk, bis es abgebaut wird.

### Aschengeist

- Eigener feindlicher Mob mit **eigenem Box-Modell** (Kopf, Körper, Schweif, sechs schwebende Aschenruten) und **eigener 64×64-Textur**; kein Vanilla-Modell wiederverwendet. Das Modell ist emissiv (leuchtet im Dunkeln) und der Mob steht dauerhaft in Flammen (feuerimmun).
- **Werte:** 30 HP, Angriffsschaden 4,0 (aus Config), Geschwindigkeit 0,27, Rüstung 2, Sichtweite 24 Blöcke.
- **Spawn:** Natürlich in der Oberwelt als Teil der Monster-Population (Gewicht 20, 1–2 pro Gruppe), wenn es dunkel genug ist (Lichtstufe ≤ 7) und der Spawn nicht in der Schutzzone eines brennenden Herdfeuers liegt. Damit erscheint er nachts an der Oberfläche und in dunklen Höhlen.
- **KI:** Zielsuche nach Spielern (aktive Verfolgung, Rache bei Angriff), Nahkampf; hat er kein Spielerziel, sucht er im Umkreis von 24 Blöcken ein brennendes Herdfeuer, läuft hin und schlägt alle 30 Ticks darauf ein. Der Feuerschaden entspricht dem Doppelten des Mob-Schadens.
- **Loot:** 1–2 Glutkerne und 0–1 Glutkristall (Loot-Tabelle). Spendet Erfahrung wie ein Monster.
- **Sounds:** Vanilla-Blaze-Sounds (Ambient, Treffer, Tod).
- **Spawn-Ei:** `Aschengeist-Spawn-Ei` ist im Kreativ-Tab enthalten.

### Glutamulett

- Rechtsklick öffnet das Netzwerk-Panel – auch aus der Ferne.
- Solange es in Haupt- oder Nebenhand gehalten wird, erlaubt es Teleports ohne Nähe zu einem Feuer.
- **Schild:** Blockiert einen eingehenden Schaden (außer Void/`generic_kill`, nicht im Kreativ-/Zuschauermodus) und geht danach für **30 Sekunden** auf Abklingen. Das Symbol im Hotbar kann je nach Client/Situation erst nach Synchronisation sichtbar sein; die Sperre gilt serverseitig.
- Rezept siehe unten.

### Fortschritte

| Fortschritt | Bedingung | Icon |
|---|---|---|
| **Erstes Feuer** | Erstes Herdfeuer mit einem Glutkern entzünden | Glutkern |
| **Netz der Wärme** | Zwei brennende Herdfeuer direkt oder über Wegsteine verbinden (der Besitzer eines Feuers im Netz erhält ihn) | Wegstein |
| **Aschenjäger** | Einen Aschengeist töten | Glutkern |

Die Fortschritte werden serverseitig über den jeweiligen Spieler-Fortschritts-Tracker vergeben.

---

## 2. Rezepte

Alle Rezepte sind Datapack-Rezepte unter `data/herdfeuer/recipe/`.

| Ergebnis | Rezept |
|---|---|
| **Glutkern** | Shapeless: 2× Glutkristall + 1× Kohle **oder** Holzkohle (`#minecraft:coals`) |
| **Glutkern** | Ofen: 1× Glutkristall → 1× Glutkern (0,5 XP, 10 s); Blastofen: 5 s |
| **Glutstein** (2×) | 2×2 Feld aus 4× Glutkristall |
| **Glutglas** (4×) | Kreuz: 4× Glutkristall oben/unten/links/rechts, in der Mitte 1× Glas |
| **Wegstein** (2×) | Kreuz: 4× Steinziegel oben/unten/links/rechts, in der Mitte 1× Glutkern |
| **Glutamulett** (1×) | Oben Mitte Goldbarren, Mitte links/rechts Goldbarren, Mitte Glutkern, unten Mitte Faden |

Glutstein ist zusätzlich **Brennstoff** (1600 Ticks pro Block).

---

## 3. Befehle

| Befehl | Rechte | Funktion |
|---|---|---|
| `/herdfeuer list` | alle | Listet alle registrierten Feuer mit Status, Besitzer, Dimension, Koordinaten, „brennt seit“, Restzeit, Glutkraft und Netzgröße sowie alle Wegsteine. |
| `/herdfeuer info` | alle | Zeigt die aktuelle Konfiguration, Anzahl brennender/gesamter Feuer und Wegsteine; als Spieler zusätzlich: am Feuer?, Amulett?, Teleport-Cooldown. |
| `/herdfeuer reload` | OP-Level 2 | Lädt `config/herdfeuer.json` neu (ohne Serverneustart). |

---

## 4. Konfiguration

Die Datei wird beim ersten Serverstart erzeugt unter **`config/herdfeuer.json`** (im Entwicklungs-Run: `run/config/herdfeuer.json`). Ungültiges JSON wird durch Standardwerte ersetzt; zu große/kleine Werte werden beim Laden begrenzt.

| Feld | Standard | Bedeutung |
|---|---|---|
| `burnDurationSeconds` | `600` | Brenndauer eines neu entzündeten Feuers in Sekunden (10–86400) |
| `auraRadius` | `16` | Radius in Blöcken für Regeneration, Spawnschutz und „am Feuer stehen“ (1–64) |
| `teleportCooldownSeconds` | `60` | Teleport-Cooldown pro Spieler in Sekunden (0–86400) |
| `mobDamage` | `4.0` | Schaden des Aschengeists an Spielern (0–100); Feuerschaden = 2× dieser Wert |
| `fireLinkRange` | `32` | Maximale direkte Entfernung Feuer–Feuer (1–128) |
| `waystoneLinkRange` | `24` | Maximale Entfernung Feuer–Wegstein und Wegstein–Wegstein (1–128) |
| `teleportProximity` | `16` | Nähe zum brennenden Feuer, die ohne Amulett zum Teleport berechtigt (0–64) |
| `amuletCooldownSeconds` | `30` | Abklingzeit des Glutamulett-Schilds nach einem blockierten Angriff (0–3600) |
| `fireMaxIntegrity` | `100.0` | Maximale Glutkraft eines Feuers (20–10000) |
| `fireAlertIntervalSeconds` | `10` | Mindestabstand zwischen „Feuer wird angegriffen“-Meldungen für dasselbe Feuer (0–600) |

Hinweis: Wird `burnDurationSeconds` per `/herdfeuer reload` geändert, gilt der neue Wert für neu entzündete Feuer; laufende Feuer behalten ihr ursprüngliches Brennende. `auraRadius` und die Reichweiten wirken sofort.

---

## 5. Installation

### Voraussetzungen

- Minecraft Java Edition **1.21.1**
- **Fabric Loader** für 1.21.1 (getestet mit 0.20.1; mindestens 0.16.0)
- **Fabric API** für 1.21.1 (getestet mit **0.116.19+1.21.1**)
- Java 21

### Schritte

1. Fabric Loader für 1.21.1 installieren (offizieller Installer, Profil „fabric-loader-1.21.1“).
2. Fabric API **0.116.19+1.21.1** herunterladen und in den `mods`-Ordner legen.
3. **`herdfeuer-1.0.0.jar`** herunterladen – aus dem [Release v1.0.0](https://github.com/BonnyDerCoole/herdfeuer/releases/tag/v1.0.0), aus dem Ordner `releases/` im Repo oder selbst gebaut aus `build/libs/` – und in den `mods`-Ordner legen.
4. Spiel starten.

### Multiplayer (wichtig)

- Die Mod muss auf dem **Server** und bei **allen Spielern** installiert sein. Die Mod ist nicht client-optional; ein Vanilla-Client kann nicht auf einen Herdfeuer-Server verbinden.
- Der Server benötigt Fabric Loader, Fabric API und die Herdfeuer-Jar; der Client ebenfalls (wegen Panel, Renderer und Entity-Modell).
- Die Konfiguration liegt nur auf dem Server. Jeder Spieler, der das Panel nutzen will, braucht die Mod; die Chat-Meldungen sind normale Server-Chat-Nachrichten.
- Für LAN-Welten („Welt für LAN öffnen“) muss die Mod im integrierten Server und beim verbindenden Client vorhanden sein.

### Selbst bauen

```bash
./gradlew clean build
# Jar: build/libs/herdfeuer-1.0.0.jar
```

Verwendete Versionen in `gradle.properties`:
Minecraft `1.21.1`, Yarn `1.21.1+build.3`, Fabric Loader `0.20.1`, Fabric API `0.116.19+1.21.1`, Loom `1.11.8`, Gradle `8.14.3`, Java 21.

Die Texturen, Modelle und JSON-Dateien lassen sich reproduzierbar neu erzeugen mit:

```bash
python tools/generate_textures.py    # benötigt Pillow
python tools/generate_resources.py
```

---

## 6. Projektstruktur (Auszug)

```
src/main/java/de/ron/herdfeuer/
  HerdfeuerMain.java             Mod-Initializer, Events, Registrierung
  registry/                      Blöcke, Items, BlockEntities, Entities, ItemGroup
  block/                         HerdfeuerBlock, WegsteinBlock
  block/entity/                  HerdfeuerBlockEntity (Sync + NBT)
  entity/                        AschengeistEntity (KI, Spawn-Regeln, Angriff auf Feuer)
  item/                          GlutamulettItem
  network/                       HerdfeuerManager, HerdfeuerSavedData, FireRecord, WaystoneRecord
  networking/                    Payloads + Snapshot (Server → Client)
  logic/                         BurnTimer, NetworkGraph, TeleportCooldown (reine Logik, unit-getestet)
  config/                        HerdfeuerConfig (JSON, Gson)
  command/                       /herdfeuer list|info|reload
  mixin/                         Spawnschutz für Monster in Feuernähe
  client/                        Renderer, Modell, Panel-GUI, Client-Initializer
src/main/resources/
  assets/herdfeuer/...           Texturen, Modelle, Blockstates, Sprachen, Icon
  data/herdfeuer/...             Rezepte, Loot-Tabellen, Fortschritte, Weltgenerierung
  data/minecraft/tags/block/...  Spitzhacken- und Werkzeug-Tags
  herdfeuer.mixins.json
src/test/java/de/ron/herdfeuer/  23 Unit-Tests
tools/                           Generatoren für Texturen und JSON-Ressourcen
```

---

## 7. Tests und was ehrlich offen blieb

### Automatisiert geprüft

- **`./gradlew clean build`**: erfolgreich; erzeugt `build/libs/herdfeuer-1.0.0.jar` und die Sources-Jar. Mixin-Refmap (`herdfeuer-refmap.json`) ist in der Jar enthalten.
- **Unit-Tests: 23 Tests, alle bestanden** (`./gradlew test`):
  - `BurnTimerTest` (5): Tick-Umrechnung, Ablaufgrenze, negative Restzeit, Rundung, Formatierung `MM:SS`/`H:MM:SS`.
  - `NetworkGraphTest` (7): leere/isolierte Netze, direkte Verbindung, Wegstein-Kette, getrennte Cluster, Reichweitenprüfung, Kantenaufbau.
  - `TeleportCooldownTest` (3): Cooldown-Berechnung, Grenzwerte, Rundung.
  - `HerdfeuerConfigTest` (5): Standardwerte schreiben, eigene Werte laden, kaputtes JSON, Begrenzung.
  - `SavedDataNbtTest` (3): NBT-Roundtrip von Feuer-, Wegstein- und Gesamt-Netzwerkdaten inklusive Cooldowns.
- **Echter Dedicated-Server-Starttest** mit `./gradlew runServer` (Entwicklungs-Server, `online-mode=false`, Seed `herdfeuer-test`):
  - Server startete mit Fabric Loader 0.20.1, Fabric API 0.116.19+1.21.1 und der Mod, Mixins wurden angewendet, keine Fehler/Exceptions im Startlog.
  - `Loaded 1297 recipes`, `Loaded 1402 advancements` (inklusive der Mod-Daten), `Done (6.452s)!`, `Herdfeuer network ready (burn=600s, radius=16, teleportCooldown=60s).`, sauberes Herunterfahren mit `stop`.
  - Konsolenbefehle im Live-Server: `herdfeuer info`, `herdfeuer list` und `herdfeuer reload` lieferten die erwarteten Ausgaben (Konfiguration, 0 Feuer/Wegsteine, Reload-Bestätigung). Im letzten Testlauf traten keine unerwarteten Fehler oder Warnungen im Log auf.
  - `setblock 0 100 0 herdfeuer:herdfeuer[lit=true]` und `setblock 2 100 0 herdfeuer:wegstein` erfolgreich (Blockzustand, Block-Entity-Erzeugung).
  - `summon herdfeuer:aschengeist 0 102 0` → „Summoned new Ash Wraith“ (Entity-Registrierung, Attribute).
  - `loot spawn 0 101 0 loot herdfeuer:blocks/glutkristall_erz` → „Dropped 2 [Ember Crystal]“ (Loot-Tabelle).
  - `place feature herdfeuer:glutkristall_erz 0 -30 0` → „Placed herdfeuer:glutkristall_erz at 0, -30, 0“ (Weltgenerierungs-Feature).
  - Konfigurationsdatei `run/config/herdfeuer.json` wurde mit allen Standardwerten erzeugt.
  - Zwei Fehler wurden durch diesen Test gefunden und behoben: falscher Prädikatstyp `minecraft:tag` → `minecraft:tag_match` in der Erz-Konfiguration und Initialisierung zu früh (`SERVER_STARTING` → `SERVER_STARTED`, da die Oberwelt erst danach existiert).

### Nicht geprüft / offen

Diese Punkte konnten in der reinen Server-Umgebung ohne Grafik und ohne zweiten Spieler **nicht** ausgeführt werden und sind daher **nicht praktisch verifiziert**:

- **Echter Spieltest mit Minecraft-Client:** Kein Clientstart, keine Sichtprüfung von Modellen, Texturen, Partikeln, Emissive-Darstellung des Aschengeists, Sounds, Hotbar-Symbolen, Kreativ-Tab oder des Panel-GUI-Aussehens. Die UI ist kompiliert und nutzt Vanilla-`Screen`-APIs, wurde aber nie auf dem Bildschirm gesehen.
- **Interaktionen im Spiel:** Rechtsklick-Entzünden, Schleichen+Löschen, Kernrückgabe, Panel öffnen/aktualisieren/blättern, Teleport-Knopf, Fortschritts-Toasts und Chat-Meldungen wurden nicht mit einem echten Spieler durchgespielt. Die Logik ist implementiert und der Server-Teil ist durch den Starttest und Unit-Tests abgedeckt, aber ein Ende-zu-Ende-Spieltest steht aus.
- **Mehrspieler-Session:** Kein Test mit zwei verbundenen Clients; Client-Sync des Block-Entity-Panels und gegenseitige Teleporte sind nicht live beobachtet.
- **Aschengeist-KI im Live-Spiel:** Spawnraten, Verfolgung, Angriff auf Spieler und Feuer, Loot beim Tod und Fortschritt „Aschenjäger“ wurden nicht über längere Spielzeit beobachtet. Der Mob wurde nur erfolgreich beschworen.
- **Spawnschutz-Mixins:** Sie laden und der Server startet, aber es wurde nicht überprüft, ob über längere Zeit wirklich keine Monster in Feuernähe spawnen.
- **Natürliche Erzverteilung:** Das Feature lässt sich per Befehl platzieren; ob in einer normal generierten Welt tatsächlich genügend Erz zwischen Y=-50 und Y=-1 entsteht, wurde nicht statistisch geprüft.
- **Glutamulett-Schild:** Der Schadensblock ist implementiert, wurde aber nicht gegen echte Angriffe getestet; die Anzeige der Abklingzeit im Hotbar hängt vom Client-Verhalten ab.

### Bewusste Einschränkungen

- **Keine eigenen Sounds:** Es werden ausschließlich Vanilla-Sounds verwendet (Feuerstein, Feuerladung, Lagerfeuer-Knistern, Feuer löschen, Enderman-Teleport, Blaze, Schildblock). Das entspricht der Vorgabe.
- **Optionale Ideen:** „Glutkern-Ration“ und „Herdfeuer-Totem“ wurden nicht umgesetzt. **Wegstein** und **Glutamulett** sind vollständig umgesetzt.
- **Netzwerke gelten nur innerhalb einer Dimension.** Teleporte können in andere Dimensionen führen, Verbindungen zwischen Feuern/Wegsteinen werden aber nur innerhalb derselben Dimension gebildet.
- **Feuer haben keine Flammen-Ausbreitung:** Das Herdfeuer setzt keine umliegenden Blöcke in Brand.
- **Wegsteine werden nicht verschoben:** Sie sind mit `PistonBehavior.BLOCK` gegen Kolben geschützt, damit die Netzwerkdaten nicht von der Blockposition abweichen.
- **`/herdfeuer reload`** lädt nur die Konfiguration neu; bereits laufende Feuer behalten ihre ursprüngliche Endzeit.
- Veröffentlicht als GitHub Release v1.0.0; die Jar liegt im Repo unter `releases/` und als Release-Asset.
