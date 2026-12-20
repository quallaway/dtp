# Todo v6

**Legende:**

- 🧭 Entscheidung oder Konzeptarbeit
- 🔧 Umsetzung
- 🧪 Test im Spiel

## 1. [x] Kistenloren als Warenlager

Ware soll per Kistenlore zum Markt fahren. Eine vanilla Kistenlore auf einem **Marktgleis** in Trade-Chest-Reichweite zählt wie eine Trade-Chest. Loren auf anderen Schienen zählen nie — eine geparkte Lore wird nicht versehentlich verkauft.

Kein Preis- oder Lohnvorteil, kein Malus für dezentrale Marktstände — beide Wege bleiben wirtschaftlich gleichwertig. Der Mehrwert ist Verwaltung: ein Entscheidungsort für die Ware aller Farmen und ein Pendelbetrieb Farm → Markt → Farm, bei dem nur das Verkaufen eine Entscheidung bleibt.

- [x] 🔧 Gemeinsame Lagersuche `Sales.storages()`: Trade-Chests und Kistenloren auf Marktgleis, nächste zuerst. Ersetzt `tradeChests()`; Lagerliste, „alles verkaufen“, Redstone-Verkauf und Contract-Lieferung lesen damit auch Loren.
- [x] 🔧 Marktgleis `dtp:market_rail` als Unterklasse der Antriebsschiene: unbestromt bremst es die Lore bis zum Stillstand, bestromt schickt es sie weiter (Bahnhof: einfahren, verkaufen, losfahren). In `#minecraft:rails` eintragen, sonst fährt keine Lore darauf.
- [x] 🔧 Leere Lore fährt ab: Wird eine Lore auf dem Marktgleis durch Verkauf oder Contract-Lieferung leer, bestromt sich das Gleis kurz selbst und schickt sie los (Prellbock nötig, wie bei vanilla Antriebsschienen). Bleibt Unverkäufliches liegen, bleibt die Lore stehen.
- [x] 🔧 Rezept: Eisenbarren, Trade-Chest und Redstone ergeben 6 Marktgleise. Blockstate, Modelle, Platzhaltertextur, Loot-Table, Lang, Creative-Tab, Guide.
- [x] 🔧 Marktstand und Bulletin-Board zeigen „Lager aus X Trade-Chests und Y Loren“; Warnung „kein Lager“ nur, wenn beides 0 ist. Der Marktstand zeigt die Loren im Kopf der Lagerliste nur, wenn welche da sind; das Bulletin-Board hat keine Lagerzeile und zeigt nur die Warnung.
- [x] 🔧 Item-Capability (`Capabilities.Item.BLOCK`) für Trade-Chest und Einzahlkiste registrieren, damit Rohre anderer Mods (Create, Mekanism, Pipez …) sie beliefern. Die Einzahlkiste nimmt weiter nur Taler an.
- [x] 🔧 GameTests: Lore auf Marktgleis wird verkauft; Lore auf normaler Schiene und außerhalb der Reichweite zählt nicht; Redstone-Verkauf; Contract aus Lore; Capability; Marktgleis bremst; leere Lore fährt ab, Lore mit Rest bleibt stehen.
- [x] 🔧 Doku: `10-markt.md` (Abschnitt Marktgleis mit Einordnung: kein Preisvorteil, Mehrwert ist Verwaltung), `12-contracts.md`, `70-technischer-rahmen.md`, `90-glossar.md`.
- [x] 🧪 Bahnhof im Spiel bauen: Lore fährt ein und hält, „Alles verkaufen“, Hebel ans Gleis, Lore fährt los.
- [x] 🧪 Pendelbetrieb: Farm-Hopper belädt die Lore, Detektorgleis und Comparator schicken sie voll los, nach „Alles verkaufen“ fährt sie leer zurück.
- [x] 🧪 Optional: Trade-Chest per Create-Trichter oder Pipez beliefern.

## 2. [x] Bugs

- [x] 🔧 Marktstatistik: Verkaufstage erschienen als Contract-Einnahmen. Die Daten waren richtig; im Einnahmen-Diagramm rundete der Verkaufsanteil auf 0 px ab, der Rest-Pixel war grün. Jeder Anteil hat jetzt eigene Höhe, mindestens 1 px.
- [x] 🧪 Statistik-Block nach einem großen Contract und kleinen Verkaufstagen: Verkaufstage sind gold. Falls das Symptom ein anderes war: neu untersuchen.
- [x] 🔧 Schallplatte „Bounce“ (fingerspit): Vanilla-26.3-Platte aus Mineschacht-Kisten in Schwefelhöhlen. Steht jetzt als Struktur-Platte in der Handelsliste und in der Filtergruppe Fundstücke.
- [x] 🧭 Build Range und Angriffsreichweite: Nein. Der Baumeister ändert nur `block_interaction_range`. Tooltip sagt jetzt „beim Bauen und Abbauen (nicht beim Angreifen)“.
- [x] 🔧 Schnelle Erholung zweimal hintereinander: Nach einer Schnellen Erholung, oder solange eine läuft, ist das nächste Ereignis immer ein Nachfrageschub.
- [x] 🔧 Rüstungs-Contracts verlangen fast immer Dornen: Rüstung würfelt zuerst einen Schutz-Typ; Brustpanzer-Vorlagen mit 3 Verzauberungen entfallen. Wertetabelle in `12-contracts.md` an die JSON angeglichen.
- [x] 🔧 Modul-HUD bei F1 ausblenden.
- [x] 🔧 Alle ausgerüsteten Module im HUD, auch ohne Abklingzeit (Rausch, Abbaufläche, Aufwind).
- [x] 🔧 Alle Beacon-Effekte oben rechts in eigener Zeile, Vanilla-basierte und eigene (Paket `beacon_effects`).
- [x] 🧪 Beacon-Zeile im Spiel: Effekte erscheinen im Gebiet, verschwinden beim Verlassen (bis 4 s), F1 blendet aus, Zeile rutscht unter Trank-Effekte.
- [x] 🧭 Schwimmen mit Delfinsgnade: Ursache ist die Vanilla-Wasserbremse der Delfinsgnade, nicht das Upgrade. Bleibt so; Fallunterscheidung in `30-persoenliche-upgrades.md`.
- [x] 🔧 Händlerware nur noch für problematische Waren: Opt-in-Tag `#dtp:merchant_goods` (Werkzeug, Rüstung, Bücher, Angel, Bogen, Contract-Nahrung inkl. Brot/Apfel/Keks, Redstone, Lapis, Enderperle, Nautilusschale). Alte Markierungen fallen beim Handelsfenster und Einloggen weg. Liste in `10-markt.md`.
- [x] 🧪 Wanderhändler-Farbe stapelt mit normaler Farbe; Nautilusschale und Dorfbewohner-Kuchen zeigen „Händlerware“, Wolle nicht.

## 3. [x] Blackmarket Trader wehrt sich

Greift ein Spieler den Blackmarket Trader an, zieht er die Gun, zielt 1 Sekunde auf den Angreifer und schießt mit dem vollen Gun-Schaden (28, Rüstung zählt). Danach rennt er 10 Sekunden weg und verschwindet.

- [x] 🔧 `BlackmarketTrader.hurtServer` überschreiben: Ist der Angreifer ein Spieler, startet die Abfolge einmalig, weitere Treffer werden ignoriert. Ablauf: Handel beenden (`stopTrading`), Gun in die Haupthand, Navigation stoppen, 20 Ticks auf den Angreifer blicken, schießen, 200 Ticks fliehen (`DefaultRandomPos.getPosAway`, Speed), dann `discard()` mit POOF-Partikeln.
- [x] 🔧 `GunItem.shoot` auf `LivingEntity` als Schützen verallgemeinern (heute `Player`). Schaden und Reichweite aus der Gun-Definition lesen, Schadenstyp bleibt `dtp:gunshot`.
- [x] 🔧 Phase und Restticks als NBT speichern, `expiresAt` auf das Fluchtende setzen. So verschwindet der Trader auch nach einem Neuladen.
- [x] 🔧 Darstellung: Der vanilla `CrossedArmsItemLayer` zeigt die Gun in den verschränkten Armen. Eine echte Zielpose bräuchte ein eigenes Modell und ist optional.
- [x] 🔧 GameTest `blackmarket_trader_defense`: Gun gezogen, kein Handel mehr, zweiter Treffer startet nichts, nach dem Zielen trifft der Schuss (Eisengolem in der Schusslinie), nach der Flucht ist der Trader weg. Der Test ruft `aiStep` selbst auf, weil Testchunks nicht zuverlässig Wesen ticken.
- [x] 🔧 Doku: `15-blackmarket-trader.md` (Abschnitt Gegenwehr).
- [x] 🧪 Trader im Spiel schlagen: Gun sichtbar, Schuss nach 1 Sekunde, Flucht, Verschwinden.

## 4. [x] Melkstand

Kühe lassen sich in vanilla nicht per Dispenser melken. Für eine automatische Kuchenfarm braucht es aber Milch in Mengen: Der Kuchen-Contract (Stufe 3) verlangt 96–160 Kuchen, also etwa 300–480 Eimer. Ein eigener Block `dtp:milking_stand` schließt die Lücke, ohne das Verhalten von vanilla Dispensern zu ändern. Eine Abklingzeit pro Kuh sorgt dafür, dass die Farm viele Kühe und eine Trichterlogistik braucht. Das ist die Hürde, die zu Stufe 3 passt.

- [x] 🔧 Block und BlockEntity mit Blickrichtung und zwei Fächern wie ein Ofen (oben leere Eimer, darunter Milch), eigenes Fenster mit beschrifteten Fächern; ins Milchfach lässt sich nichts legen. Hopper oben/seitlich rein, unten raus; Item-Capability (`WorldlyContainerWrapper`) für Rohre anderer Mods.
- [x] 🔧 Logik alle 20 Ticks: Eine erwachsene `AbstractCow` (Kuh, Mooshroom) im Block vor der Front verwandelt einen leeren Eimer in einen Milcheimer, mit Melk-Sound.
- [x] 🔧 Abklingzeit pro Kuh als NeoForge-Data-Attachment am Tier speichern, Default 60 Sekunden, einstellbar in `DtpConfig`. Kein Mixin.
- [x] 🔧 Rezept: Eimer oben, Eisen–Bretter–Eisen, drei Bretter. Dazu Blockstate, Modell, Platzhaltertextur, Loot-Table, Lang de/en, Creative-Tab, Guide.
- [x] 🔧 GameTests: Kuh vor dem Stand und leerer Eimer ergeben Milch; Kalb, seitlich stehende Kuh und Kuh in Abklingzeit ergeben nichts; Hopper-Seiten; ein echter Trichter darunter zieht die Milch ab; Capability vorhanden (`milking_stand`).
- [x] 🔧 Doku: neue Datei `22-melkstand.md` mit Eintrag im Index, dazu `12-contracts.md` (Kuchen), `90-glossar.md`, `70-technischer-rahmen.md`, `72-migration.md`.
- [x] 🧪 Kuchenfarm im Spiel bauen: Kühe in Boxen, Trichterkette, Ausbeute pro Minute prüfen.

## 5. [x] Pickup-kompatible Drops

`DirectDrops` legt die Drops direkt mit `getInventory().add` ins Inventar. Dabei entsteht nie eine Item-Entity, also feuert kein `ItemEntityPickupEvent`. Pickup-, Filter- und Void-Upgrades anderer Mods greifen deshalb nicht.

**Einordnung Sophisticated Backpacks:**

- Das Magnet-Upgrade zieht Item-Entities in `magnetRange` an: Basis 3, Advanced 5, per Config bis 20, mit Filter.
- Aufgehoben wird über vanilla. Dort sortiert das Pickup-Upgrade per `ItemEntityPickupEvent`.
- Deshalb hilft es heute nur „fast“: Direkt eingefügte Drops sieht es nie, und hohe Bäume liegen außerhalb von 5 Blöcken.
- Mit der eigenen Lösung unten braucht es das Magnet-Upgrade nicht mehr, das Pickup-Upgrade greift von selbst.

**Eigene Lösung:** Die Drops erscheinen als Item-Entity an den Füßen des Spielers und werden normal aufgehoben. Rush und der Fäll-Radius ziehen Items sichtbar heran. Eine neue Klasse `upgrade/ItemMagnet.java` ersetzt `PickupBoost`.

- [x] 🔧 `ItemMagnet.deliver` / `deliverAll`: Item-Entity an der Spielerposition mit `setNoPickUpDelay()` und ohne Bewegung erzeugen. Vanilla hebt sie im nächsten Tick auf. Was nicht ins Inventar passt, bleibt liegen; der `popResource`-Fallback entfällt.
- [x] 🔧 Umstellen auf `ItemMagnet.deliver`: `ChainBreaker.onDrops` (Area Mining, Tree Felling), `AnimalUpgrades.shear`, `FishingNet.onDrops`, `HoeHarvest.harvest` und `harvestColumns`. Vein Mining bleibt per Flag pro `Kind` bei `DirectDrops`; danach nutzt nur noch Vein Mining `DirectDrops`.
- [x] 🔧 `ItemMagnet.grant(player, ticks, range)` ersetzt `PickupBoost.grant` (heute `playerTouch`): Item-Entities im Radius bekommen jeden Tick eine Bewegung zum Spieler hin (etwa 0,3–0,4 Blöcke pro Tick) und werden bei Kontakt normal aufgehoben. Gilt für Rush und den Fäll-Radius. Map, Reset bei Tod und Logout und die Regel für überlappende Boni bleiben.
- [x] 🔧 Hacken-Ernte um Süßbeerenbüsche ergänzen: reif ab Alter 3, Drops per `Block.getDrops`, danach zurück auf Alter 1. Gilt auch für Radius und „Reiche Ernte“.
- [x] 🔧 GameTests angepasst bzw. neu: `chain_inventory`, `farm_upgrades` (inkl. Süßbeeren), `fishing_net` heben die Items über `playerTouch` auf wie vanilla; `rush_kill` prüft den Zug zum Spieler; volles Inventar lässt Items an den Füßen liegen.
- [x] 🔧 Doku: `30-persoenliche-upgrades.md`, `31-module-und-faehigkeiten.md`, Lang-Texte („landen direkt im Inventar“ wird zu „fallen dir vor die Füße“), Guide.
- [x] 🔧 Vein Mining ebenfalls auf `ItemMagnet.deliver`: Die Drops entstehen am Spieler, so sind auch schräg eingeschlossene Erze erreichbar. Flag `Kind.direct` und `DirectDrops` entfernt; GameTest `chain_inventory` prüft eine diagonal eingeschlossene Ader.
- [x] 🧪 Mit Sophisticated Backpack und Pickup-Filter: Area Mining, Baumfällen und Vein Mining sortieren korrekt.

## 6. [x] Fishing Net fängt Tintenfische

Das Fishing Net tötet auch Tintenfische und Leuchttintenfische im Radius. Looting von getragenen Waffen oder Upgrades greift dabei bewusst nicht.

- [x] 🔧 `squid` und `glow_squid` in `data/dtp/tags/entity_type/fishing_net.json` eintragen.
- [x] 🔧 Kein Looting: In `FishingNet.onDrops` die Event-Drops genetzter Tiere verwerfen und ihre Loot-Table selbst würfeln, mit `LootParams` aus THIS_ENTITY, ORIGIN und DAMAGE_SOURCE (generic), **ohne** ATTACKING_ENTITY. Damit greifen weder Looting noch `LOOTING_BONUS`; das gilt einheitlich auch für Fische. Prüfen, dass der `EnchantedEntityLootEvent`-Hook in `PlayerUpgradeEffects` bei genetzten Tieren nicht greift.
- [x] 🔧 Doku-Abweichung beheben: `fishing_net.json` hat Radius 6, `31-module-und-faehigkeiten.md` nennt 3. Die Doku an die JSON angleichen.
- [x] 🔧 GameTest `fishing_net`: Tintenfisch im Radius ergibt Tintenbeutel an den Füßen; mit Looting-III-Schwert und Mehr Beute höchstens die Grundmenge (3).

## 7. [x] Blackmarket-Angebot ohne direkte Wiederholung

Zwei aufeinanderfolgende Trader sollen nicht dieselben Waren anbieten. Einen Beutel gibt es bewusst nicht, damit seltene Waren selten bleiben. Gesperrt ist nur das Angebot des **vorigen** Traders, jeweils pro Trade-Set.

- [x] 🔧 `BlackmarketTrader.updateTrades`: Statt `addOffersFromTradeSet` selbst ziehen. Pool aus `#dtp:blackmarket/<set>` auflösen, die letzten Angebote dieses Sets herausfiltern (nur wenn danach noch mindestens `amount` übrig sind), `amount` verschiedene gleichverteilt ziehen und über die vanilla VillagerTrade-API zu Angeboten machen. `amount` kommt aus der Trade-Set-JSON.
- [x] 🔧 `BlackmarketData`: Feld `last_offers` (Set-Name → Trade-IDs), Versioned-Version erhöhen mit No-op-Schritt.
- [x] 🔧 GameTest `blackmarket_offers`: Zwei aufeinanderfolgende Trader teilen kein Angebot im Set `contraband`.
- [x] 🔧 Doku: `15-blackmarket-trader.md`.

## 8. [x] Contracts ohne Wiederholung

Das Bulletin Board soll nicht mehrmals hintereinander dieselben Contracts anbieten. Das ist besonders ärgerlich, wenn das verlangte Item noch fehlt. Die Logik folgt den Marktevents (`MarketEvents.nextTarget`, `MarketData.eventDrawn`): ein Beutel pro Stufe, jeder Contract einmal pro Runde, keine Wiederholung über die Rundengrenze.

- [x] 🔧 `ContractBoard`: Feld `drawn` mit den Requirement-Keys (`Template.requirement()`) speichern. `add` wählt nur Kandidaten außerhalb von `drawn`, weiter gewichtet per `pickWeighted`. Die Gewichte bestimmen damit die Reihenfolge innerhalb einer Runde, alle Contracts kommen dran.
- [x] 🔧 Neue Runde erst, wenn alle freigeschalteten Vorlagen der Stufe gezogen sind; sind nur gerade gesperrte übrig, wird ausnahmsweise eine bereits gezogene genommen. Die Angebote des vorigen Boards (auch angenommene) bleiben ausgeschlossen, solange es Alternativen gibt; gespeichert als `last_board`.
- [x] 🔧 Neu freigeschaltete Templates (z. B. Potions nach dem Nether) gelten automatisch als offen. Codec-Version erhöhen.
- [x] 🔧 Beutel je Stufe getrennt („Stufe|Ware“): Waren in mehreren Stufen laufen in jeder Stufe ihre eigene Runde, die schnelle Stufe 1 gibt der langsameren Stufe 2 nichts vorzeitig frei.
- [x] 🔧 Beutel mit Losen: Jede Ware bringt so viele Lose mit, wie ihr Gewicht sagt. Gewichte bleiben damit Häufigkeit (Buch in Stufe 4: 8 von 37 Losen je Runde, Tränke in Stufe 3: 4), ohne Durststrecken nach dem ersten Auftritt.
- [x] 🔧 GameTest `contract_no_repeat` über alle vier Stufen: Eine Runde zeigt jede Ware so oft, wie sie Lose hat, und kein Aushang teilt eine Ware mit dem vorigen.
- [x] 🔧 Doku: `12-contracts.md`.

## 9. [x] Workshop: Module und Fähigkeiten in zwei Reihen

Im Modules-Tab stehen heute alle Module in einem Raster. Sie werden in zwei Reihen getrennt: oben die dauerhaften Module (`Kind.MODULE`: Rush, Barrier, Area Mining, Updraft), unten die aktiven Fähigkeiten per Taste (`Kind.SKILL`: Dash, Double Jump, Guard, Heal Pulse, Fishing Net).

- [x] 🔧 `UpgradeTableMenu.putModules`: Flag `skill` pro Eintrag, wie bei den Baum-Knoten.
- [x] 🔧 `EffectPicker`: optionale Gruppierung mit eigenem Label und eigenen Reihen pro Gruppe (Umbruch bei 9). Die Beacon-Screens nutzen weiter eine Gruppe und bleiben unverändert. Daten: `group_labels` im Datenstand, `group` je Eintrag. Labels „Module — wirken dauerhaft“ und „Skills — per Taste, höchstens einer“.
- [x] 🔧 Lang-Keys de/en für beide Labels; Doku `31-module-und-faehigkeiten.md`.
- [ ] 🧪 Workshop öffnen: Module oben, Fähigkeiten unten, Klicks treffen weiterhin das richtige Modul.

## 10. [x] Taler-Wert im Tooltip

Taler, Beutel und Säcke zeigen beim Hovern ihren Wert, und zwar den des ganzen Stapels. So lassen sich Preise leichter einschätzen.

- [x] 🔧 Neuer Client-Listener `client/TalerTooltip.java` (`ItemTooltipEvent`, wie `MerchantGoodsTooltip`): Für `Taler.isTaler(stack)` die Zeile „Wert: X“ mit `Money.component(Taler.valueOf(stack))` (Anzahl × Einzelwert), bei mehr als einem Stück zusätzlich „(je Y)“.
- [x] 🔧 Lang-Keys de/en; Doku `10-markt.md`, `90-glossar.md`.
- [x] 🧪 1 Kupfer-Taler zeigt 1, 14 Kupfer-Taler zeigen 14, 3 Silber-Beutel zeigen den richtigen Gesamtwert.

## [x] Balance

- [x] Mending Aura 1 only restores durability if below 25% max durability
- [x] Mending Aura 1 only restores durability if below 50% max durability
- der Beacon Effekt "effect_expedition" soll kein Beacon effekt mehr sein, sondern ein passiver Spieler Upgrade für die Spieler Module. Bitte bereite einen sauberen Transfer vor um keinen Deadcode zu hinterlassen.
- [x] Beim Beacon_effect "effect_stablemaster", entferne den "Path-speed" Teil des effekts. Der Effekt, dass auf spieler und Reittiere auf Dirtpathblocks schneller sind soll restlos entfernt werden.
- [x] Das Spieler Upgrade "Protection" muss generfed werden. Gibt es ein Increment über welches man das Upgrade schwächen kann? Soweit ich weiß addiert es pro Rüstungsteil ein Stufe "Protection 1", Ich würde es auf maximal "Protection 2" begrenzen und den Preis auf 60.000 Taler anheben. 

## [x] Border Radius Tooltip

- Stufe 1 - 10, wie zuvor.
- Stufe "11" wird zu "Border aufheben" und bekommt ein eigenes Icon, mit requirement von "Border Radius Stufe 10". 

## [x] Items

- Neues Contraband Item: Ein Jetpack, mit rechtsklick zu nutzen befördert es den Spieler mit einer beschleunigenden Geschwindigkeit 2-3 Sekunden (50-80 Blöcke) in die Luft. Um Fallschaden muss sich der Spieler selbst kümmern. Gedacht ist es als Hilfe um große Bäume zu fällen, eine Starthilfe für Elytras, und um aus Schluchten raus zu kommen. Kosten soll Mäßig sein (250-400 Taler pro Benutzung) Der Effekt eines Geysers wär wünschenszwert.

- [x] 🔧 Umgesetzt: `dtp:jetpack` (`JetpackItem`), 12 Ladungen × 300 Taler, 6 s Cooldown, beim Händler 10 Silberbeutel, Fundgewicht 8. Schub ist unsichtbares *Schweben* Stufe 26 für 2,5 s (rund 65 Blöcke), zünden auch in der Luft; keine Zündung unter einer Decke, in Flüssigkeiten, im Kreativflug und auf Reittieren. Geysir-Fontäne und Dampfsäule. GameTest `contraband_jetpack`. Doku: [Contraband](13-contraband.md#jetpack).

## [x] DTP Mod Icon and Logo

In dem Minecraft Menu im launche gibt es die Option Mod. Ich möchte auch das DTP in der liste von Mods auftaucht. 
- Icon: basierend auf den Talern oder dem Marktstand 
- Das soll auch in der "mods" Ansicht aus dem Client sichtbar sein.

- [x] 🔧 Umgesetzt: Gold-Taler als `dtp_logo.png` in der Jar-Wurzel (`logoFile`, `logoBlur=false` in `neoforge.mods.toml`), erzeugt von `scripts/item_textures.py`. Prism und der Mods-Bildschirm zeigen es.