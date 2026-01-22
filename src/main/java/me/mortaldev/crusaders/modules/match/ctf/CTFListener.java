package me.mortaldev.crusaders.modules.match.ctf;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.CTFWrapper;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.BaseTeams;
import me.mortaldev.crusaders.modules.match.MatchListener;
import me.mortaldev.crusaders.modules.match.components.*;
import me.mortaldev.crusaders.modules.match.components.flag.FlagComponent;
import me.mortaldev.crusaders.modules.spectator.SpectatorManager;
import me.mortaldev.crusaders.utils.TextUtil;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffectType;

/**
 * Component-based CTF event listener. Delegates all game logic to components and focuses on event
 * routing.
 */
public class CTFListener implements Listener {

  // Track last block interaction to prevent accidental flag placement
  private final SpectatorManager spectatorManager;
  private final LobbyManager lobbyManager;
  private final Map<UUID, Long> lastBlockInteraction = new HashMap<>();
  private static final long BLOCK_INTERACTION_COOLDOWN = 250; // milliseconds

  public CTFListener(SpectatorManager spectatorManager, LobbyManager lobbyManager) {
    this.spectatorManager = spectatorManager;
    this.lobbyManager = lobbyManager;
  }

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
    if (spectatorManager.isSpectating(player)) {
      event.setCancelled(true);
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

    FlagComponent<BaseTeams, CTFContext> flagComp = match.getFlagComponent();
    TeamComponent<BaseTeams, CTFContext> teamComp = match.getTeamComponent();
    BaseTeams playerTeam = teamComp.getPlayerTeam(player);

    // Handle flag pickup
    if (blockType == Material.BLUE_BANNER) {
      if (playerTeam == BaseTeams.BLUE) {
        // Friendlies can't click their own flag - they must sneak to return it
        return;
      } else {
        // Pick up enemy flag
        flagComp.pickupFlag(player, BaseTeams.BLUE);
        clickedBlock.setType(Material.AIR);
      }
    } else if (blockType == Material.RED_BANNER) {
      if (playerTeam == BaseTeams.RED) {
        // Friendlies can't click their own flag - they must sneak to return it
        return;
      } else {
        // Pick up enemy flag
        flagComp.pickupFlag(player, BaseTeams.RED);
        clickedBlock.setType(Material.AIR);
      }
    } else {
      // Handle flag placement
      if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
        // Don't place flag if player is using a usable item (shield, potion, food, etc.)
        if (event.hasItem() && event.getItem() != null && isUsableItem(event.getItem().getType())) {
          return;
        }

        if (MatchListener.DESTRUCTIBLE_DECORATION.contains(clickedBlock.getType())) {
          event.setCancelled(true);
        }
        handleFlagPlacement(player, clickedBlock, event.getBlockFace(), match, flagComp);
      }
    }

    lastBlockInteraction.put(player.getUniqueId(), System.currentTimeMillis());
  }

  private void handleFlagReturn(
      Player player, BaseTeams team, Location flagLoc, FlagComponent<BaseTeams, CTFContext> flagComp) {
    // Check if flag is dropped at this location
    if (flagComp.getFlagStatus(team) == FlagComponent.FlagStatus.DROPPED) {
      Location droppedLoc = flagComp.getDroppedFlagLocation(team);
      if (droppedLoc != null && droppedLoc.distance(flagLoc) < 2.0) {
        CTFMatch ctfMatch = getCTFMatch(player);
        if (ctfMatch == null) {
          Main.warn("CTFMatch is null during handleFlagReturn call");
          return;
        }
        flagComp.returnFlag(team, false, ctfMatch.getContext());
      }
    }
  }

  private void handleFlagPlacement(
      Player player,
      Block clickedBlock,
      BlockFace blockFace,
      CTFMatch match,
      FlagComponent<BaseTeams, CTFContext> flagComp) {

    // Check if player is holding a flag
    Optional<BaseTeams> heldFlag = Optional.empty();
    for (BaseTeams team : BaseTeams.values()) {
      if (flagComp.getFlagHolder(team).isPresent()) {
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
    flagComp.dropFlag(placementLoc, player);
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
    if (spectatorManager.isSpectating(player)) {
      event.setCancelled(true);
      return;
    }

    Lobby lobby = match.getLobby();
    UltimateComponent<CTFContext> ultimateComp = match.getUltimateComponent();

    // Check if this is an ultimate item
    if (lobby
        .getButtonManager()
        .getIcon("ultDiamond", player)
        .isSimilar(event.getItem().getItemStack())) {

      // Handle through component
      ultimateComp.handlePickup(player);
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
    if (spectatorManager.isSpectating(victim)) {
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
    if (spectatorManager.isSpectating(victim)) {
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
    if (attacker != null && spectatorManager.isSpectating(attacker)) {
      event.setCancelled(true);
      return;
    }

    // Prevent friendly fire
    if (attacker != null && !CTFWrapper.Game.allowFriendlyFire()) {
      TeamComponent<BaseTeams, CTFContext> teamComponent = match.getTeamComponent();
      BaseTeams attackerTeam = teamComponent.getPlayerTeam(attacker);
      BaseTeams victimTeam = teamComponent.getPlayerTeam(victim);

      if (attackerTeam != null && attackerTeam == victimTeam) {
        event.setCancelled(true);
        return;
      }
    }

    DamageComponent<CTFContext> damageComponent = match.getDamageComponent();
    damageComponent.recordDamage(victim, attacker, event.getFinalDamage());

    // Record damage stats
    MatchStatsComponent<CTFContext> statsComponent = match.getMatchStatsComponent();
    statsComponent.recordDamage(attacker, victim, event.getFinalDamage());
  }

  // ========== Invisibility Handling ==========

  @EventHandler
  public void onPotionEffect(EntityPotionEffectEvent event) {
    if (!(event.getEntity() instanceof Player player)) {
      return;
    }

    CTFMatch match = getCTFMatch(player);
    if (match == null) {
      return;
    }

    // Check if this is an invisibility effect change
    if (event.getModifiedType() != PotionEffectType.INVISIBILITY) {
      return;
    }

    FlagComponent<BaseTeams, CTFContext> flagComp = match.getFlagComponent();

    // Check if player is carrying a flag
    boolean carryingFlag = false;
    BaseTeams carriedFlagTeam = null;
    for (BaseTeams team : BaseTeams.values()) {
      if (flagComp.getFlagHolder(team).isPresent()
          && flagComp.getFlagHolder(team).get().equals(player)) {
        carryingFlag = true;
        carriedFlagTeam = team;
        break;
      }
    }

    if (!carryingFlag) {
      return;
    }

    // Schedule flag display update for next tick to ensure potion effect is applied
    BaseTeams finalCarriedFlagTeam = carriedFlagTeam;
    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            Main.getInstance(),
            () -> {
              // Refresh flag display based on new invisibility state
              flagComp.refreshFlagDisplay(player, finalCarriedFlagTeam);
            },
            1L);
  }

  // ========== Player Death ==========

  @EventHandler
  public void onPlayerDeath(PlayerDeathEvent event) {
    Player player = event.getEntity();
    Lobby lobby = lobbyManager.getLobbyByPlayer(player);
    CTFMatch match = getCTFMatch(player);
    if (match == null) {
      return;
    }

    event.setCancelled(true);
    event.getDrops().clear();

    // Drop ultimate if holding
    UltimateComponent<CTFContext> ultimateComp = match.getUltimateComponent();
    if (ultimateComp.isUltimateHolder(player)) {
      ultimateComp.dropUltimate();
    }
    match.getFlagComponent().dropFlag(player);

    // Drop flag if carrying (handled by FlagComponent callbacks)

    // Show death title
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
    Player killer = match.getDamageComponent().getKiller(player);
    Player assist = match.getDamageComponent().getAssist(player);
    BaseTeams killerTeam = match.getTeamComponent().getPlayerTeam(killer);
    BaseTeams victimTeam = match.getTeamComponent().getPlayerTeam(player);

    // Record stats
    MatchStatsComponent<CTFContext> statsComponent = match.getMatchStatsComponent();
    statsComponent.recordKill(killer, player);
    statsComponent.recordAssist(assist);

    // Build and send death message
    String deathMessage;
    if (killer != null) {
      int killerHealth = (int) Math.ceil(killer.getHealth() / 2);
      if (assist != null) {
        int assistHealth = (int) Math.ceil(assist.getHealth() / 2);
        deathMessage =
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
                + "&7)";
      } else {
        deathMessage =
            victimTeam.getColorCode()
                + "&l"
                + player.getName()
                + " &fkilled by "
                + killerTeam.getColorCode()
                + "&l"
                + killer.getName()
                + " ❤"
                + killerHealth;
      }
    } else {
      if (assist != null) {
        int assistHealth = (int) Math.ceil(assist.getHealth() / 2);
        deathMessage =
            killerTeam.getColorCode()
                + "&l"
                + victimTeam.getColorCode()
                + "&l"
                + player.getName()
                + " &7killed by "
                + assist.getName()
                + " ❤"
                + assistHealth;
      } else {
        deathMessage =
            victimTeam.getColorCode() + "&l" + player.getName() + " &7died of natural causes.";
      }
    }

    lobby.broadcast(deathMessage);

    if (match.getCurrentPhase() instanceof CTFPVPPhase) {
      // Calculate respawn time using SpawnComponent (includes dynamic scaling)
      SpawnComponent<BaseTeams, CTFContext> spawnComponent = match.getSpawnComponent();
      int respawnTimeSeconds = spawnComponent.calculateRespawnDelay();
      int respawnTimeTicks = respawnTimeSeconds * 20; // Convert to ticks

      // Get player's team for spectator restrictions
      BaseTeams playerTeam = match.getTeamComponent().getPlayerTeam(player);

      // Start spectator mode as DEAD_PLAYER (restricted to teammates)
      spectatorManager
          .spectateAsDeadPlayer(player, match, playerTeam, respawnTimeSeconds);

      // Teleport to spawn location
      Location playerSpawnLocation = spawnComponent.getPlayerSpawnLocation(player);
      player.teleport(playerSpawnLocation);

      // Schedule respawn
      Bukkit.getScheduler()
          .scheduleSyncDelayedTask(
              Main.getInstance(),
              () -> {
                // Stop spectating and respawn
                Bukkit.getScheduler()
                    .scheduleSyncDelayedTask(
                        Main.getInstance(),
                        () -> {
                          match.getDamageComponent().clearDamage(player);
                          spectatorManager.stopSpectating(player);
                          match.getSpawnComponent().respawnPlayer(player);
                        },
                        1);
              },
              respawnTimeTicks);
    }
  }

  // ========== Helper Methods ==========

  private CTFMatch getCTFMatch(Player player) {
    Lobby lobby = lobbyManager.getLobbyByPlayer(player);
    if (lobby == null || !(lobby.getMatch() instanceof CTFMatch)) {
      return null;
    }
    return (CTFMatch) lobby.getMatch();
  }

  private CTFPVPPhase getCurrentPVPPhase(CTFMatch match) {
    if (!(match.getCurrentPhase() instanceof CTFPVPPhase)) {
      return null;
    }
    return (CTFPVPPhase) match.getCurrentPhase();
  }

  private Location filterPlacementLocation(BlockFace blockFace, Block clickedBlock) {

    // Check if clicked block is destructible decoration (tall grass, etc.)
    if (MatchListener.DESTRUCTIBLE_DECORATION.contains(clickedBlock.getType())) {
      // For tall grass and similar, find the bottom block
      Block placementBlock = findBottomOfDecoration(clickedBlock);
      if (hasTwoBlockClearance(placementBlock)) {
        return placementBlock.getLocation();
      }
      return null;
    }

    // Clicked top of block
    if (blockFace == BlockFace.UP) {
      Block placementBlock = clickedBlock.getRelative(BlockFace.UP);

      // If the block above is destructible decoration, place at that location
      if (MatchListener.DESTRUCTIBLE_DECORATION.contains(placementBlock.getType())) {
        placementBlock = findBottomOfDecoration(placementBlock);
      }

      if (hasTwoBlockClearance(placementBlock)) {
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
    if (MatchListener.DESTRUCTIBLE_DECORATION.contains(targetBlock.getType())) {
      targetBlock = findBottomOfDecoration(targetBlock);
      if (hasTwoBlockClearance(targetBlock)) {
        return targetBlock.getLocation();
      }
      return null;
    }

    // Can't place inside solid blocks
    if (targetBlock.getType().isSolid()) {
      return null;
    }

    // Check for 2 block clearance
    if (hasTwoBlockClearance(targetBlock)) {
      return targetBlock.getLocation();
    }

    return null;
  }

  /**
   * Finds the bottom block of a multi-block decoration (like tall grass). If the block below is
   * also a destructible decoration, returns that instead.
   */
  private Block findBottomOfDecoration(Block block) {
    Block below = block.getRelative(BlockFace.DOWN);

    // Keep going down while we find destructible decorations
    while (MatchListener.DESTRUCTIBLE_DECORATION.contains(below.getType())) {
      block = below;
      below = block.getRelative(BlockFace.DOWN);
    }

    return block;
  }

  /**
   * Checks if there is 2 blocks of clearance at the given location. The placement block and the
   * block above it must both be clear.
   */
  private boolean hasTwoBlockClearance(Block placementBlock) {
    Block blockAbove = placementBlock.getRelative(BlockFace.UP);
    Block blockBelow = placementBlock.getRelative(BlockFace.DOWN);

    // Need solid block below
    if (!blockBelow.getType().isSolid()) {
      return false;
    }

    // Both placement block and block above must be clear
    return isBlockClear(placementBlock) && isBlockClear(blockAbove);
  }

  /**
   * Checks if the block is: ~ AIR ~ Of the MatchListener.DESTRUCTIBLE_DECORATION ~ NOT LIQUID
   *
   * @param block the block to check
   * @return if the block is clear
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

  /**
   * Checks if a material is a usable item that has a right-click action. Used to prevent flag
   * placement when using shields, potions, food, etc.
   *
   * @param material The material to check
   * @return true if the item has a use action
   */
  private boolean isUsableItem(Material material) {
    return material == Material.SHIELD
        || material.isEdible()
        || material.name().contains("POTION")
        || material == Material.BOW
        || material == Material.CROSSBOW
        || material == Material.TRIDENT
        || material == Material.FISHING_ROD
        || material == Material.SPYGLASS
        || material.name().contains("BUCKET");
  }
}
