package me.mortaldev.crusaders.modules.holos;

import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;

/**
 * Handles hologram-related events.
 * Manages button clicks, player join/quit, and chunk loading.
 */
public class HologramListener implements Listener {
  
  private final HologramManager hologramManager;

  public HologramListener(HologramManager hologramManager) {
    this.hologramManager = hologramManager;
  }

  /**
   * Handles player interaction with hologram buttons (Interaction entities).
   */
  @EventHandler(priority = EventPriority.NORMAL)
  public void onPlayerInteractAtEntity(PlayerInteractAtEntityEvent event) {
    if (event.getRightClicked().getType() != EntityType.INTERACTION) {
      return;
    }

    Player player = event.getPlayer();
    HologramManager manager = hologramManager;

    // Find the hologram associated with this interaction
    manager.getHologramByInteraction(event.getRightClicked().getUniqueId())
        .ifPresent(hologram -> {
          // Use raycast to find which button was clicked
          manager.getClickedButton(hologram, player)
              .ifPresent(button -> {
                event.setCancelled(true);
                button.click(player);
              });
        });
  }

  /**
   * Handles player joining - shows per-player holograms.
   */
  @EventHandler(priority = EventPriority.MONITOR)
  public void onPlayerJoin(PlayerJoinEvent event) {
    // Delay slightly to ensure player is fully loaded
    event.getPlayer().getScheduler().runDelayed(
        me.mortaldev.crusaders.Main.getInstance(),
        task -> hologramManager.onPlayerJoin(event.getPlayer()),
        null,
        5L
    );
  }

  /**
   * Handles player quitting - cleanup.
   */
  @EventHandler(priority = EventPriority.MONITOR)
  public void onPlayerQuit(PlayerQuitEvent event) {
    hologramManager.onPlayerQuit(event.getPlayer());
  }

  /**
   * Handles chunk loading - respawn persistent holograms in the chunk.
   */
  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onChunkLoad(ChunkLoadEvent event) {
    // Check if any persistent holograms should be in this chunk
    for (Hologram hologram : hologramManager.getSet()) {
      if (!hologram.isPersistent()) {
        continue;
      }

      if (hologram.getLocation() == null) {
        continue;
      }

      // Check if hologram is in this chunk
      if (hologram.getLocation().getWorld() != event.getWorld()) {
        continue;
      }

      int holoChunkX = hologram.getLocation().getBlockX() >> 4;
      int holoChunkZ = hologram.getLocation().getBlockZ() >> 4;

      if (holoChunkX == event.getChunk().getX() && holoChunkZ == event.getChunk().getZ()) {
        // Check if not already spawned
        if (hologram.getTextDisplayUUID() == null) {
          hologramManager.spawn(hologram);
        }
      }
    }
  }

  /**
   * Handles chunk unloading - despawn holograms in the chunk.
   */
  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onChunkUnload(ChunkUnloadEvent event) {
    for (Hologram hologram : hologramManager.getAllActive()) {
      if (hologram.getLocation() == null) {
        continue;
      }

      // Check if hologram is in this chunk
      if (hologram.getLocation().getWorld() != event.getWorld()) {
        continue;
      }

      int holoChunkX = hologram.getLocation().getBlockX() >> 4;
      int holoChunkZ = hologram.getLocation().getBlockZ() >> 4;

      if (holoChunkX == event.getChunk().getX() && holoChunkZ == event.getChunk().getZ()) {
        // For persistent holograms, just clear the entity reference
        // (entities are automatically removed when chunk unloads)
        if (hologram.isPersistent()) {
          hologram.setTextDisplayUUID(null);
        } else {
          // For transient holograms, fully despawn
          hologramManager.despawn(hologram.getId());
        }
      }
    }
  }
}
