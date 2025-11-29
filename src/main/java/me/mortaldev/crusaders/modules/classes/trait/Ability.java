package me.mortaldev.crusaders.modules.classes.trait;

import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;

public abstract class Ability extends Trait {

  /**
   * Returns the GearType this ability provides, or null if it doesn't provide gear.
   * Abilities that return a GearType will have a GearSlot automatically created
   * for attribute configuration.
   *
   * @return The GearType this ability provides, or null
   */
  public GearType getGearType() {
    return null;
  }

  public abstract void execute(PlayerInteractEvent event);

  public abstract void apply(Lobby lobby, Player player);

  public abstract void remove(Lobby lobby, Player player);

  /**
   * Called when a lobby ends to clean up any lobby-scoped state. Override this if your ability
   * tracks lobby-specific data.
   *
   * @param lobby The lobby that is ending
   */
  public void cleanup(Lobby lobby) {
    // Default: no cleanup needed
  }

  public abstract LoadoutItem getLoadoutItem();
}
