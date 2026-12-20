# Changelog

Alle nennenswerten Änderungen an DTP. Format nach [Keep a Changelog](https://keepachangelog.com/de/1.1.0/),
Versionen nach [Semantic Versioning](https://semver.org/lang/de/).

Der Abschnitt zur Version eines Tags (`vX.Y.Z` → `## [X.Y.Z]`) wird beim Release als Release-Text übernommen.
Fehlt er, bricht der Release ab. Vor dem Taggen also `## [Unreleased]` in `## [X.Y.Z] - JJJJ-MM-TT`
umbenennen und darüber einen neuen, leeren `## [Unreleased]`-Abschnitt anlegen.

## [Unreleased]

### Added

### Changed

- Market Rail stops like the Market Switch


### Fixed

## [6.0.0] - 2026-12-20

### Added

- New Block: Market Switch
    - Sorts chest minecarts by the item on an adjacent Market Scale
    - Minecarts carrying that item turn off, all others go straight on
    - Every minecart stops briefly and leaves at the same speed
- New Block: Market Rail
    - Chest minecarts parked on it count as Trade Chests
    - Stops minecarts, sends them off again when powered or emptied
    - Empty minecarts stop briefly and carry on
- New Block: Milking Stand
    - Milks cows in front of it, once every 60 seconds per cow
    - Hopper-friendly
- New Item: Jetpack
    - Ascend fast, fall faster
- Blackmarket Trader 
    - fights back
- Taler show their value in the tooltip
- Lift Border: separated final step after Border Radius 10
- DTP has now a logo in the mod list
- Trade Chests and Milking Stand work with pipes from other mods (untested)

### Changed

- Beacon Effect "Expedition Prep" is now a Playermodule
- Beacon Effect "Stablemaster": path speed bonus removed
- Beacon Effect "Mending Aura"
    - Only repairs items that are nearly broken
- Playermodule "Protection"
    - Increased price
    - Reduced Protection enchantments
- Playermodule "Fishing Net" can also catch Squids now
- Mining, tree felling, farming and fishing drops land at your feet
- Hoe harvest also picks fully grown Sweet Berries
- Workshop: modules and skills shown in separate rows
- Contracts no longer repeat back to back
- Blackmarket Trader no longer repeats the previous trader's offers
- Armor Contracts prioritizes varied protection types
- "Merchant goods" marker only on relevant goods
- Beacon effects shown in their own HUD row
- Module HUD shows all equipped modules and hides with F1 for better Screenshots
- Changed Gun-holding Position.

### Fixed

- "Quick Recovery" event could occur twice in a row
- Music disc "Bounce" was missing from the market
