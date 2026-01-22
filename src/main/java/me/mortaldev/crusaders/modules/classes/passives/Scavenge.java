package me.mortaldev.crusaders.modules.classes.passives;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.PassivesWrapper;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.classes.trait.Passive;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.components.BuildingComponent;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class Scavenge extends Passive implements Listen {

  private static class Singleton {
    private static final Scavenge INSTANCE = new Scavenge();
  }

  public static Scavenge getInstance() {
    return Singleton.INSTANCE;
  }

  private final Set<UUID> trackingPlayers = new HashSet<>();

  private Scavenge() {}

  @Override
  public void apply(Lobby lobby, Player player) {
    trackingPlayers.add(player.getUniqueId());
  }

  @Override
  public void remove(Lobby lobby, Player player) {
    trackingPlayers.remove(player.getUniqueId());
  }

  @Override
  public void cleanup(Lobby lobby) {
    trackingPlayers.clear();
  }

  @EventHandler(priority = EventPriority.LOWEST)
  public void onBreak(BlockBreakEvent event) {
    if (event.isCancelled()) {
      Main.debugLog("Scavenge: Event cancelled, skipping");
      return;
    }

    Player player = event.getPlayer();
    Main.debugLog("Scavenge: Player " + player.getName() + " broke a block");

    // Get lobby and verify match exists
    Lobby lobby = Main.getInstance().getServices().lobbyManager().getLobbyByPlayer(player);
    if (lobby == null || lobby.getMatch() == null) {
      Main.debugLog("Scavenge: No lobby or match found for player");
      return;
    }

    if (!trackingPlayers.contains(player.getUniqueId())) {
      return;
    }

    // Get building component to check if this is a placed block
    MatchContext context = lobby.getMatch().getContext();
    Optional<BuildingComponent<?, ?>> buildingComponentOptional =
        context.getComponent("building");
    if (buildingComponentOptional.isEmpty()) {
      Main.debugLog("Scavenge: No building component found");
      return;
    }

    BuildingComponent<?, ?> buildingComponent = buildingComponentOptional.get();
    if (!buildingComponent.isPlacedBlock(event.getBlock())) {
      Main.debugLog("Scavenge: Block was not placed by a player, skipping");
      return; // Don't give items for natural blocks
    }

    Main.debugLog("Scavenge: Block was placed by a player, processing...");

    // Get the player's team to determine which block material to give
    Optional<TeamComponent<?, ?>> teamComponentOptional = context.getComponent("team");
    if (teamComponentOptional.isEmpty()) {
      Main.warn("Failed to get team component for Scavenge Passive");
      return;
    }

    TeamComponent<?, ?> teamComponent = teamComponentOptional.get();
    Object playerTeam = teamComponent.getPlayerTeam(player);
    if (playerTeam == null) {
      Main.debugLog("Scavenge: Player has no team");
      return;
    }

    // Get the player's team block material
    Material blockMaterial;
    try {
      blockMaterial =
          (Material) playerTeam.getClass().getMethod("getBlockMaterial").invoke(playerTeam);
    } catch (Exception e) {
      Main.warn("Failed to get block material for player's team: " + e.getMessage());
      return;
    }

    Main.debugLog("Scavenge: Giving player " + blockMaterial.name());

    // Give the player their team's block
    ItemStack teamBlock = new ItemStack(blockMaterial, PassivesWrapper.Scavenge.blocksPerBreak());
    player.getInventory().addItem(teamBlock);
  }

  @Override
  public String getDefaultName() {
    return "Scavenge";
  }

  @Override
  public String getDefaultDescription() {
    return "Allows you to obtain any block you break.";
  }
}
