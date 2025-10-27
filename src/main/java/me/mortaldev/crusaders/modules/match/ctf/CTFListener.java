package me.mortaldev.crusaders.modules.match.ctf;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.classes.ClassSelectionMenu;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.MatchListener;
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

import java.text.NumberFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CTFListener implements Listener {

  // Track the last time a player placed/broke a block to prevent accidental flag placement
  private final Map<UUID, Long> lastBlockInteraction = new HashMap<>();
  private static final long BLOCK_INTERACTION_COOLDOWN = 250; // 0.25 seconds in milliseconds

  @EventHandler
  public void onPlayerInteract(PlayerInteractEvent event) {
    if (!event.hasBlock()) {
      return;
    }

    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || !(lobby.getiMatch() instanceof CTFMatch ctfMatch)) {
      return;
    }
    if (!(ctfMatch.getCurrentPhase() instanceof CTFPVPPhase phase)) {
      return;
    }

    if (!event.hasBlock()) {
      return;
    }

    if (event.isBlockInHand()) {
      return;
    }

    Block clickedBlock = event.getClickedBlock();
    Material blockType = clickedBlock.getType();

    // Check cooldown to prevent accidental placement
    long lastInteraction = lastBlockInteraction.getOrDefault(player.getUniqueId(), 0L);
    long timeSinceLastInteraction = System.currentTimeMillis() - lastInteraction;

    if (timeSinceLastInteraction < BLOCK_INTERACTION_COOLDOWN) {
      return;
    }

    CTFTeam team = ctfMatch.getPlayerTeam(player);
    if (blockType == Material.BLUE_BANNER) {
      if (team == CTFTeam.BLUE) {
        return;
      }
      phase.setFlagHolder(player);
      clickedBlock.setBlockData(Bukkit.createBlockData(Material.AIR));
      phase.cancelFlagAutoReturnTimer(team);
    } else if (blockType == Material.RED_BANNER) {
      if (team == CTFTeam.RED) {
        return;
      }
      phase.setFlagHolder(player);
      clickedBlock.setBlockData(Bukkit.createBlockData(Material.AIR));
      phase.cancelFlagAutoReturnTimer(team);
    } else {
      if (phase.isFlagHolder(player).isPresent() && event.getAction() == Action.RIGHT_CLICK_BLOCK) {
        Location location = filterPlacementLocation(event.getBlockFace(), clickedBlock);
        if (location == null) {
          return;
        }
        event.setUseInteractedBlock(Event.Result.DENY);

        location.setYaw(player.getLocation().getYaw());
        CTFTeam opposingPlayerTeam = ctfMatch.getOpposingPlayerTeam(player);
        phase.setFlagStatus(FlagStatus.DROPPED, opposingPlayerTeam);
        phase.placeFlag(location.clone(), opposingPlayerTeam);
        phase.clearFlagDisplay(opposingPlayerTeam);
        phase.clearFlagHolder(opposingPlayerTeam);
        phase.createDroppedFlagTextDisplay(opposingPlayerTeam, location.clone());
        phase.startFlagAutoReturnTimer(opposingPlayerTeam, location.clone());
      }
    }
    lastBlockInteraction.put(player.getUniqueId(), System.currentTimeMillis());
  }

  public Location filterPlacementLocation(BlockFace blockFace, Block clickedBlock) {
    // If the clicked block itself is a destructible decoration, allow replacing it.
    for (Material material : MatchListener.DESTRUCTIBLE_DECORATION) {
      if (clickedBlock.getType() == material) {
        // Ensure there's a solid block underneath and the block isn't waterlogged.
        Block blockBelow = clickedBlock.getRelative(BlockFace.DOWN);
        if (blockBelow.getType().isSolid() && !clickedBlock.isLiquid()) {
          return clickedBlock.getLocation();
        }
      }
    }

    // If the player clicked the top of a block...
    if (blockFace == BlockFace.UP) {
      Block placementBlock = clickedBlock.getRelative(BlockFace.UP);
      Block blockAbovePlacement = placementBlock.getRelative(BlockFace.UP);

      // ...we need 2 blocks of vertical clearance.
      if (isBlockClear(placementBlock) && isBlockClear(blockAbovePlacement)) {
        return placementBlock.getLocation();
      }
      return null; // Not enough clearance.
    }

    // If the player clicked the side of a block, the target is the adjacent block.
    Block targetBlock = clickedBlock.getRelative(blockFace);

    // The target block cannot be a liquid.
    if (targetBlock.isLiquid()) {
      return null;
    }

    // We need to ensure the flag has a solid block to be placed on.
    Block blockBelow = targetBlock.getRelative(BlockFace.DOWN);
    if (!blockBelow.getType().isSolid()) {
      return null; // Indicate invalid placement
    }

    // If the target block is a destructible decoration, we can replace it.
    for (Material material : MatchListener.DESTRUCTIBLE_DECORATION) {
      if (targetBlock.getType() == material) {
        return targetBlock.getLocation();
      }
    }

    // If the target block is solid, we can't place the flag inside it.
    if (targetBlock.getType().isSolid()) {
      return null; // Indicate invalid placement
    }

    // Otherwise, the target location is valid (e.g., it's air with a solid block below).
    return targetBlock.getLocation();
  }

  /**
   * Checks if a block is considered clear for placement (air or destructible, and not liquid).
   *
   * @param block The block to check.
   * @return True if the block is clear, false otherwise.
   */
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

  @EventHandler
  public void onUltimatePickup(EntityPickupItemEvent event) {
    if (!(event.getEntity() instanceof Player player)) {
      return;
    }
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || !(lobby.getiMatch() instanceof CTFMatch ctfMatch)) {
      return;
    }

    if (!(ctfMatch.getCurrentPhase() instanceof CTFPVPPhase phase)) {
      return;
    }

    // Dead players (spectators) should not be able to pick up items.
    if (phase.getSpectatorCameraManager() != null
        && phase.getSpectatorCameraManager().isSpectating(player)) {
      event.setCancelled(true);
      return;
    }

    if (lobby
        .getButtonManager()
        .getIcon("ultDiamond", player)
        .isSimilar(event.getItem().getItemStack())) {
      // Animation on pickup
      lobby.getButtonManager().trackButton(player, "ultDiamond");
      player.playSound(
          player.getLocation(), Sound.BLOCK_CHISELED_BOOKSHELF_PICKUP_ENCHANTED, 2.0f, 0.75f);
      phase.setUltimateHolder(player);
      player.sendMessage(TextUtil.format("&3You picked up the &lUltimate Perk&3!"));
      player.sendActionBar(TextUtil.format("&3You picked up the &lUltimate Perk&3!"));
    }
  }

  @EventHandler
  public void onEntityDamageGeneric(EntityDamageEvent event) {
    if (!(event.getEntity() instanceof Player victim)) {
      return;
    }

    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(victim);
    if (lobby == null || !(lobby.getiMatch() instanceof CTFMatch ctfMatch)) {
      return;
    }

    if (!(ctfMatch.getCurrentPhase() instanceof CTFPVPPhase phase)) {
      return;
    }

    // Cancel all damage to spectators (fall damage, fire, void, etc.)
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

    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(victim);
    if (lobby == null || !(lobby.getiMatch() instanceof CTFMatch ctfMatch)) {
      return;
    }

    if (!(ctfMatch.getCurrentPhase() instanceof CTFPVPPhase phase)) {
      return;
    }

    // Check if victim is spectating - cancel damage if so
    if (phase.getSpectatorCameraManager() != null
        && phase.getSpectatorCameraManager().isSpectating(victim)) {
      event.setCancelled(true);
      return;
    }

    // Determine the attacker (could be direct or via projectile)
    Player attacker = null;
    if (event.getDamager() instanceof Player) {
      attacker = (Player) event.getDamager();
    } else if (event.getDamager() instanceof Projectile projectile) {
      if (projectile.getShooter() instanceof Player) {
        attacker = (Player) projectile.getShooter();
      }
    }

    // Check if attacker is spectating - cancel damage if so
    if (attacker != null
        && phase.getSpectatorCameraManager() != null
        && phase.getSpectatorCameraManager().isSpectating(attacker)) {
      event.setCancelled(true);
      return;
    }

    if (attacker != null && !attacker.equals(victim)) {
      // Record the damage for kill/assist tracking
      phase.getDamageTracker().recordDamage(victim, attacker, event.getFinalDamage());
    }
  }

  @EventHandler
  public void onPlayerDeath(PlayerDeathEvent event) {
    Player player = event.getEntity();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || !(lobby.getiMatch() instanceof CTFMatch ctfMatch)) {
      return;
    }

    if (ctfMatch.getCurrentPhase() instanceof CTFPVPPhase phase) {
      if (phase.getUltimateHolder().isPresent() && phase.getUltimateHolder().get().equals(player)) {
        phase.dropUltimate(player);
      }
      phase.dropFlag(player);
      player.showTitle(
          Title.title(
              TextUtil.format("&c&lYou Died!"),
              TextUtil.format("&f&oBetter luck next time."),
              3,
              25,
              2));

      // player has died, get attacker from assist tracking system.
      // Last hit is considered final killer, player that caused the most damage is called assist
      // (unless its the last hitter)
      // The player damage tracker lasts 10s. So if they get damaged, after 10s it wont count them
      // as an assist.
      // if no attacker or assist, they died from natural causes
      Player killer = phase.getDamageTracker().getKiller(player);
      Player assist = phase.getDamageTracker().getAssist(player);
      CTFTeam killerTeam = ctfMatch.getPlayerTeam(killer);
      CTFTeam victimTeam = ctfMatch.getPlayerTeam(player);

      // Build and send death message
      Component deathMessage;
      if (killer != null) {
        int killerHealth = (int) Math.ceil(killer.getHealth() / 2);
        if (assist != null) {
          int assistHealth = (int) Math.ceil(assist.getHealth() / 2);
          deathMessage =
              TextUtil.format(
                  victimTeam.getColorCode()
                      + "&l"
                      + player.getName()
                      + " &fkilled by "
                      + killerTeam.getColorCode()
                      + "&l"
                      + killer.getName()
                      + " ❤"
                      + killerHealth
                      + " &7(assisted by "
                      + killerTeam.getColorCode()
                      + assist.getName()
                      + " ❤"
                      + assistHealth
                      + "&7)");
        } else {
          deathMessage =
              TextUtil.format(
                  victimTeam.getColorCode()
                      + "&l"
                      + player.getName()
                      + " &fkilled by "
                      + killerTeam.getColorCode()
                      + "&l"
                      + killer.getName()
                      + " ❤"
                      + killerHealth);
        }
      } else {
        if (assist != null) {
          int assistHealth = (int) Math.ceil(assist.getHealth() / 2);
          deathMessage =
              TextUtil.format(
                  killerTeam.getColorCode()
                      + "&l"
                      + victimTeam.getColorCode()
                      + "&l"
                      + player.getName()
                      + " &7killed by "
                      + assist.getName()
                      + " ❤"
                      + assistHealth);
        } else {
          deathMessage =
              TextUtil.format(
                  victimTeam.getColorCode()
                      + "&l"
                      + player.getName()
                      + " &7died of natural causes.");
        }
      }

      lobby.getWorld().sendMessage(deathMessage);

      phase.getDamageTracker().clearDamage(player);
    }

    event.setCancelled(true);
    event.getDrops().clear();

    if (ctfMatch.getCurrentPhase() instanceof CTFPVPPhase pvpPhase) {
      // TODO: Get respawn time from phase instead of hardcoded value
      int respawnTimeSeconds = 5; // 5 seconds
      int respawnTimeTicks = respawnTimeSeconds * 20; // Convert to ticks

      // Start spectator camera mode
      pvpPhase.getSpectatorCameraManager().startSpectating(player, respawnTimeSeconds);

      Bukkit.getScheduler()
          .scheduleSyncDelayedTask(
              Main.getInstance(),
              () -> {
                // Stop spectating
                pvpPhase.getSpectatorCameraManager().stopSpectating(player);

                // Respawn player
                ctfMatch.clearPlayerEffects(player);
                ctfMatch.equipClass(player);
                ctfMatch.spawn(player);
              },
              respawnTimeTicks);
    }
  }

  @EventHandler
  public void onPlayerSneak(PlayerToggleSneakEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || !(lobby.getiMatch() instanceof CTFMatch ctfMatch)) {
      return;
    }

    if (!(ctfMatch.getCurrentPhase() instanceof CTFPVPPhase phase)) {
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
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || !(lobby.getiMatch() instanceof CTFMatch ctfMatch)) {
      return;
    }

    if (!(ctfMatch.getCurrentPhase() instanceof CTFPVPPhase phase)) {
      return;
    }

    // Open class selector when pressing F (swap hands) while spectating
    if (phase.getSpectatorCameraManager() != null
        && phase.getSpectatorCameraManager().isSpectating(player)) {
      event.setCancelled(true);
      GUIManager.getInstance().openGUI(new ClassSelectionMenu(), player);
    }
  }

  @EventHandler
  public void onBlockBreak(BlockBreakEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || !(lobby.getiMatch() instanceof CTFMatch ctfMatch)) {
      return;
    }

    if (!(ctfMatch.getCurrentPhase() instanceof CTFPVPPhase phase)) {
      return;
    }

    // Dead players (spectators) should not be able to break blocks.
    if (phase.getSpectatorCameraManager() != null
        && phase.getSpectatorCameraManager().isSpectating(player)) {
      event.setCancelled(true);
    }
  }

  @EventHandler
  public void onBlockPlace(BlockPlaceEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || !(lobby.getiMatch() instanceof CTFMatch ctfMatch)) {
      return;
    }

    if (!(ctfMatch.getCurrentPhase() instanceof CTFPVPPhase phase)) {
      return;
    }

    // Dead players (spectators) should not be able to place blocks.
    if (phase.getSpectatorCameraManager() != null
        && phase.getSpectatorCameraManager().isSpectating(player)) {
      event.setCancelled(true);
    }
  }
}
