# AutoTrash (Fabric)

Russian version: see `README.ru.md`.

AutoTrash is a client-side quality-of-life mod made for mining workflow on the HollyWorld server.
It automates `/trash` usage so you can quickly dump selected block items without manual dragging every time.

## Developer

- `Kidknightik`

## Target version

- Minecraft: `1.21.11`
- Mod loader: `Fabric`
- Java: `21`

## Features

- Key `G`: opens the filter menu to choose block items for auto-dump.
- Key `V`: runs the full automatic cycle:
  1. sends `/trash` in chat
  2. waits for trash GUI to open
  3. scans your inventory
  4. moves selected block stacks into `/trash`
  5. closes the trash GUI
- Search in filter menu.
- Pagination in filter menu.
- Persistent config file with selected items.

## Performance notes

- No background inventory scanning while idle.
- Logic runs only when keys are pressed.
- Stack transfer is batched per tick.
- Includes timeout/stall protection to avoid hanging.

## Config

Config is saved automatically to:

- `config/autotrash.json`

Example:

```json
{
  "tracked_items": [
    "minecraft:stone",
    "minecraft:cobblestone"
  ]
}
```

## Requirements for building

- JDK `21`
- Gradle (`9.x` is supported by current project setup)
- Internet access for downloading dependencies

## How to compile

From project root (`C:\autotrash`):

```powershell
gradle clean
gradle build --refresh-dependencies
```

Output jar:

- `build/libs/autotrash-1.0.0.jar`

## Installation

1. Put `build/libs/autotrash-1.0.0.jar` into your Fabric `mods` folder.
2. Launch Minecraft `1.21.11` with Fabric Loader.
3. Configure keys in Controls under `AutoTrash`.
