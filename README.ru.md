<div align="center">

# 🛡️ Modward

**Staff Toolkit: панель модерации для персонала Minecraft-сервера. Одна клавиша, все инструменты.**

![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-62B47A?style=for-the-badge)
![Forge](https://img.shields.io/badge/Forge-47.x-DF6E2F?style=for-the-badge)
![Side](https://img.shields.io/badge/Side-Client%20%2B%20Server-5865F2?style=for-the-badge)
![License](https://img.shields.io/badge/License-GPL--3.0--or--later-blue?style=for-the-badge)

[English](README.md) · **Русский**

</div>

---

Modward собирает ежедневную работу персонала в одном игровом окне. Нажмите **K**, и вы увидите только те кнопки, которые разрешены вашему рангу. Сервер перепроверяет каждый запрос.

<!-- Скриншоты: добавьте docs/main.png и docs/recon.png и раскомментируйте
<div align="center"><img src="docs/main.png" width="48%"> <img src="docs/recon.png" width="48%"></div>
-->

## ✨ Возможности

| | Раздел | Что внутри |
|---|---|---|
| 🎮 | **Режим игры** | Все четыре режима, невидимость, режим бога |
| 🕊️ | **Передвижение** | Полёт, ползунки скорости полёта и бега |
| 🧭 | **Телепортация** | К игроку, игрока к себе, по координатам, назад |
| 👁️ | **Наблюдение** | Камера на игроке, просмотр и правка инвентаря, эндер-сундука и Curios (в сети и не в сети) |
| 🔦 | **Инструменты зрения** | Яркость, рамки вокруг руд, просвет (адаптировано под Embeddium) |
| 🏝️ | **Админ-зона** | Отдельное измерение для разговора с игроком |
| ⚖️ | **Наказания** | Кик, бан, тембан, мут, варн, выбор нескольких игроков и пункты правил |
| ♻️ | **Снятие наказаний** | Списки банов, мутов и варнов |
| 📝 | **Для команды** | Админ-чат, журнал действий, иммунитет |

**Предупреждения** гасятся за 7 дней без нарушений. Три действующих дают автобан на 15 дней. Оба значения настраиваются.

## 📦 Требования

- Minecraft **1.20.1**, Forge **47.x**
- **Рекомендуется:** гибридный сервер Forge + Bukkit (проверено на Arclight 1.20.1) с **LuckPerms** и **EssentialsX**. Вместе они раскрывают весь потенциал мода.
- По желанию: **Curios** (слоты аксессуаров), **Embeddium** (поддерживается просветом)

> Без них основа работает: наблюдение, просмотр инвентарей, админ-зона, админ-чат, варны, кик и бан. На чистом Forge панель доступна только операторам. Невидимость, режим бога, полёт, скорость, `/back`, тембан, мут и автобан требуют EssentialsX.

## 🚀 Установка

1. Положите jar в папку `mods` сервера.
2. Положите тот же jar в `mods` на клиентах персонала.
3. Выдайте права (см. ниже) и нажмите **K**.

## ⌨️ Команды

| Команда | Что делает |
|---|---|
| `/a <сообщение>` | Админ-чат |
| `/az`, `/az back` | Войти в админ-зону или вернуться |
| `/az bring <ник>`, `/az return <ник>` | Привести игрока или вернуть его |
| `/warns <ник>` | История предупреждений |
| `/spectate <ник>` | Наблюдение (если не стоит AdminScope) |
| `/view inv <ник>` | Инвентарь (если не стоит Inv View) |

## 🔑 Права

Операторам (уровень 2+) доступно всё. Полный список: [PERMISSIONS.ru.md](PERMISSIONS.ru.md).

<details>
<summary><b>Пример настройки LuckPerms</b></summary>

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

## ⚙️ Настройка

- `config/adminpanel.toml`: узлы прав, сроки, предупреждения, админ-зона, наблюдение
- `config/adminpanel-rules.json`: ваши пункты правил для причин наказаний

## 🌍 Языки

Окно панели и все сообщения сервера (чат, экраны отключения, диагностика) доступны на **русском** и **английском**. Окно следует языку игры каждого игрока. Сообщения сервера идут на одном языке для всего сервера: он задаётся ключом `language` в `config/adminpanel.toml` (`"en"` по умолчанию, `"ru"` для русского).

## ⚠️ Назначение

Это **инструмент персонала сервера**. Инструменты зрения нужны для модерации и показываются только тем, у кого есть право на сервере.

## 📜 Лицензия и авторы

[GPL-3.0-or-later](LICENSE) © 2026 Joe-Shadow-Official (ShadowStudio)

Использована перенесённая логика **AdminScope** (Abdo9616, MIT) и **Inv View** (RazorPlay01, MIT). Подробности в [THIRD_PARTY.md](THIRD_PARTY.md).
