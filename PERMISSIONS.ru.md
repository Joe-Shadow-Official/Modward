# Modward: все права (LuckPerms)

[English](PERMISSIONS.md) · **Русский**

Таблица собрана из кода версии. «Ключ» — имя в `config/adminpanel.toml`, раздел `[permissions]`; «Узел» — значение по умолчанию. Операторы (уровень 2+) могут всё без выдачи прав.


## Режим игры

| Ключ | Узел по умолчанию | Команда, которую запускает кнопка |
|---|---|---|
| `gm_survival` | `essentials.gamemode.survival` | gamemode survival |
| `gm_creative` | `essentials.gamemode.creative` | gamemode creative |
| `gm_adventure` | `essentials.gamemode.adventure` | gamemode adventure |
| `gm_spectator` | `essentials.gamemode.spectator` | gamemode spectator |
| `vanish` | `essentials.vanish` | vanish |
| `god` | `essentials.god` | god |

## Передвижение

| Ключ | Узел по умолчанию | Команда, которую запускает кнопка |
|---|---|---|
| `fly` | `essentials.fly` | fly |
| `fly_speed` | `essentials.speed` | своя логика мода |
| `walk_speed` | `essentials.speed` | своя логика мода |

## Телепортация

| Ключ | Узел по умолчанию | Команда, которую запускает кнопка |
|---|---|---|
| `t_to` | `essentials.tp` | своя логика мода |
| `t_here` | `essentials.tphere` | своя логика мода |
| `t_pos` | `essentials.tppos` | своя логика мода |
| `t_back` | `essentials.back` | back |

## Наблюдение

| Ключ | Узел по умолчанию | Команда, которую запускает кнопка |
|---|---|---|
| `rc_spectate` | `adminpanel.recon.spectate` | своя логика мода |
| `rc_stop` | `adminpanel.recon.spectate` | spectate stop |
| `rc_pov` | `adminpanel.recon.spectate` | spectate pov |
| `rc_inv` | `adminpanel.recon.inventory` | своя логика мода |
| `rc_echest` | `adminpanel.recon.inventory` | своя логика мода |
| `rc_curios` | `adminpanel.recon.inventory` | своя логика мода |
| `rc_curios_cosmetic` | `adminpanel.recon.inventory` | своя логика мода |
| `v_bright` | `adminpanel.recon.vision` | своя логика мода |
| `v_xray` | `adminpanel.recon.vision` | своя логика мода |
| `v_xray_view` | `adminpanel.recon.vision` | своя логика мода |

## Админ-зона

| Ключ | Узел по умолчанию | Команда, которую запускает кнопка |
|---|---|---|
| `az_go` | `adminpanel.az` | своя логика мода |
| `az_back` | `adminpanel.az` | своя логика мода |
| `az_bring` | `adminpanel.az.bring` | своя логика мода |
| `az_return` | `adminpanel.az.bring` | своя логика мода |

## Выдача наказаний

| Ключ | Узел по умолчанию | Команда, которую запускает кнопка |
|---|---|---|
| `p_kick` | `essentials.kick` | своя логика мода |
| `p_ban` | `essentials.ban` | своя логика мода |
| `p_tempban` | `essentials.tempban` | своя логика мода |
| `p_mute` | `essentials.mute` | своя логика мода |
| `p_warn` | `adminpanel.warn` | своя логика мода |

## Снятие наказаний

| Ключ | Узел по умолчанию | Команда, которую запускает кнопка |
|---|---|---|
| `r_unban` | `essentials.unban` | своя логика мода |
| `r_unmute` | `essentials.mute` | своя логика мода |
| `r_unwarn` | `adminpanel.unwarn` | своя логика мода |

## Отдельные узлы, не привязанные к кнопке

| Где | Узел по умолчанию | Для чего |
|---|---|---|
| `[permissions] adminChat` | `adminpanel.chat` | админ-чат `/a` (писать и читать) |
| `[inventoryView] editPermission` | `adminpanel.recon.inventory.edit` | править содержимое инвентарей (без него только просмотр) |

## Иммунитет к наказаниям (`config/adminpanel.toml`, раздел `[exempt]`)

У кого есть узел, того нельзя наказать через панель. Игрок онлайн проверяется сразу; для игрока НЕ в сети мод использует запомненный результат (обновляется через 2 секунды после входа и раз в 5 минут, пока игрок онлайн; хранится в `adminpanel/exempt.json`).

| Ключ | Узел по умолчанию | От чего защищает |
|---|---|---|
| `kick` | `essentials.kick.exempt` | кик |
| `ban` | `essentials.ban.exempt` | бан и временный бан |
| `mute` | `essentials.mute.exempt` | мут |
| `warn` | `adminpanel.warn.exempt` | предупреждение (а значит и автобан за варны) |

Нужные узлы выдавайте персоналу так: `/lp group admin permission set adminpanel.warn.exempt true` (и так же для остальных).

## Пример: группы LuckPerms

```
# Хелпер: чат, кик, мут, варны
/lp group helper permission set adminpanel.chat true
/lp group helper permission set essentials.kick true
/lp group helper permission set essentials.mute true
/lp group helper permission set adminpanel.warn true

# Модератор: тембан, режимы игры (по одному узлу на режим), телепорты, наблюдение, инвентари (просмотр)
/lp group moder permission set essentials.tempban true
/lp group moder permission set essentials.gamemode.survival true
/lp group moder permission set essentials.gamemode.creative true
/lp group moder permission set essentials.tp true
/lp group moder permission set essentials.tphere true
/lp group moder permission set adminpanel.recon.spectate true
/lp group moder permission set adminpanel.recon.inventory true

# Администратор: бан, снятие наказаний, админ-зона, правка инвентарей, инструменты наблюдения, иммунитет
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
