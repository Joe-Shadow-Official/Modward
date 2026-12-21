// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** config/adminpanel.toml: permission nodes for buttons and the staff chat. Changed without rebuilding the mod. */
public final class AdminPanelConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<String> LANGUAGE;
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

        b.push("general");
        LANGUAGE = b.comment("Language of the messages the server sends (chat, kick screens, logs): en or ru.")
                .defineInList("language", "en", List.of("en", "ru"));
        b.pop();

        b.comment("Permission nodes (LuckPerms). A button is shown to a player who has this node.",
                "Operators see everything without being granted permissions.").push("permissions");
        CHAT_PERMISSION = b.comment("Write and read the staff chat /a")
                .define("adminChat", "adminpanel.chat");
        for (PanelAction a : PanelAction.values()) {
            ACTION_PERMISSIONS.put(a, b.define(a.id(), a.defaultPermission()));
        }
        b.pop();

        b.push("punishments");
        DURATIONS = b.comment("Durations for tempban and mute available in the window.",
                        "Format: number + s (seconds), m (minutes), h (hours), d (days), w (weeks), mo (months), y (years). For example 30m, 12h, 7d.")
                .defineList("durations", List.of("15m", "1h", "6h", "1d", "3d", "7d", "30d"),
                        o -> o instanceof String s && s.matches("\\d{1,4}(s|m|h|d|w|mo|y)"));
        b.pop();

        b.comment("Commands for the Observation window. {player} is replaced with the selected player's name.",
                "An empty value disables the button.").push("recon");
        RECON_SPECTATE = b.define("spectateCommand", "spectate {player}");
        RECON_INVENTORY = b.define("inventoryCommand", "view inv {player}");
        RECON_ENDER_CHEST = b.define("enderChestCommand", "view echest {player}");
        RECON_CURIOS = b.comment("Accessories (Curios).")
                .define("curiosCommand", "view curios {player}");
        RECON_CURIOS_COSMETIC = b.comment("Cosmetic accessories (Curios cosmetic slots).")
                .define("curiosCosmeticCommand", "view curios_cosmetic {player}");
        b.pop();

        b.comment("Punishment immunity through the panel: a player who has the node cannot be kicked, banned, muted or warned.",
                "For online players the check is immediate; for OFFLINE players the mod uses a remembered result (refreshed when the player joins",
                "and every 5 minutes while they are online). An empty value disables immunity of that kind.").push("exempt");
        EXEMPT_KICK = b.define("kick", "essentials.kick.exempt");
        EXEMPT_BAN = b.comment("Applies to both ban and tempban.").define("ban", "essentials.ban.exempt");
        EXEMPT_MUTE = b.define("mute", "essentials.mute.exempt");
        EXEMPT_WARN = b.define("warn", "adminpanel.warn.exempt");
        b.pop();

        b.comment("Built-in inventory viewer (logic ported from Inv View, MIT). Works only if the Inv View mod is NOT installed.")
                .push("inventoryView");
        INV_VIEW_ENABLED = b.comment("Enable the built-in viewer (/view and the panel buttons).")
                .define("enabled", true);
        INV_EDIT_PERMISSION = b.comment("Permission node for EDITING contents. Without it the window is view-only. Empty = everyone who can view can edit.")
                .define("editPermission", "adminpanel.recon.inventory.edit");
        b.pop();

        b.comment("X-Ray (see-through): blocks from this list stay visible, all other blocks are hidden.",
                "Read on the admin's CLIENT (from their config/adminpanel.toml). Entry format: namespace:block or #namespace:tag.",
                "After editing, rejoin the game or toggle X-Ray off and on.").push("xray");
        XRAY_BLOCKS = b.defineList("visibleBlocks",
                List.of("#forge:ores", "#forge:chests", "#forge:barrels", "minecraft:spawner"),
                o -> o instanceof String s && !s.isBlank());
        b.pop();

        b.comment("Admin zone: a separate dimension adminpanel:az (a superflat world or your own map).",
                "Superflat layers and time of day are changed in the datapack files inside the mod or with your own datapack (see the instructions).")
                .push("adminZone");
        AZ_ENABLED = b.comment("Enable the admin zone (/az and the panel section).")
                .define("enabled", true);
        AZ_SPAWN_X = b.comment("Spawn point in the admin zone. For the default flat world: the surface at height -60.")
                .defineInRange("spawnX", 0.5D, -30000000.0D, 30000000.0D);
        AZ_SPAWN_Y = b.defineInRange("spawnY", -60.0D, -64.0D, 319.0D);
        AZ_SPAWN_Z = b.defineInRange("spawnZ", 0.5D, -30000000.0D, 30000000.0D);
        AZ_SPAWN_YAW = b.comment("Facing direction on arrival (degrees, 0 = south).")
                .defineInRange("spawnYaw", 0.0D, -360.0D, 360.0D);
        AZ_BORDER_RADIUS = b.comment("Admin zone border: half of the square's side in blocks (players cannot go beyond it).")
                .defineInRange("borderRadius", 48, 8, 5000);
        AZ_BORDER_CENTER_X = b.comment("Border center.")
                .defineInRange("borderCenterX", 0.0D, -30000000.0D, 30000000.0D);
        AZ_BORDER_CENTER_Z = b.defineInRange("borderCenterZ", 0.0D, -30000000.0D, 30000000.0D);
        AZ_PROTECT = b.comment("Players without the admin zone permission (brought in for a talk) cannot break or place blocks or fight.")
                .define("protectFromNonStaff", true);
        AZ_BLOCK_COMMANDS = b.comment("Players without the admin zone permission cannot run commands while inside it (so they cannot teleport out).")
                .define("blockCommandsForNonStaff", true);
        b.pop();

        b.comment("Built-in spectating (logic ported from AdminScope, MIT). Works only if the AdminScope mod is NOT installed.")
                .push("spectate");
        SPECTATE_ENABLED = b.comment("Enable built-in spectating (/spectate and the panel buttons).")
                .define("enabled", true);
        SPECTATE_COOLDOWN = b.comment("Pause in seconds between spectating sessions after leaving one.")
                .defineInRange("cooldownSeconds", 30, 0, 3600);
        SPECTATE_PREVENT_DANGER = b.comment("Do not allow starting to spectate if the admin is in combat or hostile mobs are nearby.")
                .define("preventInDanger", true);
        SPECTATE_DANGER_RADIUS = b.comment("Radius for the hostile mob check (blocks).")
                .defineInRange("dangerRadius", 16.0D, 1.0D, 64.0D);
        SPECTATE_FREECAM_LIMIT = b.comment("How far (blocks) you can fly from the spectated player in free camera. 0 = no limit.")
                .defineInRange("freecamLimit", 30.0D, 0.0D, 500.0D);
        b.pop();

        b.push("autoBan");
        AUTOBAN_WARNS = b.comment("How many ACTIVE warnings lead to an automatic ban (0 = off).",
                        "On an auto-ban all active warnings are used up (they stay in the history) and the count starts over.")
                .defineInRange("warnThreshold", 3, 0, 20);
        KICK_ON_WARN = b.comment("Kick an online player when they receive a warning (so they certainly see the reason and the number of warnings).",
                        "On an auto-ban the player is disconnected with the ban reason anyway.")
                .define("kickOnWarn", true);
        WARN_EXPIRE_DAYS = b.comment("After how many days without new violations one warning expires (0 = off).",
                        "The oldest active warning expires; two warnings = two periods without violations. A new warning resets the countdown.")
                .defineInRange("warnExpireDays", 7, 0, 365);
        AUTOBAN_DURATION = b.comment("Auto-ban duration (same format as durations).")
                .define("duration", "15d", o -> o instanceof String s && s.matches("\\d{1,4}(s|m|h|d|w|mo|y)"));
        AUTOBAN_REASON = b.comment("Auto-ban reason. {count} is the warning number in the series, {max} is the threshold.")
                .define("reason", "Repeated rule violations ({count}/{max} warnings)");
        b.pop();

        OP_LEVEL = b.comment("Players with this operator level or higher have access to everything without being granted permissions.")
                .defineInRange("opLevel", 2, 0, 4);

        SPEC = b.build();
    }

    private AdminPanelConfig() {}

    /** Command template of the Observation window for the action, or null if the action has no template. */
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
        // Migration: before version 0.15.0 all game modes shared one node, essentials.gamemode.
        // If it is still in an old config, use the node of the specific mode (essentials.gamemode.<mode>).
        if ("essentials.gamemode".equals(value) && action.section() == PanelAction.Section.GAMEMODE
                && action.defaultPermission().startsWith("essentials.gamemode.")) {
            return action.defaultPermission();
        }
        return value;
    }

    /** Immunity node for the punishment kind type (kick / ban / mute / warn); an empty string disables immunity. */
    public static String exemptNode(String type) {
        return switch (type) {
            case "kick" -> EXEMPT_KICK.get();
            case "ban" -> EXEMPT_BAN.get();
            case "mute" -> EXEMPT_MUTE.get();
            default -> EXEMPT_WARN.get();
        };
    }
}
