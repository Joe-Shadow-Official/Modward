# 📋 Changelog
 
## [1.0.1] · unreleased

### 🇬🇧 English

**Added**
- All server messages (chat, kick and ban screens, diagnostics output, example rules) are translated into English and Russian
- New option `general.language` in `config/adminpanel.toml` (`en` or `ru`)

**Changed**
- Default language of server messages is English; set `language = "ru"` to keep Russian
- Config comments and default texts are now in English

### 🇷🇺 Русский

**Добавлено**
- Все сообщения сервера (чат, экраны кика и бана, вывод диагностики, примеры правил) переведены на английский и русский
- Новый параметр `general.language` в `config/adminpanel.toml` (`en` или `ru`)

**Изменено**
- Язык сообщений сервера по умолчанию английский; чтобы установить русский, укажите `language = "ru"`
- Комментарии и тексты в конфиге, теперь по умолчанию на английском языке

---

## [1.0.0] · released

First public release. / Первый публичный релиз.

### 🇬🇧 English

**Added**
- Staff panel on the **K** key with permission-based buttons
- Game mode, vanish, god mode, flight and speed controls
- Teleport tools
- Spectating, inventory, ender chest and Curios viewer and editor
- Fullbright, ore outlines and see-through view
- Admin zone dimension
- Kick, ban, tempban, mute and warn, plus revoke lists
- Warning expiry and automatic ban
- Staff chat, audit log, punishment immunity

### 🇷🇺 Русский

**Добавлено**
- Панель персонала по клавише **K**, кнопки по правам
- Режимы игры, невидимость, режим бога, полёт и скорость
- Телепортация
- Наблюдение, просмотр и правка инвентаря, эндер-сундука и Curios
- Яркость, рамки вокруг руд и просвет
- Измерение админ-зоны
- Кик, бан, тембан, мут и варн, списки для снятия наказаний
- Погашение предупреждений и автобан
- Админ-чат, журнал действий, иммунитет к наказаниям

---

## Pre-release history (0.x)

These builds were used internally during development and were not published.

- **0.15.0**: game modes use separate permission nodes; the automatic ban is recorded as issued by the moderator who gave the last warning; punishment immunity, also for offline players; nickname field for offline players in the Observation window
- **0.14.1**: fixed the Curios accessories viewer
- **0.14.0**: Java package renamed to `com.ShadowStudio.adminpanel`; vanish and god mode buttons
- **0.13.0**: built-in inventory viewer: inventory, ender chest, Curios and cosmetic Curios, online and offline (logic ported from Inv View)
- **0.12.0**: real fullbright
- **0.11.0**: see-through X-Ray view with a block list in the config; Embeddium and Sodium support
- **0.10.0**: admin zone dimension with `/az`, `/az back`, `/az bring`, `/az return`, its own border and protection
- **0.9.0**: ore outlines (off, all, valuable only); kick on warning
- **0.8.0**: warnings are expired instead of deleted, with statuses, expiry after 7 days and an automatic 15-day ban at 3 active warnings; history with `/warns`
- **0.7.0**: built-in spectating (logic ported from AdminScope)
- **0.6.1**: accessories and cosmetic accessories buttons
- **0.6.0**: Observation section: spectating, inventories, brightness
- **0.4.x to 0.5.x**: teleport section, walk speed slider, ban and mute lists that also read data from plugins
- **0.3.0**: Revoke section with lists of bans, mutes and warnings, search, multi-select and confirmation
- **0.2.1**: automatic ban for warnings, fly speed slider with an Apply button, rules list
- **0.2.0**: sectioned window; kick, ban, tempban, mute and warn with multi-select, offline nicknames and rule presets
- **0.1.x**: first prototype: game mode and flight buttons


---

## История разработки (0.x)

Эти сборки использовались внутри при разработке и не публиковались.

- **0.15.0**: режимы игры по отдельным узлам; автобан записывается от имени модератора, выдавшего последний варн; иммунитет к наказаниям, в том числе для игроков не в сети; поле ника игрока не в сети в окне «Наблюдение»
- **0.14.1**: исправлен просмотр аксессуаров Curios
- **0.14.0**: Java-пакет переименован в `com.ShadowStudio.adminpanel`; кнопки невидимости и режима бога
- **0.13.0**: встроенный просмотр инвентарей: инвентарь, эндер-сундук, Curios и косметика Curios, в сети и не в сети (логика перенесена из Inv View)
- **0.12.0**: настоящая яркость
- **0.11.0**: X-Ray «просвет» со списком блоков в конфиге; поддержка Embeddium и Sodium
- **0.10.0**: измерение админ-зоны: `/az`, `/az back`, `/az bring`, `/az return`, своя граница и защита
- **0.9.0**: подсветка руд (выкл, все, ценные); кик при получении варна
- **0.8.0**: предупреждения гасятся, а не удаляются, со статусами, погашением через 7 дней и автобаном на 15 дней при 3 действующих; история `/warns`
- **0.7.0**: встроенное наблюдение (логика перенесена из AdminScope)
- **0.6.1**: кнопки «Аксессуары» и «Украшения аксессуаров»
- **0.6.0**: раздел «Наблюдение»: наблюдение, инвентари, яркость
- **0.4.x–0.5.x**: раздел «Телепортация», ползунок скорости бега, списки банов и мутов с данными из плагинов
- **0.3.0**: раздел «Снятие наказаний» со списками банов, мутов и варнов, поиском, мультивыбором и подтверждением
- **0.2.1**: автобан за варны, ползунок скорости полёта с кнопкой «Применить», список правил
- **0.2.0**: окно с разделами; кик, бан, тембан, мут и варн с мультивыбором, офлайн-никами и пунктами правил
- **0.1.x**: первый прототип: кнопки режимов игры и полёта
