package me.mortaldev.crusaders.modules.classes.trait;

import org.bukkit.event.Listener;

/**
 * A marker interface for Abilities and Passives that need their Bukkit event listeners registered.
 * This helps in identifying and registering them centrally on plugin startup.
 */
public interface Listen extends Listener {}
