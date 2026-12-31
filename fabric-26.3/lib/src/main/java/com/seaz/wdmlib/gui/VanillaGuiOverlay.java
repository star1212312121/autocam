package com.seaz.wdmlib.gui;

import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

/** The game's own parts of the HUD, by their names in Forge. */
public enum VanillaGuiOverlay {
    CROSSHAIR(VanillaHudElements.CROSSHAIR),
    HOTBAR(VanillaHudElements.HOTBAR),
    PLAYER_HEALTH(VanillaHudElements.HEALTH_BAR),
    ARMOR_LEVEL(VanillaHudElements.ARMOR_BAR),
    FOOD_LEVEL(VanillaHudElements.FOOD_BAR),
    AIR_LEVEL(VanillaHudElements.AIR_BAR),
    EXPERIENCE_BAR(VanillaHudElements.INFO_BAR),
    ITEM_NAME(VanillaHudElements.HELD_ITEM_TOOLTIP),
    POTION_ICONS(VanillaHudElements.MOB_EFFECTS),
    BOSS_EVENT_PROGRESS(VanillaHudElements.BOSS_BAR),
    SCOREBOARD(VanillaHudElements.SCOREBOARD),
    RECORD_OVERLAY(VanillaHudElements.OVERLAY_MESSAGE),
    TITLE_TEXT(VanillaHudElements.TITLE_AND_SUBTITLE),
    CHAT_PANEL(VanillaHudElements.CHAT),
    PLAYER_LIST(VanillaHudElements.PLAYER_LIST);

    private final Identifier id;

    VanillaGuiOverlay(Identifier id) {
        this.id = id;
    }

    public Identifier id() {
        return id;
    }
}
