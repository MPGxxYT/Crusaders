package me.mortaldev.crusaders.modules.match;

import java.util.Set;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

// Uses State pattern
public interface IMatch<T extends IMatch<T>> {
  void start();

  void end();

  void addPlacedBlock(Block block);

  void removePlacedBlock(Block block);

  boolean isPlacedBlock(Block block);

  void addPhase(IMatchPhase<T> phase);

  void removePhase(IMatchPhase<T> phase);

  void nextPhase();

  boolean isEnded();

  boolean isAllowPVP();

  IMatchPhase<T> getCurrentPhase();

  void setCurrentPhase(IMatchPhase<T> phase);

  Set<Material> getPlaceableBlockTypes();
  Location getPlayerSpawn(Player player);
}
