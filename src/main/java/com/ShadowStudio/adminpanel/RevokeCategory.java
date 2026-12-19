// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel;

import java.util.Optional;

/** Категории списков для снятия наказаний. Общий для клиента и сервера. */
public enum RevokeCategory {
    BAN("ban", PanelAction.R_UNBAN),
    MUTE("mute", PanelAction.R_UNMUTE),
    WARN("warn", PanelAction.R_UNWARN);

    private final String id;
    private final PanelAction action;

    RevokeCategory(String id, PanelAction action) {
        this.id = id;
        this.action = action;
    }

    public String id() { return id; }

    /** Действие панели, определяющее право на эту категорию. */
    public PanelAction action() { return action; }

    public String langKey() { return "adminpanel.revoke.cat." + id; }

    public static Optional<RevokeCategory> byId(String id) {
        for (RevokeCategory c : values()) {
            if (c.id.equals(id)) return Optional.of(c);
        }
        return Optional.empty();
    }
}
