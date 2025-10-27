package me.mortaldev.crusaders.modules.match.ctf;

import java.util.*;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.CTFConfig;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.components.*;
import me.mortaldev.crusaders.modules.match.core.Match;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Component-based CTF match implementation. Uses modular components for team management, scoring,
 * flags, spawning, building, ultimates, and capture points.
 */
public class CTFMatch extends Match<CTFContext> {

  // Components
  private TeamComponent<CTFTeam> teamComponent;
  private FlagComponent<CTFTeam> flagComponent;
  private ScoringComponent<CTFTeam> scoringComponent;
  private SpawnComponent<CTFTeam> spawnComponent;
  private BuildingComponent<CTFTeam> buildingComponent;
  private UltimateComponent ultimateComponent;
  private CapturePointComponent<CTFTeam> capturePointComponent;

  private CTFConfig config;

  public CTFMatch(Lobby lobby) {
    super(lobby, new CTFContext(lobby));

    // Load configuration
    config = CTFConfig.getInstance();

    // Initialize and register all components
    initializeComponents();

    // Add phases
    addPhase(new CTFBuildPhase());
    addPhase(new CTFPVPPhase());
  }

  /** Initializes all components with configuration from CTFConfig. */
  private void initializeComponents() {
    // 1. Team Component
    teamComponent =
        new TeamComponent<>(
            CTFTeam.class, config.getMaxPlayersPerTeam()) {
          @Override
          protected Map<Player, CTFTeam> getPreferredTeams(Lobby lobby) {
            return lobby.getPreferredTeam();
          }
        };
    addComponent(teamComponent);

    // 2. Flag Component
    flagComponent =
        new FlagComponent<>(
            CTFTeam.class,
            config.getFlagAutoReturnTime(),
            config.isFlagEnableAutoReturn(),
            config.isFlagEnableSneakReturn(),
            config.getFlagSneakReturnTime());
    addComponent(flagComponent);

    // Set up flag callbacks
    flagComponent.setCaptureCallback(this::onFlagCaptured);
    flagComponent.setDropCallback(this::onFlagDropped);
    flagComponent.setPickupCallback(this::onFlagPickedUp);
    flagComponent.setReturnCallback(this::onFlagReturned);

    // 3. Scoring Component
    scoringComponent =
        new ScoringComponent<>(
            CTFTeam.class,
            config.getScoringPointsToWin(),
            config.getScoringPointsPerCapture(),
            config.isScoringAllowDraw());
    addComponent(scoringComponent);

    // Set up scoring callbacks
    scoringComponent.setWinCallback(this::onTeamWin);
    scoringComponent.setScoreCallback(this::onTeamScore);

    // 4. Spawn Component
    spawnComponent =
        new SpawnComponent<>(
            CTFTeam.class, config.getRespawnDelay(), config.isRespawnEnableSpectatorMode());
    addComponent(spawnComponent);

    // Set up spawn callbacks
    spawnComponent.setRespawnCallback(this::onPlayerRespawn);
    spawnComponent.setDeathCallback(this::onPlayerDeath);

    // 5. Building Component
    Set<Material> allowedBlocks = new HashSet<>();
    allowedBlocks.add(config.getRedTeamBlockMaterial());
    allowedBlocks.add(config.getBlueTeamBlockMaterial());
    // Add other allowed blocks from config if available

    buildingComponent =
        new BuildingComponent<>(
            CTFTeam.class,
            allowedBlocks,
            config.getBuildingMaxHeight(),
            config.getBuildingMinHeight(),
            config.isBuildingProtectTeamBlocks());
    addComponent(buildingComponent);

    // 6. Ultimate Component
    List<Location> ultimateLocations = new ArrayList<>();
    // TODO: Load ultimate spawn locations from template

    ultimateComponent =
        new UltimateComponent(
            ultimateLocations,
            config.getUltimateSpawnInterval(),
            config.getUltimateMaterial(),
            config.getUltimateName());
    addComponent(ultimateComponent);

    // Set up ultimate callbacks
    ultimateComponent.setPickupCallback(this::onUltimatePickup);
    ultimateComponent.setSpawnCallback(this::onUltimateSpawn);

    // 7. Capture Point Component
    capturePointComponent = new CapturePointComponent<>(CTFTeam.class);
    addComponent(capturePointComponent);

    // Set up capture point callbacks
    capturePointComponent.setCaptureCallback(this::onCapturePointCaptured);
    capturePointComponent.setProgressCallback(this::onCapturePointProgress);

    Main.log("Initialized all CTF components for lobby: " + lobby.getId());
  }

  @Override
  public void start() {
    try {
      Main.log("Starting component-based CTF match for lobby: " + lobby.getId());

      // Store match reference in context for phases to access
      context.setData("match", this);

      // Load flag and spawn locations from template
      loadLocationsFromTemplate();

      // Synchronize player teams across components
      syncPlayerTeamsToComponents();

      // Call parent start (initializes components, starts them, begins first phase)
      super.start();
    } catch (Exception e) {
      Main.severe("Error starting CTF match for lobby " + lobby.getId());
      e.printStackTrace();
    }
  }

  /** Loads flag and spawn locations from the lobby map template. */
  private void loadLocationsFromTemplate() {
    // Load flag locations
    Location redFlagLoc = lobby.getMap().getTemplate().getPointWithWorld("redFlag", lobby.getWorld()).getLocation();
    Location blueFlagLoc =
        lobby.getMap().getTemplate().getPointWithWorld("blueFlag", lobby.getWorld()).getLocation();

    flagComponent.setFlagLocation(CTFTeam.RED, redFlagLoc);
    flagComponent.setFlagLocation(CTFTeam.BLUE, blueFlagLoc);

    // Load spawn locations
    Location redSpawnLoc =
        lobby.getMap().getTemplate().getPointWithWorld("redSpawn", lobby.getWorld()).getLocation();
    Location blueSpawnLoc =
        lobby.getMap().getTemplate().getPointWithWorld("blueSpawn", lobby.getWorld()).getLocation();

    spawnComponent.setTeamSpawnLocation(CTFTeam.RED, redSpawnLoc);
    spawnComponent.setTeamSpawnLocation(CTFTeam.BLUE, blueSpawnLoc);

    Main.log("Loaded flag and spawn locations from template for lobby: " + lobby.getId());
  }

  /** Synchronizes player team assignments to all components that need them. */
  private void syncPlayerTeamsToComponents() {
    for (Player player : lobby.getPlayers()) {
      CTFTeam team = teamComponent.getPlayerTeam(player);
      if (team != null) {
        spawnComponent.setPlayerTeam(player, team);
        buildingComponent.setPlayerTeam(player, team);
        capturePointComponent.setPlayerTeam(player, team);
      }
    }
  }

  // ========== Callback Handlers ==========

  private void onFlagCaptured(CTFTeam attackingTeam, CTFTeam defendingTeam, Player carrier) {
    Main.log(
        "Flag captured: "
            + attackingTeam.name()
            + " captured "
            + defendingTeam.name()
            + " flag via "
            + carrier.getName());

    // Award points
    boolean won = scoringComponent.addScore(attackingTeam);

    // Broadcast capture message
    String message =
        config.getMessageFlagCaptured()
            .replace("{attacking_team}", attackingTeam.getName())
            .replace("{defending_team}", defendingTeam.getName())
            .replace("{player}", carrier.getName());
    lobby.broadcast(message);

    if (!won) {
      // Return flag to base
      flagComponent.returnFlag(defendingTeam);
    }
  }

  private void onFlagDropped(CTFTeam team, Player player, Location location) {
    Main.log(
        "Flag dropped: " + team.name() + " flag dropped by " + player.getName() + " at " + location);

    String message =
        config.getMessageFlagDropped()
            .replace("{team}", team.getName())
            .replace("{player}", player.getName());
    lobby.broadcast(message);
  }

  private void onFlagPickedUp(CTFTeam team, Player player) {
    Main.log("Flag picked up: " + player.getName() + " picked up " + team.name() + " flag");

    String message =
        config.getMessageFlagPickedUp().replace("{team}", team.getName()).replace("{player}", player.getName());
    lobby.broadcast(message);
  }

  private void onFlagReturned(CTFTeam team, Player returner) {
    String message;
    if (returner != null) {
      Main.log("Flag returned: " + team.name() + " flag returned by " + returner.getName());
      message =
          config.getMessageFlagReturned()
              .replace("{team}", team.getName())
              .replace("{player}", returner.getName());
    } else {
      Main.log("Flag returned: " + team.name() + " flag auto-returned");
      message = config.getMessageFlagAutoReturned().replace("{team}", team.getName());
    }
    lobby.broadcast(message);
  }

  private void onTeamWin(CTFTeam winningTeam) {
    Main.log("Team " + winningTeam.name() + " won the match!");

    String message = config.getMessageTeamWon().replace("{team}", winningTeam.getName());
    lobby.broadcast(message);

    // End the match
    end();
  }

  private void onTeamScore(CTFTeam team, int newScore) {
    Main.log("Team " + team.name() + " scored! New score: " + newScore);

    String message =
        config.getMessageTeamScored()
            .replace("{team}", team.getName())
            .replace("{score}", String.valueOf(newScore))
            .replace("{max_score}", String.valueOf(config.getScoringPointsToWin()));
    lobby.broadcast(message);
  }

  private void onPlayerRespawn(Player player, CTFTeam team) {
    Main.log("Player " + player.getName() + " respawned on team " + team.name());
    // Re-equip player with class loadout
    // TODO: Integrate with class system
  }

  private void onPlayerDeath(Player player, CTFTeam team) {
    Main.log("Player " + player.getName() + " died on team " + team.name());

    // Drop flag if carrying
    if (flagComponent.getFlagHolder(team) == player) {
      flagComponent.dropFlag(player);
    }

    String message = config.getMessagePlayerDied().replace("{player}", player.getName());
    lobby.broadcast(message);
  }

  private void onUltimatePickup(Player player, Location location) {
    Main.log("Player " + player.getName() + " picked up ultimate at " + location);

    String message = config.getMessageUltimatePickedUp().replace("{player}", player.getName());
    lobby.broadcast(message);
  }

  private void onUltimateSpawn(Location location) {
    Main.log("Ultimate spawned at " + location);
  }

  private void onCapturePointCaptured(String pointId, CTFTeam capturingTeam, CTFTeam previousTeam) {
    Main.log(
        "Capture point "
            + pointId
            + " captured by "
            + capturingTeam.name()
            + " from "
            + (previousTeam != null ? previousTeam.name() : "neutral"));

    String message =
        config.getMessageCapturePointCaptured()
            .replace("{point}", pointId)
            .replace("{team}", capturingTeam.getName());
    lobby.broadcast(message);
  }

  private void onCapturePointProgress(String pointId, CTFTeam capturingTeam, int progress) {
    // Optionally broadcast progress updates
    if (config.isVisualsShowCaptureProgress()) {
      CapturePointComponent.CapturePoint<CTFTeam> point =
          capturePointComponent.getCapturePoint(pointId);
      if (point != null) {
        int percentage = (progress * 100) / point.getCaptureTime();
        if (percentage % 25 == 0) { // Broadcast at 25%, 50%, 75%
          String message =
              "Capture point " + pointId + " is " + percentage + "% captured by " + capturingTeam.getName();
          lobby.broadcast(message);
        }
      }
    }
  }

  // ========== Component Accessors ==========

  public TeamComponent<CTFTeam> getTeamComponent() {
    return teamComponent;
  }

  public FlagComponent<CTFTeam> getFlagComponent() {
    return flagComponent;
  }

  public ScoringComponent<CTFTeam> getScoringComponent() {
    return scoringComponent;
  }

  public SpawnComponent<CTFTeam> getSpawnComponent() {
    return spawnComponent;
  }

  public BuildingComponent<CTFTeam> getBuildingComponent() {
    return buildingComponent;
  }

  public UltimateComponent getUltimateComponent() {
    return ultimateComponent;
  }

  public CapturePointComponent<CTFTeam> getCapturePointComponent() {
    return capturePointComponent;
  }

  // ========== IMatch Overrides ==========

  @Override
  public Location getPlayerSpawn(Player player) {
    return spawnComponent.getPlayerSpawnLocation(player);
  }

  @Override
  public Set<Material> getPlaceableBlockTypes() {
    return buildingComponent.getAllowedBlocks();
  }

  @Override
  public boolean isPlayerDead(Player player) {
    return spawnComponent.isPlayerDead(player);
  }

  @Override
  public boolean isAllowPVP() {
    // Delegate to current phase
    if (getCurrentPhase() instanceof CTFPVPPhase) {
      return true;
    }
    return false;
  }
}
