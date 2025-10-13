package me.mortaldev.crusaders.modules.classes.trait;

import com.fasterxml.jackson.annotation.JsonIgnore;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;

public abstract class Ability extends Trait {

  public abstract void execute(PlayerInteractEvent event);

  public abstract void apply(Lobby lobby, Player player);

  public abstract void remove(Lobby lobby, Player player);

  @JsonIgnore
  public abstract LoadoutItem getLoadoutItem();
}
