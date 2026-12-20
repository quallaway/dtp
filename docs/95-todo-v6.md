# Todo v6

**Legende:**

- 🧭 Entscheidung oder Konzeptarbeit
- 🔧 Umsetzung
- 🧪 Test im Spiel

## 1. Kistenloren als Warenlager

Ware soll per Kistenlore zum Markt fahren. Eine vanilla Kistenlore auf einem **Marktgleis** in Trade-Chest-Reichweite zählt wie eine Trade-Chest. Loren auf anderen Schienen zählen nie — eine geparkte Lore wird nicht versehentlich verkauft.

Kein Preis- oder Lohnvorteil, kein Malus für dezentrale Marktstände — beide Wege bleiben wirtschaftlich gleichwertig. Der Mehrwert ist Verwaltung: ein Entscheidungsort für die Ware aller Farmen und ein Pendelbetrieb Farm → Markt → Farm, bei dem nur das Verkaufen eine Entscheidung bleibt.

- [ ] 🔧 Gemeinsame Lagersuche `Sales.storages()`: Trade-Chests und Kistenloren auf Marktgleis, nächste zuerst. Ersetzt `tradeChests()`; Lagerliste, „alles verkaufen“, Redstone-Verkauf und Contract-Lieferung lesen damit auch Loren.
- [ ] 🔧 Marktgleis `dtp:market_rail` als Unterklasse der Antriebsschiene: unbestromt bremst es die Lore bis zum Stillstand, bestromt schickt es sie weiter (Bahnhof: einfahren, verkaufen, losfahren). In `#minecraft:rails` eintragen, sonst fährt keine Lore darauf.
- [ ] 🔧 Leere Lore fährt ab: Wird eine Lore auf dem Marktgleis durch Verkauf oder Contract-Lieferung leer, bestromt sich das Gleis kurz selbst und schickt sie los (Prellbock nötig, wie bei vanilla Antriebsschienen). Bleibt Unverkäufliches liegen, bleibt die Lore stehen.
- [ ] 🔧 Rezept: Eisenbarren, Trade-Chest und Redstone ergeben 6 Marktgleise. Blockstate, Modelle, Platzhaltertextur, Loot-Table, Lang, Creative-Tab, Guide.
- [ ] 🔧 Marktstand und Bulletin-Board zeigen „Lager aus X Trade-Chests und Y Loren“; Warnung „kein Lager“ nur, wenn beides 0 ist.
- [ ] 🔧 Item-Capability (`Capabilities.Item.BLOCK`) für Trade-Chest und Einzahlkiste registrieren, damit Rohre anderer Mods (Create, Mekanism, Pipez …) sie beliefern. Die Einzahlkiste nimmt weiter nur Taler an.
- [ ] 🔧 GameTests: Lore auf Marktgleis wird verkauft; Lore auf normaler Schiene und außerhalb der Reichweite zählt nicht; Redstone-Verkauf; Contract aus Lore; Capability; Marktgleis bremst; leere Lore fährt ab, Lore mit Rest bleibt stehen.
- [ ] 🔧 Doku: `10-markt.md` (Abschnitt Marktgleis mit Einordnung: kein Preisvorteil, Mehrwert ist Verwaltung), `12-contracts.md`, `70-technischer-rahmen.md`, `90-glossar.md`.
- [ ] 🧪 Bahnhof im Spiel bauen: Lore fährt ein und hält, „Alles verkaufen“, Hebel ans Gleis, Lore fährt los.
- [ ] 🧪 Pendelbetrieb: Farm-Hopper belädt die Lore, Detektorgleis und Comparator schicken sie voll los, nach „Alles verkaufen“ fährt sie leer zurück.
- [ ] 🧪 Optional: Trade-Chest per Create-Trichter oder Pipez beliefern.


# Ideen

## Tooltips und Texte durchgehen.

## Better Advancement durcharbeiten.

## JEI compatibility

- recipe for recycler

## Death Counter / Contract Counter

## Stockmarket

- Items mit wandernden Preisdruck die gekauft und verkauft werden können.
- Haben eine Fee beim verkaufen.

## SCHNAPPT DEN DIEB

## Pet Upgrades

## Monumentalprojekt

## BUGS

- Market Statistics are all counted towards Contracts
- fingerspit - bounce Music Disc missing
- "Merchant Goods"
    - List of all Placeable and breakable Items
    - Remove of Tag for Placeable and breakable Items
- Does Build Range also effect attack range?
- Fast Recovery can trigger back to back
- almost every armor contract asks for thorns
- Personal Modul Aktiv Skills werden beim "F1" Mode nicht ausgeblendet.
- Es sollen alle ausgewählten persönlichen Module angezeigt werden, auch die ohne cooldown.
- Es sollen alle aktiven Beacon effekte angezeigt werden. Nicht nur die Spieler Effekt basierten effekte. (Also auch Imker, Farmer und Stablemaster)
- Viellecht kein Bug: Die Kombination aus dem Spieler Upgrade "Swimspeed" + Verzauberung Depthstrider + den Dolphins Grace Effekt erzeugt eine wahnsinnige Schwimmgeschwindigkeit. Wir sollten uns die Geschwindigkeiten in einer detailierten Fallunterscheidung anschauen und basierend darauf Anpassungen vornehmen. Das Problem ist nicht, dass die Geschwindigkeit unbalanced-zu-schnell ist, sondern dass die Navigation im Wasser plötzlich schwer bis unmöglich wird wenn ein Delfin den Effekt gibt.

## Balance

- Mending Aura 1 only restores durability if below 25% max durability
- Mending Aura 1 only restores durability if below 50% max durability
- der Beacon Effekt "effect_expedition" soll kein Beacon effekt mehr sein, sondern ein passiver Spieler Upgrade für die Spieler Module. Bitte bereite einen sauberen Transfer vor um keinen Deadcode zu hinterlassen.
- Beim Beacon_effect "effect_stablemaster" entferne den "Path-speed" Teil des effekts. Der Effekt, dass auf spieler und Reittiere auf Dirtpathblocks schneller sind soll restlos entfernt werden.
- Das "Merchant Goods" Feature welches wir letztens eingebaut haben funktioniert fast perfekt. Es gibt nur eine Verbesserung die umgesetzt werden sollte. Und zwar wird der Tag "Merchant Goods" wie besprochen auf alle gehandelten Items angewendet. Ich möchte stattdessen das der Tag nur bei den problemverursachenden Gegenständen angewendet wird. Der Hintergrund ist wie folgt: Farben die ich bei einem Wandering Trader kaufen kann, kann ich nicht am Markt verkaufen, Hier sorgt der Tag nur dafür dass ich die Items nicht mit anderen Farben in einem Inventar Stapeln kann. Wir sollten also einmal alle Handelbaren die Items durchgehen, welche sich nicht platzieren lassen, und würden den Tag nur bei den Items anbringen, für welche es ein Problem ist für die Ekonomie der Mod. Bitte erstelle einen plan zur Anpassung und einen Liste der betroffenen Items. 
    - Kategorie unbedenkliche (ohne Merchant Goods Tag): Dye, Logs (weil abbaubar), Saplings, Emeralds (keine Marktkraft), alle trades vom Wandering Trader mit Ausnahme der Nautilus Shell. Aufgrund der sonst niedrigen quantität ist es unbedenklich ob ein Spieler 8 zusätzliche Gunpowder oder Slimeballs am Marktstand verkaufen würde.
    - Kategorie bedenklich (bleibt weiterhin mit dem Tag): Werkzeuge, Rüstung, verzauberte Bücher, Rabbit Stew, Redstone, Lapis Lazuli, Ender Pearl, Pumpkin Pie, Cake (da zwar platzierbar, aber nicht abbaubar), Golden Carrot (für Contracts), Enchanted Fishing Rods, Enchanted Bows.


## Border Radius Tooltip

- Stufe 1 - 10, wie zuvor.
- Stufe "11" wird zu "Border aufheben" und bekommt ein eigenes Icon, mit requirement von "Border Radius Stufe 10". 

## Area mining

- add mossy cobblestone to the list of adjacent-break-block

## Feature

- Blackmarket Trader, wenn er angegriffen wird, soll er das Item "Gun" rausholen, auf den angreifer richten, nach 1 sekunde schießen, dann 10 sekunden wegrennen, und despawnen.
- Eigentlich ist das nicht Teil der Mod, weil es das Gameplay verändert. Uns ist beim spielen aufgefallen dass man Kühe nicht mit einem Dispenser melken kann. Das ist sehr schade, da einer der Projekte eine automatische Kuchenfarm sein sollte, und genau diese Milcheimer eine logistische Komplexität mit sich bringt die dem Contract Tier 3 gerecht wird. Deswegen würde ich gerne, als Teil dieses Mods diese Funktionalität ergänzen. Erstelle bitte einen Plan wie man das im Rahmen und der philosophie des Mods gut einbinden kann. Restrictionen sind okay, ein neuer extra Block könnte eine spannende Idee sein.
- Wir haben für die unterschiedlichsten breakmethoden einen Instant Pickup implementiert. Dieser umgeht leider andere kompatible Pickupfilter Methoden die zum Beispiel der Mod "Sophisticated Backpack" mit sich bringt. Ich möchte die Pickupmethode so anpassen, dass die Items nicht direkt im Inventar landen, sondern wie ein Magnet die Items zu der Position des Spielers zieht. Ziel ist es die Pickup Methoden zu vereinheitlichen. In Kombination mit dem Magnet Upgrade aus dem Mod Sophisticated backpack ist das Problem fast ganz behoben, nur möchte ich auch, dass es eine dtp-Mod eigene Lösung gibt für die vielen unterschiedlichen Sammelmethoden. Bitte erstelle einen Plan mit welchen Parametern das Magnet Upgrade aus dem Mod Sophisticated backpack das Problem löst, und wie wir eine pickup-kompatible Lösung einbauen können.
    - Rush (radius increase)
    - Area Mining (instant) 
    - Tree Felling (instant)
    - Tree Felling (radius increase)
    - Vein Mining (instant) (soll so bleiben)
    - Sheep Shearing (instant)
    - Fishing Net (instant)
    - Hoe harvest (instant)
        - cocoa Beans
        - Crops
        - Nether Warts
        - Sugar Cane
        - Cactus
        - Snowberrie bushes (new)

- das Fishing Net soll auch Tintenfische in der Umgebung töten. Diese bitte der Liste hinzufügen, bitte beachten dass dabei kein Looting effect über mögliche getragene Waffen oder Upgrades verwendet wird. Das soll ein bewusster Tradeoff sein.
- Ich möchte gerne verhindern dass sich das Angebot des Blackmarket Traders wiederholt, mir ist bewusst das es seltenere und gewöhnlichere Items gibt, leider kam es schon häufiger vor dass hintereinander die gleichen Contraband Items angeboten wurden. Hier soll aufgrund der Seltenheit kein "bag"-randomizer verwendet werden, da seltenere Items ruhig selten vorkommen sollen, es soll nur nicht 2 mal hintereinander das selbe gewöhnliche Item angeboten werden.
- Ich möchte gerne verhindern dass sich die Contracts des bulletin boards wiederholen, leider kam es schon häufiger vor dass hintereinander die gleichen Contracts angeboten wurden, das ist besonders frustrierend wenn es ein Contract ist den man noch garnicht abschließen kann weil das Item fehlt. Die Logik kann hier so wie bei dem Marktevent abgeguckt werden. Wenn es sinn macht darf hierfür auch ein "bag"-randomizer verwendet werden, damit alle Contract kommen.
- Ich möchte die Darstellung des Modules-Tabs bei dem Workshop leicht anpassen. Aktuell sind alle Module, ob freigeschaltet oder nicht in einer horizontalen Reihe mit den freien oder belegten Slots ganz oben. Ich möchte dass die aktiven Module und die passiven Module in 2 Reihen aufgeteilt werden um die besser zu unterscheiden.
- Die Taler Items, "Taler, Pouch, Sack" brauchen ein Tooltip in dem sie beim hovern sagen wie viele Taler sie Wert sind. Am besten wär es wenn sich der Stack im Tooltip addiert. Wenn ich also über einen Copper Taler Hover, steht der Wert mit "1", wenn ich über 14 Copper Taler Hover, dann soll der Wert des Stacks betrachtet werden. So kann man Preise leichter einschätzen und vertut sich nicht wenn man 3 silver pouches mitnimmt und es knapp nicht genug war für ein upgrade.
## Items

- Neues Contraband Item: Ein Jetpack, mit rechtsklick zu nutzen befördert es den Spieler mit einer beschleunigenden Geschwindigkeit 2-3 Sekunden (50-80 Blöcke) in die Luft. Um Fallschaden muss sich der Spieler selbst kümmern. Gedacht ist es als Hilfe um große Bäume zu fällen, eine Starthilfe für Elytras, und um aus Schluchten raus zu kommen. Kosten soll Mäßig sein (250-400 Taler pro Benutzung) Der Effekt eines Geysers wär wünschenszwert.

## DTP Mod Icon and Logo

- basierend auf den Talern oder dem Marktstand 
- Das soll auch in der "mods" Ansicht aus dem Client sichtbar sein.