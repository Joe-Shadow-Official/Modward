# Modward: all permissions (LuckPerms)

**English** · [Русский](PERMISSIONS.ru.md)

This table is built from the code of the release. "Key" is the name in `config/adminpanel.toml`, section `[permissions]`; "Default node" is the default value. Operators (level 2+) can do everything without being granted permissions.

## Game mode

| Key | Default node | Command run by the button |
|---|---|---|
| `gm_survival` | `essentials.gamemode.survival` | `gamemode survival` |
| `gm_creative` | `essentials.gamemode.creative` | `gamemode creative` |
| `gm_adventure` | `essentials.gamemode.adventure` | `gamemode adventure` |
| `gm_spectator` | `essentials.gamemode.spectator` | `gamemode spectator` |
| `vanish` | `essentials.vanish` | `vanish` |
| `god` | `essentials.god` | `god` |

## Movement

| Key | Default node | Command run by the button |
|---|---|---|
| `fly` | `essentials.fly` | `fly` |
| `fly_speed` | `essentials.speed` | the mod's own logic |
| `walk_speed` | `essentials.speed` | the mod's own logic |

## Teleport

| Key | Default node | Command run by the button |
|---|---|---|
| `t_to` | `essentials.tp` | the mod's own logic |
| `t_here` | `essentials.tphere` | the mod's own logic |
| `t_pos` | `essentials.tppos` | the mod's own logic |
| `t_back` | `essentials.back` | `back` |

## Observation

| Key | Default node | Command run by the button |
|---|---|---|
| `rc_spectate` | `adminpanel.recon.spectate` | the mod's own logic |
| `rc_stop` | `adminpanel.recon.spectate` | `spectate stop` |
| `rc_pov` | `adminpanel.recon.spectate` | `spectate pov` |
| `rc_inv` | `adminpanel.recon.inventory` | the mod's own logic |
| `rc_echest` | `adminpanel.recon.inventory` | the mod's own logic |
| `rc_curios` | `adminpanel.recon.inventory` | the mod's own logic |
| `rc_curios_cosmetic` | `adminpanel.recon.inventory` | the mod's own logic |
| `v_bright` | `adminpanel.recon.vision` | the mod's own logic |
| `v_xray` | `adminpanel.recon.vision` | the mod's own logic |
| `v_xray_view` | `adminpanel.recon.vision` | the mod's own logic |

## Admin zone

| Key | Default node | Command run by the button |
|---|---|---|
| `az_go` | `adminpanel.az` | the mod's own logic |
| `az_back` | `adminpanel.az` | the mod's own logic |
| `az_bring` | `adminpanel.az.bring` | the mod's own logic |
| `az_return` | `adminpanel.az.bring` | the mod's own logic |

## Issuing punishments

| Key | Default node | Command run by the button |
|---|---|---|
| `p_kick` | `essentials.kick` | the mod's own logic |
| `p_ban` | `essentials.ban` | the mod's own logic |
| `p_tempban` | `essentials.tempban` | the mod's own logic |
| `p_mute` | `essentials.mute` | the mod's own logic |
| `p_warn` | `adminpanel.warn` | the mod's own logic |

## Revoking punishments

| Key | Default node | Command run by the button |
|---|---|---|
| `r_unban` | `essentials.unban` | the mod's own logic |
| `r_unmute` | `essentials.mute` | the mod's own logic |
| `r_unwarn` | `adminpanel.unwarn` | the mod's own logic |

## Standalone nodes not tied to a button

| Where | Default node | Purpose |
|---|---|---|
| `[permissions] adminChat` | `adminpanel.chat` | staff chat `/a` (read and write) |
| `[inventoryView] editPermission` | `adminpanel.recon.inventory.edit` | edit inventory contents (without it, view only) |

## Punishment immunity (`config/adminpanel.toml`, section `[exempt]`)

A player who has the node cannot be punished through the panel. For an online player the check is immediate; for an offline player the mod uses a remembered result (refreshed 2 seconds after the player joins and every 5 minutes while they are online; stored in `adminpanel/exempt.json`).

| Key | Default node | Protects against |
|---|---|---|
| `kick` | `essentials.kick.exempt` | kick |
| `ban` | `essentials.ban.exempt` | ban and tempban |
| `mute` | `essentials.mute.exempt` | mute |
| `warn` | `adminpanel.warn.exempt` | warning (and therefore the automatic ban for warnings) |

Grant the nodes to staff like this: `/lp group admin permission set adminpanel.warn.exempt true` (and the same for the others).

## Example: LuckPerms groups

```
# Helper: chat, kick, mute, warnings
/lp group helper permission set adminpanel.chat true
/lp group helper permission set essentials.kick true
/lp group helper permission set essentials.mute true
/lp group helper permission set adminpanel.warn true

# Moderator: tempban, game modes (one node per mode), teleports, observation, inventories (view only)
/lp group moder permission set essentials.tempban true
/lp group moder permission set essentials.gamemode.survival true
/lp group moder permission set essentials.gamemode.creative true
/lp group moder permission set essentials.tp true
/lp group moder permission set essentials.tphere true
/lp group moder permission set adminpanel.recon.spectate true
/lp group moder permission set adminpanel.recon.inventory true

# Administrator: ban, revoking punishments, admin zone, inventory editing, vision tools, immunity
/lp group admin permission set essentials.ban true
/lp group admin permission set essentials.unban true
/lp group admin permission set adminpanel.unwarn true
/lp group admin permission set adminpanel.az true
/lp group admin permission set adminpanel.az.bring true
/lp group admin permission set adminpanel.recon.inventory.edit true
/lp group admin permission set adminpanel.recon.vision true
/lp group admin permission set adminpanel.warn.exempt true
/lp group admin permission set essentials.ban.exempt true
/lp group admin permission set essentials.mute.exempt true
/lp group admin permission set essentials.kick.exempt true
```
