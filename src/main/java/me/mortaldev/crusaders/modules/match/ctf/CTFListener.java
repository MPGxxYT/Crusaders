package me.mortaldev.crusaders.modules.match.ctf;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.classes.ClassSelectionMenu;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.MatchListener;
import me.mortaldev.crusaders.modules.match.SpectatorCameraManager;
import me.mortaldev.crusaders.modules.match.components.*;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;

/**
 * Component-based CTF event listener. Delegates all game logic to components and focuses on event
 * routing.
 */
public class CTFListener implements Listener {

  // Track last block interaction to prevent accidental flag placement
  private final Map<UUID, Long> lastBlockInteraction = new HashMap<>();
  private static final long BLOCK_INTERACTION_COOLDOWN = 250; // milliseconds

  // ========== Flag Interaction ==========

  @EventHandler
  public void onPlayerInteract(PlayerInteractEvent event) {
    if (!event.hasBlock()) {
      return;
    }

    Player player = event.getPlayer();
    CTFMatch match = getCTFMatch(player);
    if (match == null) {
      return;
    }

    CTFPVPPhase phase = getCurrentPVPPhase(match);
    if (phase == null) {
      return;
    }

    if (event.isBlockInHand()) {
      return;
    }

    Block clickedBlock = event.getClickedBlock();
    Material blockType = clickedBlock.getType();

    // Check interaction cooldown
    long lastInteraction = lastBlockInteraction.getOrDefault(player.getUniqueId(), 0L);
    long timeSinceLastInteraction = System.currentTimeMillis() - lastInteraction;
    if (timeSinceLastInteraction < BLOCK_INTERACTION_COOLDOWN) {
      return;
    }

    FlagComponent<CTFTeam> flagComp = match.getFlagComponent();
    TeamComponent<CTFTeam> teamComp = match.getTeamComponent();
    CTFTeam playerTeam = teamComp.getPlayerTeam(player);

    // Handle flag pickup
    if (blockType == Material.BLUE_BANNER) {
      if (playerTeam == CTFTeam.BLUE) {
        // Try to return dropped flag
        handleFlagReturn(player, CTFTeam.BLUE, clickedBlock.getLocation(), flagComp);
      } else {
        // Pick up enemy flag
        flagComp.pickupFlag(player, CTFTeam.BLUE);
        clickedBlock.setType(Material.AIR);
      }
    } else if (blockType == Material.RED_BANNER) {
      if (playerTeam == CTFTeam.RED) {
        // Try to return dropped flag
        handleFlagReturn(player, CTFTeam.RED, clickedBlock.getLocation(), flagComp);
      } else {
        // Pick up enemy flag
        flagComp.pickupFlag(player, CTFTeam.RED);
        clickedBlock.setType(Material.AIR);
      }
    } else {
      // Handle flag placement
      if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
        handleFlagPlacement(player, clickedBlock, event.getBlockFace(), match, flagComp);
      }
    }

    lastBlockInteraction.put(player.getUniqueId(), System.currentTimeMillis());
  }

  private void handleFlagReturn(
      Player player, CTFTeam team, Location flagLoc, FlagComponent<CTFTeam> flagComp) {
    // Check if flag is dropped at this location
    if (flagComp.getFlagStatus(team) == FlagComponent.FlagStatus.DROPPED) {
      Location droppedLoc = flagComp.getDroppedFlagLocation(team);
      if (droppedLoc != null && droppedLoc.distance(flagLoc) < 2.0) {
        flagComp.returnFlag(team, player);
      }
    }
  }

  private void handleFlagPlacement(
      Player player,
      Block clickedBlock,
      BlockFace blockFace,
      CTFMatch match,
      FlagComponent<CTFTeam> flagComp) {

    // Check if player is holding a flag
    Optional<CTFTeam> heldFlag = Optional.empty();
    for (CTFTeam team : CTFTeam.values()) {
      if (flagComp.getFlagHolder(team) == player) {
        heldFlag = Optional.of(team);
        break;
      }
    }

    if (heldFlag.isEmpty()) {
      return;
    }

    // Find valid placement location
    Location placementLoc = filterPlacementLocation(blockFace, clickedBlock);
    if (placementLoc == null) {
      return;
    }

    placementLoc.setYaw(player.getLocation().getYaw());
    flagComp.dropFlag(player);
  }

  // ========== Ultimate Pickup ==========

  @EventHandler
  public void onUltimatePickup(EntityPickupItemEvent event) {
    if (!(event.getEntity() instanceof Player player)) {
      return;
    }

    CTFMatch match = getCTFMatch(player);
    if (match == null) {
      return;
    }

    CTFPVPPhase phase = getCurrentPVPPhase(match);
    if (phase == null) {
      return;
    }

    // Check if player is spectating
    if (phase.getSpectatorCameraManager() != null
        && phase.getSpectatorCameraManager().isSpectating(player)) {
      event.setCancelled(true);
      return;
    }

    Lobby lobby = match.getLobby();
    UltimateComponent ultimateComp = match.getUltimateComponent();

    // Check if this is an ultimate item
    if (lobby
        .getButtonManager()
        .getIcon("ultDiamond", player)
        .isSimilar(event.getItem().getItemStack())) {

      lobby.getButtonManager().trackButton(player, "ultDiamond");
      player.playSound(
          player.getLocation(), Sound.BLOCK_CHISELED_BOOKSHELF_PICKUP_ENCHANTED, 2.0f, 0.75f);

      // Handle through component
      ultimateComp.handlePickup(player, player.getLocation());

      player.sendMessage(TextUtil.format("&3You picked up the &lUltimate Perk&3!"));
      player.sendActionBar(TextUtil.format("&3You picked up the &lUltimate Perk&3!"));
    }
  }

  // ========== Damage Tracking ==========

  @EventHandler
  public void onEntityDamageGeneric(EntityDamageEvent event) {
    if (!(event.getEntity() instanceof Player victim)) {
      return;
    }

    CTFMatch match = getCTFMatch(victim);
    if (match == null) {
      return;
    }

    CTFPVPPhase phase = getCurrentPVPPhase(match);
    if (phase == null) {
      return;
    }

    // Cancel damage to spectators
    if (phase.getSpectatorCameraManager() != null
        && phase.getSpectatorCameraManager().isSpectating(victim)) {
      event.setCancelled(true);
    }
  }

  @EventHandler
  public void onEntityDamage(EntityDamageByEntityEvent event) {
    if (!(event.getEntity() instanceof Player victim)) {
      return;
    }

    CTFMatch match = getCTFMatch(victim);
    if (match == null) {
      return;
    }

    CTFPVPPhase phase = getCurrentPVPPhase(match);
    if (phase == null) {
      return;
    }

    // Cancel damage to/from spectators
    if (phase.getSpectatorCameraManager() != null
        && phase.getSpectatorCameraManager().isSpectating(victim)) {
      event.setCancelled(true);
      return;
    }

    // Determine attacker
    Player attacker = null;
    if (event.getDamager() instanceof Player) {
      attacker = (Player) event.getDamager();
    } else if (event.getDamager() instanceof Projectile projectile) {
      if (projectile.getShooter() instanceof Player) {
        attacker = (Player) projectile.getShooter();
      }
    }

    // Check if attacker is spectating
    if (attacker != null
        && phase.getSpectatorCameraManager() != null
        && phase.getSpectatorCameraManager().isSpectating(attacker)) {
      event.setCancelled(true);
      return;
    }

    // Track damage for kill/assist system
    // TODO: Implement DamageTracker component if needed
  }

  // ========== Player Death ==========

  @EventHandler
  public void onPlayerDeath(PlayerDeathEvent event) {
    Player player = event.getEntity();
    CTFMatch match = getCTFMatch(player);
    if (match == null) {
      return;
    }

    CTFPVPPhase phase = getCurrentPVPPhase(match);
    if (phase == null) {
      return;
    }

    event.setCancelled(true);
    event.getDrops().clear();

    // Drop ultimate if holding
    UltimateComponent ultimateComp = match.getUltimateComponent();
    if (ultimateComp.hasUltimate(player)) {
      // Drop ultimate at death location
      player.getWorld().dropItem(player.getLocation(), player.getInventory().getItem(8));
      ultimateComp.removePlayerUltimate(player);
    }

    // Drop flag if carrying (handled by FlagComponent callbacks)

    // Show death title
    player.showTitle(
        Title.title(
            TextUtil.format("&c&lYou Died!"),
            TextUtil.format("&f&oBetter luck next time."),
            3,
            25,
            2));

    // Build death message
    // TODO: Implement DamageTracker component for killer/assist tracking
    Component deathMessage = TextUtil.format("&7" + player.getName() + " &fdied.");
    match.getLobby().getWorld().sendMessage(deathMessage);

    // Handle respawn through SpawnComponent
    SpawnComponent<CTFTeam> spawnComp = match.getSpawnComponent();
    TeamComponent<CTFTeam> teamComp = match.getTeamComponent();
    CTFTeam playerTeam = teamComp.getPlayerTeam(player);

    if (playerTeam != null) {
      // Start spectating
      int respawnTime = 5; // Get from config
      phase.getSpectatorCameraManager().startSpectating(player, respawnTime);

      // Schedule respawn
      Bukkit.getScheduler()
          .scheduleSyncDelayedTask(
              Main.getInstance(),
              () -> {
                // Stop spectating
                phase.getSpectatorCameraManager().stopSpectating(player);

                // Respawn through component
                spawnComp.respawnPlayer(player);

                // Re-equip class
                // TODO: Integrate with class system
              },
              respawnTime * 20L);
    }
  }

  // ========== Spectator Controls ==========

  @EventHandler
  public void onPlayerSneak(PlayerToggleSneakEvent event) {
    Player player = event.getPlayer();
    CTFMatch match = getCTFMatch(player);
    if (match == null) {
      return;
    }

    CTFPVPPhase phase = getCurrentPVPPhase(match);
    if (phase == null) {
      return;
    }

    // Switch spectate target when sneaking
    if (event.isSneaking()
        && phase.getSpectatorCameraManager() != null
        && phase.getSpectatorCameraManager().isSpectating(player)) {
      phase.getSpectatorCameraManager().switchToNextTeammate(player);
    }
  }

  @EventHandler
  public void onSwapHands(PlayerSwapHandItemsEvent event) {
    Player player = event.getPlayer();
    CTFMatch match = getCTFMatch(player);
    if (match == null) {
      return;
    }

    CTFPVPPhase phase = getCurrentPVPPhase(match);
    if (phase == null) {
      return;
    }

    // Open class selector when pressing F while spectating
    if (phase.getSpectatorCameraManager() != null
        && phase.getSpectatorCameraManager().isSpectating(player)) {
      event.setCancelled(true);
      GUIManager.getInstance().openGUI(new ClassSelectionMenu(), player);
    }
  }

  // ========== Block Break/Place ==========

  @EventHandler
  public void onBlockBreak(BlockBreakEvent event) {
    Player player = event.getPlayer();
    CTFMatch match = getCTFMatch(player);
    if (match == null) {
      return;
    }

    CTFPVPPhase phase = getCurrentPVPPhase(match);
    if (phase == null) {
      return;
    }

    // Cancel for spectators
    if (phase.getSpectatorCameraManager() != null
        && phase.getSpectatorCameraManager().isSpectating(player)) {
      event.setCancelled(true);
      return;
    }

    // Delegate to BuildingComponent
    BuildingComponent<CTFTeam> buildingComp = match.getBuildingComponent();
    if (!buildingComp.canBreakBlock(player, event.getBlock())) {
      event.setCancelled(true);
    } else {
      buildingComp.unregisterBrokenBlock(player, event.getBlock());
    }
  }

  @EventHandler
  public void onBlockPlace(BlockPlaceEvent event) {
    Player player = event.getPlayer();
    CTFMatch match = getCTFMatch(player);
    if (match == null) {
      return;
    }

    CTFPVPPhase phase = getCurrentPVPPhase(match);
    if (phase == null) {
      return;
    }

    // Cancel for spectators
    if (phase.getSpectatorCameraManager() != null
        && phase.getSpectatorCameraManager().isSpectating(player)) {
      event.setCancelled(true);
      return;
    }

    // Delegate to BuildingComponent
    BuildingComponent<CTFTeam> buildingComp = match.getBuildingComponent();
    if (!buildingComp.canPlaceBlock(player, event.getBlock())) {
      event.setCancelled(true);
    } else {
      buildingComp.registerPlacedBlock(player, event.getBlock());
    }
  }

  // ========== Helper Methods ==========

  private CTFMatch getCTFMatch(Player player) {
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || !(lobby.getiMatch() instanceof CTFMatch)) {
      return null;
    }
    return (CTFMatch) lobby.getiMatch();
  }

  private CTFPVPPhase getCurrentPVPPhase(CTFMatch match) {
    if (!(match.getCurrentPhase() instanceof CTFPVPPhase)) {
      return null;
    }
    return (CTFPVPPhase) match.getCurrentPhase();
  }

  private Location filterPlacementLocation(BlockFace blockFace, Block clickedBlock) {
    // Check if clicked block is destructible decoration
    for (Material material : MatchListener.DESTRUCTIBLE_DECORATION) {
      if (clickedBlock.getType() == material) {
        Block blockBelow = clickedBlock.getRelative(BlockFace.DOWN);
        if (blockBelow.getType().isSolid() && !clickedBlock.isLiquid()) {
          return clickedBlock.getLocation();
        }
      }
    }

    // Clicked top of block - need 2 blocks clearance
    if (blockFace == BlockFace.UP) {
      Block placementBlock = clickedBlock.getRelative(BlockFace.UP);
      Block blockAbovePlacement = placementBlock.getRelative(BlockFace.UP);

      if (isBlockClear(placementBlock) && isBlockClear(blockAbovePlacement)) {
        return placementBlock.getLocation();
      }
      return null;
    }

    // Clicked side of block
    Block targetBlock = clickedBlock.getRelative(blockFace);

    if (targetBlock.isLiquid()) {
      return null;
    }

    // Need solid block below
    Block blockBelow = targetBlock.getRelative(BlockFace.DOWN);
    if (!blockBelow.getType().isSolid()) {
      return null;
    }

    // Check if target is destructible decoration
    for (Material material : MatchListener.DESTRUCTIBLE_DECORATION) {
      if (targetBlock.getType() == material) {
        return targetBlock.getLocation();
      }
    }

    // Can't place inside solid blocks
    if (targetBlock.getType().isSolid()) {
      return null;
    }

    return targetBlock.getLocation();
  }

  private boolean isBlockClear(Block block) {
    if (block.isLiquid()) {
      return false;
    }
    if (block.getType().isAir()) {
      return true;
    }
    for (Material material : MatchListener.DESTRUCTIBLE_DECORATION) {
      if (block.getType() == material) {
        return true;
      }
    }
    return false;
  }
}
