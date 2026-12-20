# Melkstand

> Der Melkstand melkt Kühe in leere Eimer. Vanilla-Dispenser können das nicht. Für eine automatische Kuchenfarm
> fehlte damit ein Glied in der Kette. Jede Kuh braucht danach eine Pause, deshalb heißt viel Milch: viele Kühe,
> viele Stände, eine Trichterkette.

---

## Rolle

Der Kuchen-Contract (Stufe 3) verlangt 96–160 Kuchen, also rund 300–480 Milcheimer ([Contracts](12-contracts.md#gecraftete-waren-stufe-3)). Von Hand ist das Fleißarbeit. Eine Kuchenfarm automatisiert Weizen, Zucker und Eier, aber vanilla keine Milch.

**Bezug zur Vision:**
- **Ein neuer Block statt geänderter Vanilla-Regeln.** Dispenser bleiben, wie sie sind. Wer melken will, baut den Melkstand bewusst.
- **Logistik statt Abkürzung.** Die Abklingzeit pro Kuh (Standard 60 s) macht die Milch zum Engpass, der zu Stufe 3 passt. Ein Stand liefert höchstens einen Eimer pro Minute; erst viele Kühe in Boxen mit je einem Stand und eine Trichterkette tragen den Contract.
- **Kein Preis- oder Lohnvorteil.** Milch ist keine Ware der Handelsliste. Der Melkstand ändert nur, wie die Zutat entsteht, nicht, was der Kuchen bringt.
- **Wie ein Ofen.** Oben rein, unten raus: Ein Trichter darunter zieht nur die Milch ab, nie die leeren Eimer. Die Abklingzeit hängt an der Kuh, nicht am Stand: Zwei Stände an derselben Kuh melken nicht doppelt.

---

## Der Block

**Melkstand** (`dtp:milking_stand`): ein Holzgestell mit Eisenbeschlägen und einem Eimer an der Front. Abgebaut wird er mit der Axt. Er hat zwei Fächer wie ein Ofen: oben leere Eimer, darunter die Milch. Milch stapelt nicht, das Milchfach fasst also einen Eimer; ist es voll, wartet der Stand, bis ein Trichter oder der Spieler ihn abholt. Beim Abbauen fällt der Inhalt heraus. Das Rezept steht nicht im Rezeptbuch, das Handbuch zeigt es.

**Rezept** (geformt):

```
              Eimer         
Eisenbarren   Bretter       Eisenbarren
Bretter       Bretter       Bretter
```

Beim Setzen zeigt die Front vom Spieler weg, also dorthin, wo die Kuh steht.

---

## Bedienung

| | |
|---|---|
| Melken | Einmal pro Sekunde: Steht eine erwachsene Kuh oder Mooshroom im Block vor der Front und ist ihre Abklingzeit vorbei, wird ein leerer Eimer zu Milch (Melk-Geräusch an der Kuh). Kälber und Tiere daneben zählen nicht |
| Abklingzeit | `milkingStand.cooldownSeconds` in `dtp-synced.toml`, Standard 60 s. Gespeichert an der Kuh (Attachment `dtp:milked_at`), übersteht Neuladen |
| Ohne Platz | Liegt noch Milch im Milchfach oder fehlen leere Eimer, passiert nichts. Die Kuh behält ihre Abklingzeit |
| Rechtsklick | Öffnet das Fenster: oben „Leere Eimer“, darunter „Milch“. Ins Milchfach lässt sich nichts legen; Shift-Klick schiebt leere Eimer nach oben und Milch ins Inventar. Leere Fächer erklären per Tooltip, was hineingehört |
| Hopper oben oder seitlich | Füllt leere Eimer ins Eingangsfach, nichts anderes |
| Hopper unten | Zieht nur die Milch ab |
| Comparator | Füllstand aller Fächer |

Von Hand per Melkeimer melken bleibt wie in vanilla und setzt keine Abklingzeit.

---

## Technik

- `MilkingStandBlock` (Blockzustand `facing`) und `MilkingStandBlockEntity` (`BaseContainerBlockEntity` + `WorldlyContainer`, Fächer `BUCKETS` und `MILK`), Fenster `MilkingStandMenu` / `MilkingStandScreen` im Stil der Kistentextur.
- Die Abklingzeit ist das Daten-Attachment `ModAttachments.MILKED_AT` (Spielzeit des letzten Melkens, −1 = nie). Kein Mixin.
- GameTest `milking_stand`: Kalb und Kuh daneben werden nicht gemolken, die Kuh vor der Front schon; danach Abklingzeit; volles Milchfach blockiert; Hopper-Seiten; ein echter Trichter darunter zieht nur die Milch ab.
