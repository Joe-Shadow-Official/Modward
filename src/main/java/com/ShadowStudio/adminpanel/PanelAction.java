// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel;

import java.util.Optional;

/**
 * Список действий панели. Общий для клиента и сервера: клиент рисует кнопки по id,
 * сервер по id находит команду и проверяет права. Клиенту команду доверять нельзя - он присылает только id.
 *
 * defaultPermission - узел права, который показывает кнопку (меняется в config/adminpanel.toml без пересборки).
 * runCommand        - что реально выполняется от имени игрока (там уже работают права самой команды).
 *
 * Чтобы добавить действие: новая строка ниже + строка в lang-файлах (adminpanel.action.<id>).
 */
public enum PanelAction {
    GM_SURVIVAL("gm_survival", Section.GAMEMODE, "essentials.gamemode.survival", "gamemode survival"),
    GM_CREATIVE("gm_creative", Section.GAMEMODE, "essentials.gamemode.creative", "gamemode creative"),
    GM_ADVENTURE("gm_adventure", Section.GAMEMODE, "essentials.gamemode.adventure", "gamemode adventure"),
    GM_SPECTATOR("gm_spectator", Section.GAMEMODE, "essentials.gamemode.spectator", "gamemode spectator"),
    /** Невидимость (команда Essentials /vanish переключает режим). */
    VANISH("vanish", Section.GAMEMODE, "essentials.vanish", "vanish"),
    /** Режим бога (команда Essentials /god переключает режим). */
    GOD("god", Section.GAMEMODE, "essentials.god", "god"),
    FLY("fly", Section.MOVEMENT, "essentials.fly", "fly"),
    /** Скорость полёта: команда собирается на сервере из аргумента (число 1-10). */
    FLY_SPEED("fly_speed", Section.MOVEMENT, "essentials.speed", null),
    /** Скорость бега (ходьбы): команда /speed walk N, число 1-10. */
    WALK_SPEED("walk_speed", Section.MOVEMENT, "essentials.speed", null),
    // Телепортация: к игроку / игрока ко мне / по координатам идут отдельным пакетом (TeleportPacket), "назад" - простая команда.
    T_TO("t_to", Section.TELEPORT, "essentials.tp", null),
    T_HERE("t_here", Section.TELEPORT, "essentials.tphere", null),
    T_POS("t_pos", Section.TELEPORT, "essentials.tppos", null),
    T_BACK("t_back", Section.TELEPORT, "essentials.back", "back"),
    // Наблюдение (recon): действия с выбранным игроком идут через ReconPacket, "выйти" и "вернуться к виду" - простые команды AdminScope.
    RC_SPECTATE("rc_spectate", Section.RECON, "adminpanel.recon.spectate", null),
    RC_STOP("rc_stop", Section.RECON, "adminpanel.recon.spectate", "spectate stop"),
    RC_POV("rc_pov", Section.RECON, "adminpanel.recon.spectate", "spectate pov"),
    RC_INV("rc_inv", Section.RECON, "adminpanel.recon.inventory", null),
    RC_ECHEST("rc_echest", Section.RECON, "adminpanel.recon.inventory", null),
    RC_CURIOS("rc_curios", Section.RECON, "adminpanel.recon.inventory", null),
    RC_CURIOS_COSMETIC("rc_curios_cosmetic", Section.RECON, "adminpanel.recon.inventory", null),
    /** Яркость: чисто клиентская функция (ночное зрение без иконки), сервер лишь разрешает показать кнопку. */
    V_BRIGHT("v_bright", Section.RECON, "adminpanel.recon.vision", null),
    /** Подсветка руд: клиентская функция (рамки вокруг руд сквозь стены), сервер лишь разрешает показать кнопку. */
    V_XRAY("v_xray", Section.RECON, "adminpanel.recon.vision", null),
    /** X-Ray (просвет): обычные блоки скрываются, руды из списка в конфиге остаются. Клиентская функция. */
    V_XRAY_VIEW("v_xray_view", Section.RECON, "adminpanel.recon.vision", null),
    // Админ-зона: все действия идут отдельным пакетом (AzPacket).
    AZ_GO("az_go", Section.AZ, "adminpanel.az", null),
    AZ_BACK("az_back", Section.AZ, "adminpanel.az", null),
    AZ_BRING("az_bring", Section.AZ, "adminpanel.az.bring", null),
    AZ_RETURN("az_return", Section.AZ, "adminpanel.az.bring", null),
    // Наказания: выполняются отдельным пакетом (PunishPacket), runCommand не используется.
    P_KICK("p_kick", Section.PUNISH, "essentials.kick", null),
    P_BAN("p_ban", Section.PUNISH, "essentials.ban", null),
    P_TEMPBAN("p_tempban", Section.PUNISH, "essentials.tempban", null),
    P_MUTE("p_mute", Section.PUNISH, "essentials.mute", null),
    P_WARN("p_warn", Section.PUNISH, "adminpanel.warn", null),
    // Снятие наказаний: отдельные пакеты (RevokeListRequestPacket / RevokePacket).
    R_UNBAN("r_unban", Section.REVOKE, "essentials.unban", null),
    R_UNMUTE("r_unmute", Section.REVOKE, "essentials.mute", null),
    R_UNWARN("r_unwarn", Section.REVOKE, "adminpanel.unwarn", null);

    public enum Section {
        GAMEMODE("gamemode"),
        MOVEMENT("movement"),
        TELEPORT("teleport"),
        RECON("recon"),
        AZ("az"),
        PUNISH("punish"),
        REVOKE("revoke");

        private final String id;

        Section(String id) { this.id = id; }

        public String langKey() { return "adminpanel.section." + id; }
    }

    private final String id;
    private final Section section;
    private final String defaultPermission;
    private final String runCommand;

    PanelAction(String id, Section section, String defaultPermission, String runCommand) {
        this.id = id;
        this.section = section;
        this.defaultPermission = defaultPermission;
        this.runCommand = runCommand;
    }

    public String id() { return id; }

    public Section section() { return section; }

    public String defaultPermission() { return defaultPermission; }

    public String runCommand() { return runCommand; }

    public String langKey() { return "adminpanel.action." + id; }

    public static Optional<PanelAction> byId(String id) {
        for (PanelAction a : values()) {
            if (a.id.equals(id)) return Optional.of(a);
        }
        return Optional.empty();
    }
}
