<div align="center">
  <p><img src="docs/images/logo.png" alt="Obsidia icon" height="120"></p>

  [![License](https://img.shields.io/badge/License-AGPL--3.0-blue)](https://github.com/artorias-developer/obsidia/blob/main/LICENSE)
  [![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-62B47A)](https://www.minecraft.net/)
  [![Fabric](https://img.shields.io/badge/Loader-Fabric-DBD0B4)](https://fabricmc.net/)
</div>

---

## What is Obsidia?

Obsidia is a collection of Minecraft mods that brings the spirit of the Middle Ages to your world. Siege engines, weapons, armor, blocks and decorations - everything you need to build, defend, and destroy castles.

## Getting started

Download the latest version to start playing, and let us know if something doesn't work as expected.

- [Download](https://github.com/artorias-developer/obsidia/releases) - get the latest version of the mod.
- [Report a bug](https://github.com/artorias-developer/obsidia/issues) - describe what went wrong so we can look into it.

> [!WARNING]
> Before posting, please search existing topics to make sure your question hasn't already been answered, and be respectful to other members of the community.

## Mods

### Obsidia Core

The base of the Obsidia collection, required by every other Obsidia mod. It contains the shared content and features used across the collection: crafting materials, recipes, settings, controls and the Obsidia creative tab.

Dependencies:
  - [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) - provides the hooks the mod is built on.
  - [GeckoLib](https://www.curseforge.com/minecraft/mc-mods/geckolib) - renders and animates the models.

Integrations:
  - [EMI](https://www.curseforge.com/minecraft/mc-mods/emi) - shows Obsidia recipes and fills the crafting grid from them.
  - [JEI](https://www.curseforge.com/minecraft/mc-mods/jei) - shows Obsidia recipes and fills the crafting grid from them.

---

### Obsidia Siege

Adds siege weapons and their ammo for attacking and defending castles. Weapons are mounted, aimed and fired by the player, and their behavior can be adjusted in the settings.

Dependencies:
  - [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) - provides the hooks the mod is built on.
  - [GeckoLib](https://www.curseforge.com/minecraft/mc-mods/geckolib) - renders and animates the models.
  - Obsidia Core - provides the shared content and features of the collection.

Integrations:
  - [Mod Menu](https://www.curseforge.com/minecraft/mc-mods/modmenu) - opens the mod settings from the mods list.
  - [Jade](https://www.curseforge.com/minecraft/mc-mods/jade) - shows the health of the siege weapon you look at.

## FAQ

<details>
<summary>Which Minecraft versions are supported?</summary>

Obsidia currently supports Minecraft 1.21.1 on the Fabric loader.

</details>

<details>
<summary>Does Obsidia work on servers?</summary>

Yes. Install the mod on both the server and every client. All gameplay logic runs on the server, so every player sees the same result.

</details>

<details>
<summary>How do I use a siege weapon?</summary>

Place the weapon, right click to mount it, press R to draw it, select ammo with the mouse wheel or keys 1-4 and press F to fire. Both keys can be rebound in the controls menu under the Obsidia category.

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
