// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** config/adminpanel.toml: узлы прав для кнопок и админ-чата. Меняются без пересборки мода. */
public final class AdminPanelConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<String> CHAT_PERMISSION;
    public static final ForgeConfigSpec.IntValue OP_LEVEL;
    public static final ForgeConfigSpec.ConfigValue<String> RECON_SPECTATE;
    public static final ForgeConfigSpec.ConfigValue<String> RECON_INVENTORY;
    public static final ForgeConfigSpec.ConfigValue<String> RECON_ENDER_CHEST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> XRAY_BLOCKS;
    public static final ForgeConfigSpec.ConfigValue<String> EXEMPT_KICK;
    public static final ForgeConfigSpec.ConfigValue<String> EXEMPT_BAN;
    public static final ForgeConfigSpec.ConfigValue<String> EXEMPT_MUTE;
    public static final ForgeConfigSpec.ConfigValue<String> EXEMPT_WARN;
    public static final ForgeConfigSpec.BooleanValue INV_VIEW_ENABLED;
    public static final ForgeConfigSpec.ConfigValue<String> INV_EDIT_PERMISSION;
    public static final ForgeConfigSpec.BooleanValue AZ_ENABLED;
    public static final ForgeConfigSpec.DoubleValue AZ_SPAWN_X;
    public static final ForgeConfigSpec.DoubleValue AZ_SPAWN_Y;
    public static final ForgeConfigSpec.DoubleValue AZ_SPAWN_Z;
    public static final ForgeConfigSpec.DoubleValue AZ_SPAWN_YAW;
    public static final ForgeConfigSpec.IntValue AZ_BORDER_RADIUS;
    public static final ForgeConfigSpec.DoubleValue AZ_BORDER_CENTER_X;
    public static final ForgeConfigSpec.DoubleValue AZ_BORDER_CENTER_Z;
    public static final ForgeConfigSpec.BooleanValue AZ_PROTECT;
    public static final ForgeConfigSpec.BooleanValue AZ_BLOCK_COMMANDS;
    public static final ForgeConfigSpec.BooleanValue SPECTATE_ENABLED;
    public static final ForgeConfigSpec.IntValue SPECTATE_COOLDOWN;
    public static final ForgeConfigSpec.BooleanValue SPECTATE_PREVENT_DANGER;
    public static final ForgeConfigSpec.DoubleValue SPECTATE_DANGER_RADIUS;
    public static final ForgeConfigSpec.DoubleValue SPECTATE_FREECAM_LIMIT;
    public static final ForgeConfigSpec.ConfigValue<String> RECON_CURIOS;
    public static final ForgeConfigSpec.ConfigValue<String> RECON_CURIOS_COSMETIC;
    public static final ForgeConfigSpec.IntValue AUTOBAN_WARNS;
    public static final ForgeConfigSpec.IntValue WARN_EXPIRE_DAYS;
    public static final ForgeConfigSpec.BooleanValue KICK_ON_WARN;
    public static final ForgeConfigSpec.ConfigValue<String> AUTOBAN_DURATION;
    public static final ForgeConfigSpec.ConfigValue<String> AUTOBAN_REASON;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DURATIONS;
    private static final Map<PanelAction, ForgeConfigSpec.ConfigValue<String>> ACTION_PERMISSIONS = new EnumMap<>(PanelAction.class);

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("Узлы прав (LuckPerms). Кнопка показывается игроку, у которого есть этот узел.",
                "Операторы видят всё без выдачи прав.").push("permissions");
        CHAT_PERMISSION = b.comment("Писать и читать админ-чат /a")
                .define("adminChat", "adminpanel.chat");
        for (PanelAction a : PanelAction.values()) {
            ACTION_PERMISSIONS.put(a, b.define(a.id(), a.defaultPermission()));
        }
        b.pop();

        b.push("punishments");
        DURATIONS = b.comment("Сроки для временного бана и мута, доступные в окне.",
                        "Формат: число + s (секунды), m (минуты), h (часы), d (дни), w (недели), mo (месяцы), y (годы). Например 30m, 12h, 7d.")
                .defineList("durations", List.of("15m", "1h", "6h", "1d", "3d", "7d", "30d"),
                        o -> o instanceof String s && s.matches("\\d{1,4}(s|m|h|d|w|mo|y)"));
        b.pop();

        b.comment("Команды для окна наблюдения. {player} заменяется ником выбранного игрока.",
                "Пустое значение отключает кнопку.").push("recon");
        RECON_SPECTATE = b.define("spectateCommand", "spectate {player}");
        RECON_INVENTORY = b.define("inventoryCommand", "view inv {player}");
        RECON_ENDER_CHEST = b.define("enderChestCommand", "view echest {player}");
        RECON_CURIOS = b.comment("Аксессуары (Curios).")
                .define("curiosCommand", "view curios {player}");
        RECON_CURIOS_COSMETIC = b.comment("Украшения аксессуаров (косметические слоты Curios).")
                .define("curiosCosmeticCommand", "view curios_cosmetic {player}");
        b.pop();

        b.comment("Иммунитет к наказаниям через панель: у кого есть узел, того нельзя кикнуть/забанить/замутить/предупредить.",
                "Для игроков онлайн проверяется сразу, для игроков НЕ в сети мод использует запомненный результат (обновляется при входе игрока",
                "и раз в 5 минут, пока он онлайн). Пустое значение отключает иммунитет этого вида.").push("exempt");
        EXEMPT_KICK = b.define("kick", "essentials.kick.exempt");
        EXEMPT_BAN = b.comment("Действует и на бан, и на временный бан.").define("ban", "essentials.ban.exempt");
        EXEMPT_MUTE = b.define("mute", "essentials.mute.exempt");
        EXEMPT_WARN = b.define("warn", "adminpanel.warn.exempt");
        b.pop();

        b.comment("Встроенный просмотр инвентарей (перенос логики Inv View, MIT). Работает, только если мод Inv View НЕ установлен.")
                .push("inventoryView");
        INV_VIEW_ENABLED = b.comment("Включить встроенный просмотр (/view и кнопки панели).")
                .define("enabled", true);
        INV_EDIT_PERMISSION = b.comment("Узел права на ПРАВКУ содержимого. Без него окно только для просмотра. Пусто = править могут все, кто может смотреть.")
                .define("editPermission", "adminpanel.recon.inventory.edit");
        b.pop();

        b.comment("X-Ray (просвет): блоки из этого списка остаются видимыми, все остальные блоки скрываются.",
                "Читается на КЛИЕНТЕ админа (из его config/adminpanel.toml). Запись: namespace:block или #namespace:tag.",
                "После правки перезайдите в игру или выключите и включите X-Ray.").push("xray");
        XRAY_BLOCKS = b.defineList("visibleBlocks",
                List.of("#forge:ores", "#forge:chests", "#forge:barrels", "minecraft:spawner"),
                o -> o instanceof String s && !s.isBlank());
        b.pop();

        b.comment("Админ-зона: отдельное измерение adminpanel:az (суперплоский мир или ваша карта).",
                "Слои плоского мира и время суток меняются в файлах датапака внутри мода или через свой датапак (см. инструкцию).")
                .push("adminZone");
        AZ_ENABLED = b.comment("Включить админ-зону (/az и раздел панели).")
                .define("enabled", true);
        AZ_SPAWN_X = b.comment("Точка появления в админ-зоне. Для плоского мира по умолчанию: поверхность на высоте -60.")
                .defineInRange("spawnX", 0.5D, -30000000.0D, 30000000.0D);
        AZ_SPAWN_Y = b.defineInRange("spawnY", -60.0D, -64.0D, 319.0D);
        AZ_SPAWN_Z = b.defineInRange("spawnZ", 0.5D, -30000000.0D, 30000000.0D);
        AZ_SPAWN_YAW = b.comment("Куда смотреть при появлении (градусы, 0 = юг).")
                .defineInRange("spawnYaw", 0.0D, -360.0D, 360.0D);
        AZ_BORDER_RADIUS = b.comment("Граница админ-зоны: половина стороны квадрата в блоках (за пределы не выйти).")
                .defineInRange("borderRadius", 48, 8, 5000);
        AZ_BORDER_CENTER_X = b.comment("Центр границы.")
                .defineInRange("borderCenterX", 0.0D, -30000000.0D, 30000000.0D);
        AZ_BORDER_CENTER_Z = b.defineInRange("borderCenterZ", 0.0D, -30000000.0D, 30000000.0D);
        AZ_PROTECT = b.comment("Игроки без права на админ-зону (приведённые на допрос) не могут ломать и ставить блоки и драться.")
                .define("protectFromNonStaff", true);
        AZ_BLOCK_COMMANDS = b.comment("Игроки без права на админ-зону не могут выполнять команды, пока находятся в ней (чтобы не телепортироваться из зоны).")
                .define("blockCommandsForNonStaff", true);
        b.pop();

        b.comment("Встроенное наблюдение (перенос логики AdminScope, MIT). Работает, только если мод AdminScope НЕ установлен.")
                .push("spectate");
        SPECTATE_ENABLED = b.comment("Включить встроенное наблюдение (/spectate и кнопки панели).")
                .define("enabled", true);
        SPECTATE_COOLDOWN = b.comment("Пауза в секундах между наблюдениями после выхода из наблюдения.")
                .defineInRange("cooldownSeconds", 30, 0, 3600);
        SPECTATE_PREVENT_DANGER = b.comment("Не давать начать наблюдение, если админ в бою или рядом враждебные мобы.")
                .define("preventInDanger", true);
        SPECTATE_DANGER_RADIUS = b.comment("Радиус проверки враждебных мобов (блоков).")
                .defineInRange("dangerRadius", 16.0D, 1.0D, 64.0D);
        SPECTATE_FREECAM_LIMIT = b.comment("Насколько далеко (блоков) можно отлететь от наблюдаемого игрока в свободной камере. 0 = без ограничения.")
                .defineInRange("freecamLimit", 30.0D, 0.0D, 500.0D);
        b.pop();

        b.push("autoBan");
        AUTOBAN_WARNS = b.comment("Сколько ДЕЙСТВУЮЩИХ предупреждений приводят к автоматическому бану (0 - выключено).",
                        "При автобане все действующие варны гасятся (остаются в истории), счёт начинается заново.")
                .defineInRange("warnThreshold", 3, 0, 20);
        KICK_ON_WARN = b.comment("Кикать игрока онлайн при получении предупреждения (чтобы он точно увидел причину и число варнов).",
                        "При автобане игрок и так выкидывается с причиной бана.")
                .define("kickOnWarn", true);
        WARN_EXPIRE_DAYS = b.comment("Через сколько дней без новых нарушений гасится один варн (0 - выключено).",
                        "Гасится самый старый действующий варн; два варна = два периода без нарушений. Новый варн обнуляет отсчёт.")
                .defineInRange("warnExpireDays", 7, 0, 365);
        AUTOBAN_DURATION = b.comment("Срок автобана (формат как у durations).")
                .define("duration", "15d", o -> o instanceof String s && s.matches("\\d{1,4}(s|m|h|d|w|mo|y)"));
        AUTOBAN_REASON = b.comment("Причина автобана. {count} - номер предупреждения в серии, {max} - порог.")
                .define("reason", "Многочисленное нарушение правил сервера ({count}/{max} варнов)");
        b.pop();

        OP_LEVEL = b.comment("Игроки с таким уровнем оператора и выше имеют доступ ко всему без выдачи прав.")
                .defineInRange("opLevel", 2, 0, 4);

        SPEC = b.build();
    }

    private AdminPanelConfig() {}

    /** Шаблон команды окна наблюдения для действия или null, если действие не шаблонное. */
    public static String reconTemplate(PanelAction action) {
        return switch (action) {
            case RC_SPECTATE -> RECON_SPECTATE.get();
            case RC_INV -> RECON_INVENTORY.get();
            case RC_ECHEST -> RECON_ENDER_CHEST.get();
            case RC_CURIOS -> RECON_CURIOS.get();
            case RC_CURIOS_COSMETIC -> RECON_CURIOS_COSMETIC.get();
            default -> null;
        };
    }

    public static String permission(PanelAction action) {
        String value = ACTION_PERMISSIONS.get(action).get();
        // Миграция: в версиях до 0.15.0 у всех режимов игры был один общий узел essentials.gamemode.
        // Если в старом конфиге он остался, используем узел конкретного режима (essentials.gamemode.<режим>).
        if ("essentials.gamemode".equals(value) && action.section() == PanelAction.Section.GAMEMODE
                && action.defaultPermission().startsWith("essentials.gamemode.")) {
            return action.defaultPermission();
        }
        return value;
    }

    /** Узел иммунитета к наказанию вида type (kick / ban / mute / warn); пустая строка отключает иммунитет. */
    public static String exemptNode(String type) {
        return switch (type) {
            case "kick" -> EXEMPT_KICK.get();
            case "ban" -> EXEMPT_BAN.get();
            case "mute" -> EXEMPT_MUTE.get();
            default -> EXEMPT_WARN.get();
        };
    }
}
