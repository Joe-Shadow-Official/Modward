<div align="center">

# 🛡️ Modward

**Staff Toolkit: a moderation panel for Minecraft servers. One key, every tool.**

![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-62B47A?style=for-the-badge)
![Forge](https://img.shields.io/badge/Forge-47.x-DF6E2F?style=for-the-badge)
![Side](https://img.shields.io/badge/Side-Client%20%2B%20Server-5865F2?style=for-the-badge)
![License](https://img.shields.io/badge/License-GPL--3.0--or--later-blue?style=for-the-badge)

**English** · [Русский](README.ru.md)

</div>

---

Modward puts everyday staff work into a single in-game window. Press **K** and you see only the buttons your rank allows. Every request is checked again on the server.

<!-- Screenshots: add docs/main.png and docs/recon.png, then uncomment
<div align="center"><img src="docs/main.png" width="48%"> <img src="docs/recon.png" width="48%"></div>
-->

## ✨ Features

| | Section | What you get |
|---|---|---|
| 🎮 | **Game mode** | All four modes, vanish, god mode |
| 🕊️ | **Movement** | Flight, fly and walk speed sliders |
| 🧭 | **Teleport** | To a player, player to you, by coordinates, back |
| 👁️ | **Observation** | Spectate a player, view and edit inventory, ender chest and Curios (online or offline) |
| 🔦 | **Vision tools** | Fullbright, ore outlines, see-through view (adapted for Embeddium) |
| 🏝️ | **Admin zone** | A separate dimension for private talks with players |
| ⚖️ | **Punishments** | Kick, ban, tempban, mute, warn, with multi-select and rule presets |
| ♻️ | **Revoking** | Lists of bans, mutes and warnings |
| 📝 | **Team tools** | Staff chat, audit log, punishment immunity |

**Warnings** expire after 7 days without violations. Three active warnings give an automatic 15-day ban. Both values are configurable.

## 📦 Requirements

- Minecraft **1.20.1**, Forge **47.x**
- **Recommended:** a Forge + Bukkit hybrid server (tested on Arclight 1.20.1) with **LuckPerms** and **EssentialsX**. Together they unlock the mod's full potential.
- Optional: **Curios** (accessory slots), **Embeddium** (supported by the see-through view)

> Without them the core still works: spectating, inventory viewer, admin zone, staff chat, warnings, kick and ban. On plain Forge only operators can use the panel. Vanish, god mode, flight, speed, `/back`, tempban, mute and the automatic ban need EssentialsX.

## 🚀 Installation

1. Put the jar into the server's `mods` folder.
2. Put the same jar into the staff members' client `mods` folder.
3. Grant permissions (see below) and press **K**.

## ⌨️ Commands

| Command | Purpose |
|---|---|
| `/a <message>` | Staff chat |
| `/az`, `/az back` | Enter or leave the admin zone |
| `/az bring <player>`, `/az return <player>` | Bring a player in or send them back |
| `/warns <player>` | Warning history |
| `/spectate <player>` | Spectate (unless AdminScope is installed) |
| `/view inv <player>` | Open inventory (unless Inv View is installed) |

## 🔑 Permissions

Operators (level 2+) have access to everything. Full list: [PERMISSIONS.md](PERMISSIONS.md).

<details>
<summary><b>Example LuckPerms setup</b></summary>

```
/lp group helper permission set adminpanel.chat true
/lp group helper permission set essentials.kick true
/lp group helper permission set essentials.mute true
/lp group helper permission set adminpanel.warn true

/lp group moder permission set essentials.tempban true
/lp group moder permission set essentials.tp true
/lp group moder permission set adminpanel.recon.spectate true
/lp group moder permission set adminpanel.recon.inventory true

/lp group admin permission set essentials.ban true
/lp group admin permission set adminpanel.az true
/lp group admin permission set adminpanel.recon.inventory.edit true
/lp group admin permission set adminpanel.recon.vision true
```

</details>

## ⚙️ Configuration

- `config/adminpanel.toml`: permission nodes, durations, warnings, admin zone, spectating
- `config/adminpanel-rules.json`: your rule list for punishment reasons

## 🌍 Languages

The panel window and all server messages (chat, kick screens, diagnostics) are available in **English** and **Russian**. The window follows the game language of each player. Server messages use one language for the whole server: set `language` in `config/adminpanel.toml` (`"en"` by default, `"ru"` for Russian).

## ⚠️ Intended use

This is a **tool for server staff**. Vision tools are meant for moderation and are shown only to players who have the permission on the server.

## 📜 License and credits

[GPL-3.0-or-later](LICENSE) © 2026 Joe-Shadow-Official (ShadowStudio)

Includes logic ported from **AdminScope** (Abdo9616, MIT) and **Inv View** (RazorPlay01, MIT). Details in [THIRD_PARTY.md](THIRD_PARTY.md).
