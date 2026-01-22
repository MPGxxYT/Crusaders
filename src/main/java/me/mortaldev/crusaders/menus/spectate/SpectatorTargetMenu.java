package me.mortaldev.crusaders.menus.spectate;

import java.util.*;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.core.Match;
import me.mortaldev.crusaders.modules.match.BaseTeams;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.spectator.CameraMode;
import me.mortaldev.crusaders.modules.spectator.SpectatorManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

/**
 * Menu for NON_PARTICIPANT and EXTERNAL spectators to select which player to spectate.
 *
 * <p>Organized by team, shows player heads that can be clicked to spectate. Also provides a Free
 * Cam option.
 */
public class SpectatorTargetMenu extends InventoryGUI {

  private final SpectatorManager spectatorManager;
  private final Match<?> match;

  public SpectatorTargetMenu(Match<?> match) {
    this.spectatorManager = Main.getInstance().getServices().require(SpectatorManager.class);
    this.match = match;
    // Enable auto-refresh every 10 ticks (0.5 seconds)
    enableAutoRefresh(Main.getInstance(), 10L);
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(
        null,
        6 * 9,
        TextUtil.format("Spectate - " + match.getLobby().getGamemode().getDisplayName()));
  }

  @Override
  public void decorate(Player player) {
    // Get team component from match
    TeamComponent<?, ?> teamComponent = getTeamComponent(match);

    if (teamComponent == null) {
      // No teams - just list all players in a grid
      decorateWithoutTeams(player);
      return;
    }

    // Organize by team
    decorateWithTeams(player, teamComponent);

    // Add Free Cam button (bottom left)
    addButton(45, createFreeCamButton());

    // Add Close button (bottom right)
    addButton(53, createCloseButton());

    super.decorate(player);
  }

  /** Decorates menu when match has teams (CTF, TDM, etc). */
  @SuppressWarnings({"unchecked", "rawtypes"})
  private <T extends Enum<T> & TeamComponent.ITeamData> void decorateWithTeams(
      Player viewer, TeamComponent<T, ?> teamComponent) {
    int row = 1; // Start at row 1

    // Get teams as a list for ordering
    Set<T> teams = teamComponent.getTeams();

    for (T team : teams) {
      int labelSlot = row * 9; // Team label at start of row
      int playerStartSlot = labelSlot + 1; // Players start at position after label

      // Team label
      addButton(labelSlot, createTeamLabelButton(team));

      // Get team players
      Set<Player> teamPlayers = teamComponent.getTeamPlayers(team);
      if (teamPlayers != null) {
        int slot = playerStartSlot;
        for (Player teamPlayer : teamPlayers) {
          if (slot >= labelSlot + 9) break; // Don't overflow to next row

          addButton(slot, createPlayerHeadButton(teamPlayer, team));
          slot++;
        }
      }

      // Move to next row (skip a row for spacing)
      row += 2;
      if (row >= 5) break; // Don't overflow inventory
    }
  }

  /** Decorates menu when match has no teams. */
  private void decorateWithoutTeams(Player viewer) {
    int slot = 10;

    Set<Player> players = match.getLobby().getPlayers();
    for (Player matchPlayer : players) {
      if (slot >= 44) break; // Leave space for buttons at bottom

      addButton(slot, createPlayerHeadButton(matchPlayer, null));
      slot++;
    }
  }

  /** Creates a team label button. */
  private InventoryButton createTeamLabelButton(Object team) {
    return new InventoryButton()
        .creator(
            player -> {
              String teamColor = getTeamColor(team);
              String teamName = getTeamDisplayName(team);

              return ItemStackHelper.builder(getTeamBannerMaterial(team))
                  .name(teamColor + "&l" + teamName)
                  .addLore("&7Team members below")
                  .build();
            })
        .consumer(event -> {}); // No action
  }

  /** Creates a player head button. */
  private InventoryButton createPlayerHeadButton(Player targetPlayer, Object team) {
    return new InventoryButton()
        .creator(
            viewer -> {
              boolean isAlive =
                  targetPlayer.isOnline()
                      && !targetPlayer.isDead()
                      && !spectatorManager.isSpectating(targetPlayer);

              ItemStack head;
              if (isAlive) {
                head = new ItemStack(Material.PLAYER_HEAD);
                String teamColor = team != null ? getTeamColor(team) : "&7";

                SkullMeta meta = (SkullMeta) head.getItemMeta();
                meta.setOwningPlayer(targetPlayer);
                meta.displayName(TextUtil.format(teamColor + targetPlayer.getName()));

                List<Component> lore = new ArrayList<>();
                lore.add(
                    TextUtil.format("&7Health: &c" + Math.round(targetPlayer.getHealth()) + "❤"));

                String playerClass = getPlayerClass(targetPlayer);
                if (playerClass != null) {
                  lore.add(TextUtil.format("&7Class: &e" + playerClass));
                }

                lore.add(TextUtil.format(""));
                lore.add(TextUtil.format("&aClick to spectate"));

                meta.lore(lore);
                head.setItemMeta(meta);
              } else {
                head = new ItemStack(Material.SKELETON_SKULL);

                SkullMeta meta = (SkullMeta) head.getItemMeta();
                meta.displayName(TextUtil.format("&8&m" + targetPlayer.getName() + " &7(Dead)"));
                meta.lore(
                    List.of(
                        TextUtil.format("&7This player is dead"),
                        TextUtil.format("&cCannot spectate")));
                head.setItemMeta(meta);
              }

              return head;
            })
        .consumer(
            event -> {
              Player viewer = (Player) event.getWhoClicked();

              if (targetPlayer.isOnline()
                  && !targetPlayer.isDead()
                  && !spectatorManager.isSpectating(targetPlayer)) {
                viewer.closeInventory();
                spectatorManager.setTarget(viewer, targetPlayer);
                spectatorManager.setCameraMode(viewer, CameraMode.PLAYER_CAM);
                viewer.sendMessage(
                    TextUtil.format("&7Now spectating: &e" + targetPlayer.getName()));
              } else {
                viewer.sendMessage(TextUtil.format("&cThat player cannot be spectated"));
              }
            });
  }

  /** Creates the Free Cam button. */
  private InventoryButton createFreeCamButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ENDER_PEARL)
                    .name("&d&lFree Cam Mode")
                    .addLore("&7Fly freely around the map")
                    .addLore("&7No player restrictions")
                    .addLore("")
                    .addLore("&eClick to enable")
                    .build())
        .consumer(
            event -> {
              Player viewer = (Player) event.getWhoClicked();
              viewer.closeInventory();
              spectatorManager.setCameraMode(viewer, CameraMode.FREE_CAM);
              viewer.sendMessage(TextUtil.format("&7Switched to &d&lFree Cam &7mode"));
            });
  }

  /** Creates the Close button. */
  private InventoryButton createCloseButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.BARRIER)
                    .name("&c&lClose")
                    .addLore("&7Return to spectating")
                    .build())
        .consumer(event -> event.getWhoClicked().closeInventory());
  }

  // ========== Helper Methods ==========

  @SuppressWarnings("unchecked")
  private TeamComponent<?, ?> getTeamComponent(Match<?> match) {
    return (TeamComponent<?, ?>) match.getContext().getComponent("team").orElse(null);
  }

  private String getTeamColor(Object team) {
    if (team instanceof BaseTeams ctfTeam) {
      return ctfTeam == BaseTeams.RED ? "&c" : "&9";
    }
    // Add other team types here as needed
    return "&7";
  }

  private String getTeamDisplayName(Object team) {
    if (team instanceof BaseTeams ctfTeam) {
      return ctfTeam.getDisplayName();
    }
    // Add other team types here as needed
    return team.toString();
  }

  private Material getTeamBannerMaterial(Object team) {
    if (team instanceof BaseTeams ctfTeam) {
      return ctfTeam == BaseTeams.RED ? Material.RED_BANNER : Material.BLUE_BANNER;
    }
    // Add other team types here as needed
    return Material.WHITE_BANNER;
  }

  private String getPlayerClass(Player player) {
    Profile profile =
        Main.getInstance().getServices().profiles().getByIDCreate(player.getUniqueId().toString());
    if (profile != null && profile.getClassesID() != null) {
      Optional<Classes> classesOptional =
          Main.getInstance().getServices().classesManager().getByID(profile.getClassesID());
      if (classesOptional.isEmpty()) {
        return "N/A";
      }
      return classesOptional.get().getName();
    }
    return null;
  }
}
