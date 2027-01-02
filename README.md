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

Yes. NeoForge (21.1.166 or newer) is supported on Minecraft 1.21.1, Forge (47.3.10 or newer) on 1.20.1. NeoForge for 1.20.1 is not supported, because AzureLib does not start on it.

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
<summary>How do I learn to play with the mods?</summary>

Read the guide book of the mod, the first item in its tab of the creative inventory. It describes every item and mechanic, with models, recipes and your current keys. In the game, hints on the screen show what each key does.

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
