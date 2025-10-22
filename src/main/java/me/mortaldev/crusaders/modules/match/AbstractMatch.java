package me.mortaldev.crusaders.modules.match;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import org.bukkit.Material;
import org.bukkit.block.Block;

public abstract class AbstractMatch<T extends IMatch<T>> implements IMatch<T> {

  protected final Lobby lobby;
  private final Set<Block> placedBlocks = new HashSet<>();

  protected AbstractMatch(Lobby lobby) {
    this.lobby = lobby;
  }

  @Override
  public void addPlacedBlock(Block block) {
    placedBlocks.add(block);
  }

  @Override
  public void removePlacedBlock(Block block) {
    placedBlocks.remove(block);
  }

  @Override
  public boolean isPlacedBlock(Block block) {
    return placedBlocks.contains(block);
  }

  /**
   * Defines which block types are allowed to be placed and tracked in this match. Override this in
   * specific match types to allow block placement.
   */
  @Override
  public Set<Material> getPlaceableBlockTypes() {
    return Collections.emptySet();
  }
}
