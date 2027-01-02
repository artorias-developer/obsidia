# Changelog

One section per version of the mod (`## <mod_version>`); it becomes the changelog of that version on Modrinth and
CurseForge.

## 1.4.0

- Hints on the screen no longer cover other parts of the interface; a long one goes on in a new line.
- Guide books for the mods in the API.
- Letter keys in hints and guide books are always named in Latin letters, not in a mix with those of another keyboard layout.
- Players with bound hands in the API.
- Seats in the API that the view of a player moves to smoothly.
- Forge 1.20.1: the game no longer crashes on start on Forge older than 47.4.
- The oldest supported loaders are checked: NeoForge 21.1.166, Forge 47.3.10, Fabric Loader 0.17.3 (1.21.1) and 0.16.0 (1.20.1), Quilt Loader 0.30.0 (1.21.1) and 0.26.4 (1.20.1).

## 1.3.0

- NeoForge support on Minecraft 1.21.1, and Forge support on Minecraft 1.20.1.
- The mods in the creative tab, its sub-tabs and the controls menu always follow the same order.
- Items with several colours take one slot in the creative tab: the colours change every second, a right click opens all of them.

## 1.2.1

- Less work per frame when several weapons or devices with moving ropes are in view.

## 1.2.0

- Hints on the screen for the keys of Obsidia mods.
- Settings are split into client and server ones; each player can change the client ones for themselves on any server.
- Messages of Obsidia mods are shown above the window of an open inventory or container instead of behind it.
- Sub-tabs in the Obsidia creative tab: all items or the items of one Obsidia mod, with the name of the mod as the title.
- A separate category for the keys of each mod in the controls menu, the categories of all Obsidia mods one after another.
- Block entities, blocks and their renderers in the API.
- Entity data saved with the entity in the API.
- Passengers that cannot get off by sneaking, vehicles with a seat other mods can use, packets from the server, failure messages and menus in the API.
- Ropes of models that keep the density of their texture while they stretch, shorten or run over a drum, in the API.
- Turning things with the mouse at the speed of the mouse sensitivity setting, in the API.
- A tag of effects that bind the legs, which other mods can take off.
- Settings screens can apply changed settings to what already exists in the world.
- The file of the server settings is now `config/<mod id>-server.json`; the old `config/<mod id>.json` is renamed by itself.
- The settings are no longer lost when the game stops while saving them.
- Smooth easing of movements in the API.
- No more data fixer errors in the log when the game starts.

## 1.1.0

- Quilt support.

## 1.0.0

- First release.
