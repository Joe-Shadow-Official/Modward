// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import com.ShadowStudio.adminpanel.PanelAction;

import java.util.List;
import java.util.Set;

/** Что сервер разрешил этому игроку (приходит в PanelStatePacket) и данные для окон. */
public record PanelContext(Set<String> allowed, List<String> rules, List<String> durations) {
    public boolean has(PanelAction action) {
        return allowed.contains(action.id());
    }

    public boolean hasSection(PanelAction.Section section) {
        for (PanelAction a : PanelAction.values()) {
            if (a.section() == section && has(a)) return true;
        }
        return false;
    }
}
