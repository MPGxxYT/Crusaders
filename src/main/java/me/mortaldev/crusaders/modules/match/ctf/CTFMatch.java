package me.mortaldev.crusaders.modules.match.ctf;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.buttons.Button;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.Passive;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.AbstractMatch;
import me.mortaldev.crusaders.modules.match.IMatchPhase;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.ultimates.UltimateManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

public class CTFMatch extends AbstractMatch<CTFMatch> {

  // Constants
  private static final int MAX_PLAYERS_PER_TEAM = Gamemode.CTF.getMaxPlayers();
  private static final int TEAM_BLOCKS_AMOUNT = 10;
  private static final String BUTTON_ID_ULTIMATE = "ultDiamond";

  // Match phases
  private final List<IMatchPhase<CTFMatch>> phases = new ArrayList<>();
  private IMatchPhase<CTFMatch> currentPhase;
  private int currentPhaseIndex = -1;

  // Team management (thread-safe with caching for performance)
  private final ConcurrentHashMap<UUID, CTFTeam> teams = new ConcurrentHashMap<>();
  private final ConcurrentHashMap<CTFTeam, Set<UUID>> teamCache = new ConcurrentHashMap<>();

  // Match state
  private volatile boolean isEnded = false;
  private volatile boolean allowPVP = false;

  /**
   * Creates a new CTF match for the given lobby. Initializes phases and registers buttons.
   *
   * @param lobby The lobby this match belongs to
   */
  public CTFMatch(Lobby lobby) {
    super(lobby);
    addPhase(new CTFBuildPhase());
    addPhase(new CTFPVPPhase());

    // Register ultimate button with the lobby's ButtonManager
    lobby.getButtonManager().registerButton(createUltimateDiamondButton());
  }

  /**
   * Sets whether PVP is allowed in the current phase.
   *
   * @param allowPVP true to enable PVP, false to disable
   */
  public void setAllowPVP(boolean allowPVP) {
    this.allowPVP = allowPVP;
  }

  /**
   * Creates the ultimate diamond button that players can use to activate their ultimate ability.
   *
   * @return Configured Button for ultimate activation
   */
  private Button createUltimateDiamondButton() {
    ItemStack diamondStack =
        ItemStackHelper.builder(Material.DIAMOND).name("&3&lUltimate &7(right-click)").build();
    return new Button(BUTTON_ID_ULTIMATE)
        .creator(player -> diamondStack)
        .consumer(this::handleUltimateActivation);
  }

  /**
   * Handles ultimate activation when a player uses the ultimate diamond.
   *
   * @param event The player interact event
   */
  private void handleUltimateActivation(PlayerInteractEvent event) {
    Player player = event.getPlayer();

    try {
      Profile profile = ProfileManager.getInstance().getByIDCreate(player.getUniqueId().toString());

      UltimateManager.getInstance()
          .getByID(profile.getUltimateID())
          .ifPresent(
              ultimate -> {
                // Remove the diamond from inventory
                if (event.getHand() != null) {
                  player.getInventory().setItem(event.getHand(), new ItemStack(Material.AIR));
                }

                // Execute the ultimate
                ultimate.execute(event);

                // Restart ultimate timer if in PVP phase
                if (getCurrentPhase() instanceof CTFPVPPhase ctfpvpPhase) {
                  ctfpvpPhase.beginUltimateTimer(this);
                }
              });
    } catch (Exception e) {
      Main.severe("Error activating ultimate for player " + player.getName());
      e.printStackTrace();
    }
  }

  /**
   * Starts the CTF match. Validates phases, sorts teams, equips players, and begins first phase.
   */
  @Override
  public void start() {
    try {
      if (phases.isEmpty()) {
        Main.warn("Cannot start a match with no phases for lobby: " + lobby.getId());
        LobbyManager.getInstance().closeLobby(lobby);
        return;
      }

      Main.log("Starting CTF match for lobby: " + lobby.getId());

      // Sort players into teams
      sortTeams();

      // Setup team names and tab list
      setupTeamNamesAndTab();

      // Equip all players with their selected classes
      lobby.getPlayers().forEach(this::equipClass);

      // Start the first phase
      nextPhase();
    } catch (Exception e) {
      Main.severe("Error starting match for lobby " + lobby.getId());
      e.printStackTrace();
      LobbyManager.getInstance().closeLobby(lobby);
    }
  }

  /**
   * Removes all active passives and abilities from a player, cleaning up any effects.
   *
   * @param player The player to clean up
   */
  public void clearPlayerEffects(Player player) {
    Classes classes = getPlayerClass(player);
    if (classes == null) {
      return;
    }

    try {
      for (Ability ability : classes.getAbilities()) {
        ability.remove(getLobby(), player);
      }
      for (Passive passive : classes.getPassives()) {
        passive.remove(getLobby(), player);
      }
    } catch (Exception e) {
      Main.severe("Error clearing effects for player " + player.getName());
      e.printStackTrace();
    }
  }

  /**
   * Spawns a player at their team's spawn location. That's it.
   *
   * @param player The player to spawn
   */
  public void spawn(Player player) {
    try {
      Location location = getPlayerSpawn(player);
      if (location == null) {
        Main.warn("Spawn location is null for player " + player.getName());
        return;
      }

      player.teleport(location);
    } catch (Exception e) {
      Main.severe("Error spawning player " + player.getName());
      e.printStackTrace();
    }
  }

  @Override
  public Location getPlayerSpawn(Player player) {
    CTFTeam team = teams.get(player.getUniqueId());
    if (team == null) {
      Main.warn("Cannot spawn player " + player.getName() + " - no team assigned");
      return null;
    }

    Template template = lobby.getMap().getTemplate();
    World world = lobby.getWorld();
    String spawnPointName = team.getName().toLowerCase() + "Spawn";

    var point = template.getPointWithWorld(spawnPointName, world);
    if (point == null) {
      Main.warn("Spawn point '" + spawnPointName + "' not found for player " + player.getName());
      return null;
    }
    return point.getLocation();
  }

  /**
   * Sorts players into RED and BLUE teams based on preferences and balancing rules.
   *
   * <p>Algorithm:
   *
   * <ol>
   *   <li>Respect player team preferences (first-come-first-served)
   *   <li>Enforce max team size (6 players or balanced split)
   *   <li>Randomly assign players without preferences
   *   <li>Balance teams if uneven player count
   * </ol>
   */
  public void sortTeams() {
    Map<Player, CTFTeam> preferredTeams = lobby.getPreferredTeam();
    Set<Player> allPlayers = lobby.getPlayers();
    int totalPlayers = allPlayers.size();

    // Calculate max team size: hard cap of 6, or balanced split for uneven numbers
    int balancedMax = (totalPlayers + 1) / 2; // For uneven numbers, one team will be larger
    int maxTeamSize = Math.min(MAX_PLAYERS_PER_TEAM, balancedMax);

    List<Player> redPrefs = new ArrayList<>();
    List<Player> bluePrefs = new ArrayList<>();
    List<Player> noPrefs = new ArrayList<>();

    // 1. Separate players based on preference
    for (Player player : allPlayers) {
      CTFTeam preference = preferredTeams.get(player);
      if (preference == CTFTeam.RED) {
        redPrefs.add(player);
      } else if (preference == CTFTeam.BLUE) {
        bluePrefs.add(player);
      } else {
        noPrefs.add(player);
      }
    }

    // The LinkedHashMap from getPreferredTeam() preserves insertion order.
    // To respect "first come, first served", we sort our preference lists based on their original
    // index.
    List<Player> orderedPrefs = new ArrayList<>(preferredTeams.keySet());
    redPrefs.sort(Comparator.comparingInt(orderedPrefs::indexOf));
    bluePrefs.sort(Comparator.comparingInt(orderedPrefs::indexOf));

    // 2. Assign players with preferences, respecting team size limits
    List<Player> redTeam = new ArrayList<>();
    List<Player> blueTeam = new ArrayList<>();
    List<Player> unassigned = new ArrayList<>(noPrefs);

    for (Player p : redPrefs) {
      if (redTeam.size() < maxTeamSize) redTeam.add(p);
      else unassigned.add(p);
    }
    for (Player p : bluePrefs) {
      if (blueTeam.size() < maxTeamSize) blueTeam.add(p);
      else unassigned.add(p);
    }

    // 3. Assign unassigned players (no-prefs and overflowed prefs) to fill teams
    Collections.shuffle(unassigned); // Shuffle to randomize filler assignment
    for (Player p : unassigned) {
      if (redTeam.size() < blueTeam.size()) {
        redTeam.add(p);
      } else {
        blueTeam.add(p);
      }
    }

    // 4. Finalize team assignments and build cache
    Set<UUID> redUUIDs = ConcurrentHashMap.newKeySet();
    Set<UUID> blueUUIDs = ConcurrentHashMap.newKeySet();

    redTeam.forEach(
        p -> {
          UUID uuid = p.getUniqueId();
          teams.put(uuid, CTFTeam.RED);
          redUUIDs.add(uuid);
        });
    blueTeam.forEach(
        p -> {
          UUID uuid = p.getUniqueId();
          teams.put(uuid, CTFTeam.BLUE);
          blueUUIDs.add(uuid);
        });

    // Update cache for O(1) team lookups
    teamCache.put(CTFTeam.RED, redUUIDs);
    teamCache.put(CTFTeam.BLUE, blueUUIDs);

    Main.log(
        "Teams sorted for lobby "
            + lobby.getId()
            + ": RED="
            + redTeam.size()
            + ", BLUE="
            + blueTeam.size());
  }

  /**
   * Sets up team-colored names in tab, overhead, and chat, and organizes the tab list. This method
   * adds teams to each player's scoreboard (which may be managed by the sidebar system).
   */
  private void setupTeamNamesAndTab() {
    // We'll set up teams on each player's individual scoreboard
    // This way it works with the sidebar system
    for (Player player : lobby.getPlayers()) {
      setupPlayerTeamFormatting(player);
    }

    Main.log("Team names and tab list configured for lobby: " + lobby.getId());
  }

  /**
   * Sets up team formatting for a single player on their current scoreboard. This is called both
   * initially and whenever a player's scoreboard changes.
   */
  public void setupPlayerTeamFormatting(Player player) {
    CTFTeam playerTeam = getPlayerTeam(player);
    if (playerTeam == null) {
      return;
    }
    Scoreboard scoreboard = player.getScoreboard();

    // Create or get teams for this scoreboard
    // Use "a_" and "b_" prefixes so blue (a_blue) appears before red (b_red) in tab list
    Team blueScoreboardTeam = scoreboard.getTeam("a_blue");
    if (blueScoreboardTeam == null) {
      blueScoreboardTeam = scoreboard.registerNewTeam("a_blue");
      blueScoreboardTeam.prefix(
          TextUtil.format(
              CTFTeam.BLUE.getColorCode()
                  + "&l"
                  + CTFTeam.BLUE.getName().toUpperCase()
                  + CTFTeam.BLUE.getColorCode()
                  + " "));
      blueScoreboardTeam.color(NamedTextColor.BLUE);
      blueScoreboardTeam.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.FOR_OWN_TEAM);
    }

    Team redScoreboardTeam = scoreboard.getTeam("b_red");
    if (redScoreboardTeam == null) {
      redScoreboardTeam = scoreboard.registerNewTeam("b_red");
      redScoreboardTeam.prefix(
          TextUtil.format(
              CTFTeam.RED.getColorCode()
                  + "&l"
                  + CTFTeam.RED.getName().toUpperCase()
                  + CTFTeam.RED.getColorCode()
                  + " "));
      redScoreboardTeam.color(NamedTextColor.RED);
      redScoreboardTeam.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.FOR_OWN_TEAM);
    }

    // Add ALL players to their teams (so everyone sees everyone's team colors)
    for (Player p : lobby.getPlayers()) {
      CTFTeam team = getPlayerTeam(p);
      if (team == null) {
        continue;
      }

      // Remove from any existing team first
      org.bukkit.scoreboard.Team currentTeam = scoreboard.getPlayerTeam(p);
      if (currentTeam != null) {
        currentTeam.removeEntry(p.getName());
      }

      // Add to appropriate team
      if (team == CTFTeam.RED) {
        redScoreboardTeam.addEntry(p.getName());
      } else if (team == CTFTeam.BLUE) {
        blueScoreboardTeam.addEntry(p.getName());
      }
    }
  }

  /** Removes team formatting from all players in the match. */
  private void clearTeamNamesAndTab() {
    org.bukkit.scoreboard.Scoreboard scoreboard = Bukkit.getScoreboardManager().getMainScoreboard();

    for (Player player : lobby.getPlayers()) {
      // Remove from scoreboard teams
      org.bukkit.scoreboard.Team currentTeam = scoreboard.getPlayerTeam(player);
      if (currentTeam != null) {
        currentTeam.removeEntry(player.getName());
      }

      // Reset to main scoreboard
      player.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());
    }
  }

  /**
   * Gets the team a player is assigned to.
   *
   * @param player The player to check
   * @return The player's team, or null if not assigned
   */
  public CTFTeam getPlayerTeam(Player player) {
    if (player == null) {
      return null;
    }
    return teams.get(player.getUniqueId());
  }

  /**
   * Gets the team a player is assigned to.
   *
   * @param player The player to check
   * @return The player's team, or null if not assigned
   */
  public CTFTeam getOpposingPlayerTeam(Player player) {
    if (player == null) {
      return null;
    }
    CTFTeam ctfTeam = teams.get(player.getUniqueId());
    return switch (ctfTeam) {
      case RED -> CTFTeam.BLUE;
      case BLUE -> CTFTeam.RED;
      default -> null;
    };
  }

  /**
   * Gets all players on a specific team. Uses cached team membership for O(1) lookup.
   *
   * @param ctfTeam The team to get players for
   * @return Set of online players on the team (nulls filtered out)
   */
  public Set<Player> getTeam(CTFTeam ctfTeam) {
    Set<UUID> teamUUIDs = teamCache.get(ctfTeam);
    if (teamUUIDs == null) {
      return Collections.emptySet();
    }
    return teamUUIDs.stream()
        .map(Bukkit::getPlayer)
        .filter(Objects::nonNull)
        .collect(Collectors.toSet());
  }

  /**
   * Gets all players on the enemy team. Uses cached team membership for O(1) lookup.
   *
   * @param ctfTeam The team to get enemies for
   * @return Set of online players on the opposing team (nulls filtered out)
   */
  public Set<Player> getEnemyTeam(CTFTeam ctfTeam) {
    CTFTeam enemyTeam = (ctfTeam == CTFTeam.RED) ? CTFTeam.BLUE : CTFTeam.RED;
    return getTeam(enemyTeam);
  }

  /**
   * Equips a player with their selected class loadout, abilities, passives, and team blocks.
   *
   * @param player The player to equip
   */
  public void equipClass(Player player) {
    try {
      player.closeInventory();
      player.getInventory().clear();

      Classes classes = getPlayerClass(player);
      CTFTeam ctfTeam = teams.get(player.getUniqueId());

      if (classes == null) {
        Main.warn("Cannot equip class for player " + player.getName() + " - no class found");
        return;
      }

      if (ctfTeam == null) {
        Main.warn("Cannot equip class for player " + player.getName() + " - no team assigned");
        return;
      }

      int nextSlot = 0;

      // 1. Equip loadout items (weapons, tools, armor)
      nextSlot = equipLoadoutItems(player, classes, ctfTeam, nextSlot);

      // 2. Equip and apply abilities
      nextSlot = equipAbilities(player, classes, nextSlot);

      // 3. Apply passive effects
      applyPassives(player, classes);

      // 4. Give team blocks (only during build phase)
      if (!(getCurrentPhase() instanceof CTFPVPPhase)) {
        player.getInventory().setItem(nextSlot, createTeamBlocks(classes, ctfTeam));
      }
    } catch (Exception e) {
      Main.severe("Error equipping class for player " + player.getName());
      e.printStackTrace();
    }
  }

  /**
   * Equips loadout items from the player's class.
   *
   * @return The next available inventory slot
   */
  private int equipLoadoutItems(Player player, Classes classes, CTFTeam team, int startSlot) {
    int slot = startSlot;
    for (LoadoutItem loadoutItem : classes.getLoadout()) {
      ItemStack itemStack = loadoutItem.getAdjustedStack();
      Material type = itemStack.getType();
      EquipmentSlot equipmentSlot = type.getEquipmentSlot();

      if (equipmentSlot == EquipmentSlot.HAND || equipmentSlot == EquipmentSlot.OFF_HAND) {
        // Handheld items go in hotbar
        player.getInventory().setItem(slot, itemStack);
        slot++;
      } else {
        // Armor goes in armor slots, dyed to team color if applicable
        if (Tag.ITEMS_DYEABLE.isTagged(type)) {
          itemStack.editMeta(
              meta -> {
                if (meta instanceof LeatherArmorMeta armorMeta) {
                  armorMeta.setColor(team.getColor());
                }
              });
        }
        player.getInventory().setItem(equipmentSlot, itemStack);
      }
    }
    return slot;
  }

  /**
   * Equips ability items and applies their effects.
   *
   * @return The next available inventory slot
   */
  private int equipAbilities(Player player, Classes classes, int startSlot) {
    int slot = startSlot;
    for (Ability ability : classes.getAbilities()) {
      ability.apply(getLobby(), player);

      LoadoutItem loadoutItem = ability.getLoadoutItem();
      if (loadoutItem != null) {
        player.getInventory().setItem(slot, loadoutItem.getAdjustedStack());
        slot++;
      }
    }
    return slot;
  }

  /** Applies all passive effects from the player's class. */
  private void applyPassives(Player player, Classes classes) {
    classes.getPassives().forEach(passive -> passive.apply(getLobby(), player));
  }

  /**
   * Creates a stack of team-colored blocks for building.
   *
   * @param classes The player's class (may affect block type in future)
   * @param team The player's team
   * @return ItemStack of team blocks
   */
  private ItemStack createTeamBlocks(Classes classes, CTFTeam team) {
    // TODO: classes will be used in the future for block adjustments
    // (some classes get them as a part of their passive/active)
    ItemStack itemStack = new ItemStack(team.getBlockMaterial());
    itemStack.setAmount(TEAM_BLOCKS_AMOUNT);
    return itemStack;
  }

  /**
   * Gets the class selected by a player. Falls back to first available class if none selected.
   *
   * @param player The player to get the class for
   * @return The player's Classes, or null if no classes exist
   */
  private Classes getPlayerClass(Player player) {
    try {
      Profile profile = ProfileManager.getInstance().getByIDCreate(player.getUniqueId().toString());

      Optional<Classes> optionalClasses =
          ClassesManager.getInstance().getByID(profile.getClassesID());

      if (optionalClasses.isEmpty()) {
        // No class selected - assign first available class
        Optional<Classes> first = ClassesManager.getInstance().getSet().stream().findFirst();

        if (first.isEmpty()) {
          Main.warn(
              "No classes found in ClassesManager. Cannot equip class for player "
                  + player.getName());
          return null;
        }

        // Update profile with default class
        profile.setClassesID(first.get().getId());
        ProfileManager.getInstance().update(profile);
        return first.get();
      }

      return optionalClasses.get();
    } catch (Exception e) {
      Main.severe("Error getting class for player " + player.getName());
      e.printStackTrace();
      return null;
    }
  }

  @Override
  public boolean isEnded() {
    return isEnded;
  }

  /** Ends the match, cleaning up phases, player effects, and closing the lobby. */
  @Override
  public void end() {
    try {
      Main.log("Ending match for lobby: " + lobby.getId());

      // End current phase
      if (currentPhase != null) {
        currentPhase.end(this);
        currentPhase = null;
      }

      isEnded = true;

      // Clean up all players
      lobby
          .getPlayers()
          .forEach(
              player -> {
                try {
                  clearPlayerEffects(player);
                  player.closeInventory();
                  player.getInventory().clear();
                } catch (Exception e) {
                  Main.severe("Error cleaning up player " + player.getName() + " after match end");
                  e.printStackTrace();
                }
              });

      // Clear team names and tab list
      clearTeamNamesAndTab();

      // Clear team data
      teams.clear();
      teamCache.clear();

      Main.log("Match has ended for lobby: " + lobby.getId());
    } catch (Exception e) {
      Main.severe("Error ending match for lobby " + lobby.getId());
      e.printStackTrace();
    } finally {
      // Always try to close lobby, even if cleanup fails
      LobbyManager.getInstance().closeLobby(lobby);
    }
  }

  @Override
  public Set<Material> getPlaceableBlockTypes() {
    return Set.of(CTFTeam.RED.getBlockMaterial(), CTFTeam.BLUE.getBlockMaterial());
  }

  @Override
  public boolean isPlayerDead(Player player) {
    if (player == null) {
      return false;
    }

    // Check if current phase is CTFPVPPhase and if player is spectating
    if (getCurrentPhase() instanceof CTFPVPPhase pvpPhase) {
      if (pvpPhase.getSpectatorCameraManager() != null) {
        return pvpPhase.getSpectatorCameraManager().isSpectating(player);
      }
    }

    return false;
  }

  @Override
  public void addPhase(IMatchPhase<CTFMatch> phase) {
    phases.add(phase);
  }

  @Override
  public boolean isAllowPVP() {
    return allowPVP;
  }

  @Override
  public void removePhase(IMatchPhase<CTFMatch> phase) {
    phases.remove(phase);
  }

  /**
   * Advances to the next phase of the match. Ends current phase and starts next, or ends the match
   * if no phases remain.
   */
  @Override
  public void nextPhase() {
    try {
      // End current phase
      if (currentPhase != null) {
        Main.log(
            "Ending phase "
                + currentPhase.getClass().getSimpleName()
                + " for lobby "
                + lobby.getId());
        currentPhase.end(this);
      }

      // Move to next phase
      currentPhaseIndex++;

      if (currentPhaseIndex < phases.size()) {
        IMatchPhase<CTFMatch> nextPhase = phases.get(currentPhaseIndex);
        setCurrentPhase(nextPhase);
        Main.log(
            "Starting phase "
                + nextPhase.getClass().getSimpleName()
                + " for lobby "
                + lobby.getId());
        currentPhase.start(this);
      } else {
        // No more phases - end the match
        Main.log("All phases complete for lobby " + lobby.getId() + " - ending match");
        end();
      }
    } catch (Exception e) {
      Main.severe("Error transitioning to next phase for lobby " + lobby.getId());
      e.printStackTrace();
      end(); // Fail-safe: end the match if phase transition fails
    }
  }

  @Override
  public IMatchPhase<CTFMatch> getCurrentPhase() {
    return currentPhase;
  }

  @Override
  public void setCurrentPhase(IMatchPhase<CTFMatch> phase) {
    this.currentPhase = phase;
  }

  // <editor-fold desc="Getters">

  public Lobby getLobby() {
    return lobby;
  }

  public List<IMatchPhase<CTFMatch>> getPhases() {
    return phases;
  }

  public int getCurrentPhaseIndex() {
    return currentPhaseIndex;
  }

  public Map<UUID, CTFTeam> getTeams() {
    return teams;
  }

  // </editor-fold>

  /**
   * Clears the team cache. Should be called if team membership changes after sortTeams(). Currently
   * unused but preserved for future dynamic team changes.
   */
  @SuppressWarnings("unused")
  private void clearTeamCache() {
    teamCache.clear();
  }
}
