package me.mortaldev.crusaders.modules.classes.trait;

import me.mortaldev.crusaders.modules.lobby.Lobby;
import org.bukkit.entity.Player;

public abstract class Passive extends Trait {
  public abstract void apply(Lobby lobby, Player player);

  public abstract void remove(Lobby lobby, Player player);
}
