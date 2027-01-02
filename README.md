<div align="center">
  <p><img src="docs/images/logo.png" alt="Obsidia icon" height="120"></p>

  [![License](https://img.shields.io/badge/License-AGPL--3.0-blue)](LICENSE)
  [![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-62B47A)](https://www.minecraft.net/)
  [![Loaders](https://img.shields.io/badge/Loaders-Fabric%20%7C%20Quilt%20%7C%20NeoForge-DBD0B4)](https://github.com/artorias-developer/obsidia/releases)
</div>

---

## What is Obsidia?

Obsidia is a collection of Minecraft mods that brings the spirit of the Middle Ages to your world. Attack and defend castles with siege weapons, capture your enemies and punish them with medieval torture devices.

## Getting started

Download the latest version to start playing, and let us know if something doesn't work as expected.

- [Download](https://github.com/artorias-developer/obsidia/releases) - get the latest version of the mod.
- [Report a bug](https://github.com/artorias-developer/obsidia/issues) - describe what went wrong so we can look into it.

> [!WARNING]
> Before posting, please search existing topics to make sure your question hasn't already been answered, and be respectful to other members of the community.

## Mods

### <img src="mods/core/common/src/main/resources/assets/obsidia_core/icon.png" alt="" height="32" align="top"> Obsidia Core

Shared library behind every Obsidia mod. It holds the code, items and features that the Obsidia mods share, so each of them stays small and they all work the same way. It does nothing on its own, so install it together with the Obsidia mods you want to play with.

Download:
  - [CurseForge](https://www.curseforge.com/minecraft/mc-mods/obsidia-core)
  - [Modrinth](https://modrinth.com/mod/obsidia-core)

---

### <img src="mods/siege/common/src/main/resources/assets/obsidia_siege/icon.png" alt="" height="32" align="top"> Obsidia Siege

Adds medieval siege weapons for attacking and defending castles. Each weapon has its own unique mechanics, and almost all of them have several types of ammo for different tactics.

Download:
  - [CurseForge](https://www.curseforge.com/minecraft/mc-mods/obsidia-siege)
  - [Modrinth](https://modrinth.com/mod/obsidia-siege)

---

### <img src="mods/torture/common/src/main/resources/assets/obsidia_torture/icon.png" alt="" height="32" align="top"> Obsidia Torture

Adds medieval torture devices for capturing, holding and punishing prisoners. Each device has its own unique mechanics, and prisoners can try to break free.

Download:
  - [CurseForge](https://www.curseforge.com/minecraft/mc-mods/obsidia-torture)
  - [Modrinth](https://modrinth.com/mod/obsidia-torture)

## FAQ

### General

<details>
<summary>Which Minecraft versions and loaders are supported?</summary>

| Minecraft | Fabric | Quilt | NeoForge | Forge |
|---|---|---|---|---|
| 1.21.1 | ✅ | ✅ | ✅ | ❌ |
| 1.20.1 | ✅ | ✅ | ❌ | ✅ |

</details>

<details>
<summary>Is there a Forge or NeoForge version?</summary>

Yes. NeoForge is supported on Minecraft 1.21.1, Forge (47.3.10 or newer) on 1.20.1. NeoForge for 1.20.1 is not supported, because AzureLib does not start on it.

</details>

<details>
<summary>What do I need to install?</summary>

Fabric Loader, Quilt Loader, NeoForge or Forge, and these mods:

- Fabric API (only on Fabric and Quilt)
- AzureLib
- Obsidia Core
- Any Obsidia mods you want to play with

Take the files made for your Minecraft version and loader.

</details>

<details>
<summary>Do I need all Obsidia mods?</summary>

No. Every mod works on its own and only needs Obsidia Core.

</details>

<details>
<summary>Which other mods does Obsidia work with?</summary>

All of these are optional:

- Mod Menu opens the settings screen.
- Jade shows the health of siege weapons and the locks of prison blocks.
- EMI and JEI show the recipes.

</details>

<details>
<summary>Can I add Obsidia to an existing world?</summary>

Yes. Obsidia does not change world generation, so you can add it at any time. If you remove a mod, its items, blocks and entities disappear from the world, so make a backup first.

</details>

<details>
<summary>How do I craft the items?</summary>

All recipes are in the recipe book, EMI and JEI. Some slots ask for several items at once, the number is shown in the slot.

</details>

<details>
<summary>Can I use Obsidia in a modpack?</summary>

Yes. Obsidia is open source under the [AGPL-3.0 license](LICENSE).

</details>

### Servers and settings

<details>
<summary>Does Obsidia work on servers?</summary>

Yes. Install the mods on both the server and every client. All gameplay logic runs on the server, so every player sees the same result.

</details>

<details>
<summary>How do I change the settings?</summary>

Open the mod in Mod Menu. There are two kinds of settings:

- Client: the hints on the screen. Every player can change them, on any server too.
- Server: health, damage, reload time, escape time and everything else that changes the game. They apply to your own worlds; a server uses its own.

Without Mod Menu, edit `config/obsidia_siege-server.json` and `config/obsidia_torture-server.json`.

</details>

<details>
<summary>How do I change the settings of a dedicated server?</summary>

Edit `config/obsidia_siege-server.json` and `config/obsidia_torture-server.json` in the folder of the server and restart it.

</details>

<details>
<summary>Can siege weapons destroy protected areas?</summary>

Shots of a player and the battering ram do not break or set fire to blocks which that player may not change, for example in spawn protection or in adventure mode. The crater size of cannon balls and boulders can be changed in the settings.

</details>

<details>
<summary>Can I hide or move the hints on the screen?</summary>

Yes, in the client settings of each mod.

</details>

<details>
<summary>The keys conflict with another mod. What can I do?</summary>

Rebind them in the controls menu. Each mod has its own category there: Obsidia Siege and Obsidia Torture.

</details>

### Obsidia Siege

<details>
<summary>How do I use a siege weapon?</summary>

1. Place the weapon and right click it to take the gunner seat.
2. Select the ammo with the mouse wheel or keys 1-4.
3. Press R to draw the weapon.
4. Aim and press F to fire.

Sneak to get off.

</details>

<details>
<summary>Can I use a siege weapon without sitting at it?</summary>

Yes, while nobody sits at it. Aim at the weapon and use the same keys:

- Hold R to draw it. It stops when you look away and goes on from the same point.
- Right click a drawn weapon with ammo or gunpowder to load it.
- Sneak and right click with an empty hand to unload it.
- Press F to fire.
- Hold E or Q to move the cloud ladder.

You can only turn and move the weapon from the gunner seat.

</details>

<details>
<summary>Why does my weapon not fire?</summary>

Draw it with R first and wait until the ring around the crosshair is full. The ammo must be in your inventory, and both cannons also need gunpowder for every shot. A red message above the hotbar says what is missing.

</details>

<details>
<summary>How do I move a siege weapon?</summary>

Hold W or S in the gunner seat and turn with the mouse. The ballista has no wheels: break it and place it somewhere else.

</details>

<details>
<summary>How do I pick a siege weapon up?</summary>

Hold the attack button on it, an axe is faster. It drops as an item together with the loaded ammo. It takes much longer while someone sits on it, and the settings can forbid it.

</details>

<details>
<summary>How do I repair a siege weapon?</summary>

Right click it with the Repair Hammer. By default each use restores 15 health. A weapon destroyed by damage does not drop, only its loaded ammo does.

</details>

<details>
<summary>How do I throw a player with the catapult?</summary>

Draw the catapult with R, then the second player right clicks it to sit in the cup. Press F to throw. Landing costs half of the current health by default; landing in water does no damage.

</details>

<details>
<summary>How do I use the battering ram?</summary>

Roll it to the wall with W, draw it with R and strike with F. It needs no ammo. By default a block breaks after three strikes.

</details>

<details>
<summary>How do I use the cloud ladder?</summary>

Take the gunner seat, roll the cart to the wall and hold E to extend the ladder or Q to retract it. Then get off and climb up.

</details>

### Obsidia Torture

<details>
<summary>How do I capture someone?</summary>

1. Hold an empty key in one hand and the Ball and Chain in the other, right click and name the lock.
2. Weaken the target to 25% of its health or less, or entangle it with a bola of the ballista.
3. Right click it with the Ball and Chain.

The health limit can be changed in the settings.

</details>

<details>
<summary>Who can be captured?</summary>

Players and humanoid mobs: zombies, skeletons, piglins, villagers, wandering traders, illagers, witches and their kinds, and also creepers. Endermen can be shackled, but do not fit into the devices. Players can be captured only where PvP is allowed, and never in creative mode.

</details>

<details>
<summary>How do I put a prisoner into a device?</summary>

Right click a shackled prisoner to lead them, then right click the cage, pillory, guillotine, gallows, burning stake or iron maiden. If the doors of the iron maiden are closed, the first click opens them. Another right click lets the prisoner go.

</details>

<details>
<summary>How do I lock a cage, a pillory, a guillotine or an iron maiden?</summary>

Right click it with an empty key and name the lock. After that a right click with this key locks and unlocks it. The gallows and the burning stake have no lock.

</details>

<details>
<summary>What is the difference between the keys?</summary>

The metal decides how hard the lock is to pick: copper is easy, iron is medium, gold is hard.

</details>

<details>
<summary>I lost the key. What now?</summary>

Pick the lock with a lockpick. A cage, pillory, guillotine or iron maiden can also be broken from outside, unless the settings forbid it.

</details>

<details>
<summary>How does lockpicking work?</summary>

Right click a lock with a lockpick. Move the mouse to tilt the pick and hold W to turn the lock. The closer you are to the right angle, the farther it turns. If it gets stuck, let go and try another angle: forcing it wears the pick out until it breaks.

</details>

<details>
<summary>I was captured. How do I get out?</summary>

- Hold Sneak for 10 seconds in a device that is not locked. On the gallows it works only until the stool is kicked away, at the stake only until it is lit.
- Pick your shackles or the lock of your cage if you have a lockpick. It does not work while your hands are held.
- Any damage or letting go of the key ends the attempt, and the next one has to wait 30 seconds.

The times can be changed in the settings.

</details>

<details>
<summary>Can a captured player leave the game to escape?</summary>

No. The shackles stay on, and a player held in a device is still in it after coming back. Only a prisoner who is being led is let go.

</details>

<details>
<summary>Can a prisoner be saved from an execution?</summary>

- A totem of undying in a hand saves from every device.
- Gallows: set the stool up again.
- Burning stake: put the fire out with a shovel or a water bucket. Fire resistance protects from it too.

</details>

<details>
<summary>How do I search a prisoner?</summary>

Aim at a prisoner who is shackled or held in a device and press R. You can take and put items.

</details>

<details>
<summary>Can I use prisoners with siege weapons?</summary>

Yes, with Obsidia Siege installed. Lead a prisoner to a drawn catapult, right click it to put them into the cup and fire.

</details>

### Help

<details>
<summary>I found a bug. Where do I report it?</summary>

Open an [issue](https://github.com/artorias-developer/obsidia/issues) and add the versions of Minecraft, the loader and the Obsidia mods, the steps to repeat the bug and the log or crash report.

</details>

<details>
<summary>I found a security problem. What should I do?</summary>

Please do not open a public issue. Report it privately as described in the [security policy](SECURITY.md).

</details>

## Donate

You can support the project and help speed up its development by making a donation to one of the crypto wallets listed below. Thank you for your interest in the project!

|                                                                    Icon                                                                     | Token  | Network         | Address                                          |
|:-------------------------------------------------------------------------------------------------------------------------------------------:|--------|-----------------|--------------------------------------------------|
| <img src="https://raw.githubusercontent.com/artorias-developer/cobalt/main/cobalt/frontend/src/assets/images/svg/usdc.svg" height="20"> | USDC   | ERC20 / BEP20   | `0x0C24ee1cDC35824390879Bd8A7235c473FCEcEDC`     |
| <img src="https://raw.githubusercontent.com/artorias-developer/cobalt/main/cobalt/frontend/src/assets/images/svg/usdc.svg" height="20"> | USDC   | SPL             | `7gUG9Xz94V7nBEdC37DD5fhH75L6qQxRmnpke19tQVZP`   |
| <img src="https://raw.githubusercontent.com/artorias-developer/cobalt/main/cobalt/frontend/src/assets/images/svg/usdt.svg" height="20"> | USDT   | ERC20 / BEP20   | `0x0C24ee1cDC35824390879Bd8A7235c473FCEcEDC`     |
| <img src="https://raw.githubusercontent.com/artorias-developer/cobalt/main/cobalt/frontend/src/assets/images/svg/usdt.svg" height="20"> | USDT   | SPL             | `7gUG9Xz94V7nBEdC37DD5fhH75L6qQxRmnpke19tQVZP`   |
| <img src="https://raw.githubusercontent.com/artorias-developer/cobalt/main/cobalt/frontend/src/assets/images/svg/usdt.svg" height="20"> | USDT   | TRC20           | `TK85QzUhftZmm3rfDreWnVi5Q5eE5t42e1`             |
| <img src="https://raw.githubusercontent.com/artorias-developer/cobalt/main/cobalt/frontend/src/assets/images/svg/btc.svg" height="20">  | BTC    | Bitcoin         | `bc1qnw605zwkz6jz23fsydxmzms7tsh7jwp2kaumjw`     |
| <img src="https://raw.githubusercontent.com/artorias-developer/cobalt/main/cobalt/frontend/src/assets/images/svg/eth.svg" height="20">  | ETH    | Ethereum        | `0x0C24ee1cDC35824390879Bd8A7235c473FCEcEDC`     |
| <img src="https://raw.githubusercontent.com/artorias-developer/cobalt/main/cobalt/frontend/src/assets/images/svg/bnb.svg" height="20">  | BNB    | BNB Smart Chain | `0x0C24ee1cDC35824390879Bd8A7235c473FCEcEDC`     |
| <img src="https://raw.githubusercontent.com/artorias-developer/cobalt/main/cobalt/frontend/src/assets/images/svg/sol.svg" height="20">  | SOL    | Solana          | `7gUG9Xz94V7nBEdC37DD5fhH75L6qQxRmnpke19tQVZP`   |
