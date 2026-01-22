package me.mortaldev.crusaders.modules.lobby;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.buttons.Button;
import me.mortaldev.crusaders.modules.buttons.ButtonManager;
import me.mortaldev.crusaders.modules.itemsadder.ItemsAdderAPI;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.BaseTeams;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * CTF-specific lobby handler.
 * Provides 2-team selection (RED vs BLUE) with team preference tracking.
 */
public class CTFGamemodeHandler implements IGamemodeHandler {

  private final LinkedHashMap<Player, TeamComponent.ITeamData> preferredTeam = new LinkedHashMap<>();

  @Override
  public void registerButtons(ButtonManager buttonManager, Lobby lobby) {
    // Register team selection buttons
    buttonManager.registerButton(createTeamButton(BaseTeams.RED, lobby));
    buttonManager.registerButton(createTeamButton(BaseTeams.BLUE, lobby));

    // Ultimate and Class buttons are registered globally in Lobby constructor
    // Leave button is registered globally in Lobby constructor
  }

  @Override
  public void giveLobbyItems(Player player, ButtonManager buttonManager) {
    player.getInventory().clear();

    // Team selection buttons (slots 0-1)
    buttonManager.giveButton(player, getTeamButtonId(BaseTeams.RED), 0);
    buttonManager.giveButton(player, getTeamButtonId(BaseTeams.BLUE), 1);

    // Ultimate button (slot 4) - registered globally
    buttonManager.giveButton(player, "ultimate_selector", 4);

    // Class button (slot 7) - registered globally
    buttonManager.giveButton(player, "class_selector", 7);

    // Leave button (slot 8) - registered globally
    buttonManager.giveButton(player, "leave", 8);
  }

  @Override
  public void handlePlayerJoin(Player player) {
    // Set random team preference on join
    TeamComponent.ITeamData randomTeam = new Random().nextBoolean() ? BaseTeams.RED : BaseTeams.BLUE;
    setTeamPreference(player, randomTeam);
  }

  @Override
  public void handlePlayerLeave(Player player) {
    preferredTeam.remove(player);
  }

  @Override
  public TeamComponent.ITeamData getTeamForPlayer(Player player) {
    return preferredTeam.get(player);
  }

  @Override
  public void setTeamPreference(Player player, TeamComponent.ITeamData team) {
    if (!(team instanceof BaseTeams)) {
      Main.warn("Invalid team type for CTF: " + team.getClass().getSimpleName());
      return;
    }
    preferredTeam.put(player, team);
  }

  @Override
  public List<BaseTeams> getTeams() {
    return Arrays.asList(BaseTeams.values());
  }

  @Override
  public boolean canStartMatch(int playerCount) {
    // CTF requires at least minPlayers from gamemode config
    // This is checked in Lobby, so just return true here
    return true;
  }

  @Override
  public Map<Player, TeamComponent.ITeamData> getTeamPreferences() {
    return new HashMap<>(preferredTeam);
  }

  @Override
  public void cleanup() {
    preferredTeam.clear();
  }

  /**
   * Gets the button ID for a specific team.
   *
   * @param team The team
   * @return Button ID string
   */
  private String getTeamButtonId(BaseTeams team) {
    return switch (team) {
      case BLUE -> "blue_team";
      case RED -> "red_team";
    };
  }

  /**
   * Creates a team selection button for the lobby.
   *
   * @param team The team this button represents
   * @param lobby The lobby instance
   * @return The configured button
   */
  private Button createTeamButton(BaseTeams team, Lobby lobby) {
    String id = getTeamButtonId(team);
    return new Button(id)
        .creator(
            player -> {
              long teamSize = getTeamPlayerCount(team, lobby);
              int maxPerTeam = lobby.getGamemode().getMaxPerTeam();
              return ItemStackHelper.builder(
                      ItemsAdderAPI.getCustomStack(id, team.getBlockMaterial()))
                  .name(team.getColorCode() + "Join " + "&l" + team.getDisplayName() + " Team")
                  .addLore(
                      "&7Click to join "
                          + team.getColorCode()
                          + "&l"
                          + team.getDisplayName()
                          + " Team.")
                  .addLore("&7Teams will auto balance if uneven.")
                  .addLore("")
                  .addLore(
                      "&fPlayers: "
                          + team.getColorCode()
                          + teamSize
                          + "&7/"
                          + maxPerTeam)
                  .build();
            })
        .consumer(event -> handleTeamSelection(event.getPlayer(), team, lobby));
  }

  @Override
  public void handleTeamSelection(Player player, BaseTeams team, Lobby lobby) {
    BaseTeams currentTeam = (BaseTeams) preferredTeam.get(player);

    if (team.equals(currentTeam)) {
      player.sendMessage(
          TextUtil.format(
              "&7You're already on the "
                  + team.getColorCode()
                  + "&l"
                  + team.getDisplayName()
                  + " Team&7."));
      return;
    }

    // Update team preference (LinkedHashMap preserves insertion order)
    preferredTeam.put(player, team);

    player.sendMessage(
        TextUtil.format(team.getColorCode() + "You joined &l" + team.getDisplayName() + " Team!"));
    player.sendMessage(TextUtil.format("&7Teams will auto balance if uneven."));

    // Update both team buttons for all players
    lobby.getButtonManager().updateButton(getTeamButtonId(BaseTeams.RED));
    lobby.getButtonManager().updateButton(getTeamButtonId(BaseTeams.BLUE));
  }


  /**
   * Gets the number of players who have selected a specific team.
   *
   * @param team The team to check
   * @param lobby The lobby instance
   * @return Player count for this team
   */
  private int getTeamPlayerCount(BaseTeams team, Lobby lobby) {
    return (int) preferredTeam.entrySet().stream()
        .filter(entry -> lobby.getPlayers().contains(entry.getKey()))
        .filter(entry -> entry.getValue() == team)
        .count();
  }
}
