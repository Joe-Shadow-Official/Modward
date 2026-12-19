// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
// Contains logic ported from Inv View, (c) RazorPlay01, MIT License: see LICENSE_InvView
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.AdminPanelMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Мягкая связь с модом Curios (аксессуары) через рефлексию: мод компилируется и работает без Curios,
 * а если Curios установлен, его слоты можно просматривать и править. Слоты Curios реализуют IItemHandlerModifiable (Forge),
 * поэтому их можно показать как обычные слоты контейнера.
 * Поддерживаются оба API: новый CuriosApi.getCuriosInventory (Curios 5.x для 1.20.1, в том числе 5.14) и старый
 * CuriosApi.getCuriosHelper().getCuriosHandler. Логика доступа (getCurios -> getStacks / getCosmeticStacks) повторяет мод Inv View
 * (c) RazorPlay01, MIT License, см. LICENSE_InvView.
 */
public final class CuriosBridge {
    public record HandlerSlot(IItemHandlerModifiable handler, int index) {}

    /** Больше слотов в одно окно не помещается (6 рядов по 9). */
    public static final int MAX_SLOTS = 54;

    private static String lastProblem = null;

    private CuriosBridge() {}

    public static boolean installed() {
        try {
            Class.forName("top.theillusivec4.curios.api.CuriosApi");
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /** Причина последней неудачи чтения слотов или null, если всё прошло без ошибок. */
    public static String lastProblem() {
        return lastProblem;
    }

    /** Слоты аксессуаров (или их косметики) игрока. Пустой список, если Curios нет, слотов нет или чтение не удалось. */
    public static List<HandlerSlot> slots(ServerPlayer player, boolean cosmetic) {
        List<HandlerSlot> out = new ArrayList<>();
        lastProblem = null;
        try {
            Object handler = resolveHandler(player);
            if (handler == null) return out; // у игрока нет Curios-данных

            Class<?> handlerType = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
            Class<?> stacksType = Class.forName("top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler");
            Map<?, ?> curios = (Map<?, ?>) handlerType.getMethod("getCurios").invoke(handler);
            Method getStacks = stacksType.getMethod(cosmetic ? "getCosmeticStacks" : "getStacks");
            for (Object stackHandler : curios.values()) {
                Object stacks = getStacks.invoke(stackHandler);
                if (stacks instanceof IItemHandlerModifiable modifiable) {
                    for (int i = 0; i < modifiable.getSlots(); i++) {
                        if (out.size() >= MAX_SLOTS) return out;
                        out.add(new HandlerSlot(modifiable, i));
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            lastProblem = e.toString();
            AdminPanelMod.LOGGER.warn("Curios bridge problem: {}", e.toString());
            out.clear();
        }
        return out;
    }

    /** Находит ICuriosItemHandler игрока: сначала новый API, затем старый (через ICuriosHelper). */
    private static Object resolveHandler(LivingEntity entity) throws ReflectiveOperationException {
        Class<?> api = Class.forName("top.theillusivec4.curios.api.CuriosApi");
        Object result;
        try {
            result = api.getMethod("getCuriosInventory", LivingEntity.class).invoke(null, entity);
        } catch (NoSuchMethodException newApiMissing) {
            Object helper = api.getMethod("getCuriosHelper").invoke(null);
            Class<?> helperType = Class.forName("top.theillusivec4.curios.api.ICuriosHelper");
            result = helperType.getMethod("getCuriosHandler", LivingEntity.class).invoke(helper, entity);
        }
        return unwrap(result);
    }

    /** В зависимости от версии метод возвращает LazyOptional (Forge) или Optional. */
    private static Object unwrap(Object result) {
        if (result instanceof LazyOptional<?> lazy) return lazy.resolve().orElse(null);
        if (result instanceof Optional<?> optional) return optional.orElse(null);
        return result;
    }
}
