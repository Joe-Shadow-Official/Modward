// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel;

import java.util.Optional;

/** Виды наказаний. Общий для клиента и сервера. */
public enum PunishType {
    KICK("kick", PanelAction.P_KICK, false),
    BAN("ban", PanelAction.P_BAN, false),
    TEMPBAN("tempban", PanelAction.P_TEMPBAN, true),
    MUTE("mute", PanelAction.P_MUTE, true),
    WARN("warn", PanelAction.P_WARN, false);

    private final String id;
    private final PanelAction action;
    private final boolean usesDuration;

    PunishType(String id, PanelAction action, boolean usesDuration) {
        this.id = id;
        this.action = action;
        this.usesDuration = usesDuration;
    }

    public String id() { return id; }

    /** Действие панели, определяющее право на этот вид наказания. */
    public PanelAction action() { return action; }

    public boolean usesDuration() { return usesDuration; }

    public String langKey() { return "adminpanel.punish.type." + id; }

    public static Optional<PunishType> byId(String id) {
        for (PunishType t : values()) {
            if (t.id.equals(id)) return Optional.of(t);
        }
        return Optional.empty();
    }
}
