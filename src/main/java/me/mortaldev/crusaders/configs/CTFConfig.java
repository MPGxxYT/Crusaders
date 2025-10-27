package me.mortaldev.crusaders.configs;

import java.util.List;
import java.util.stream.Collectors;
import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ListValidators;
import me.mortaldev.crusaders.Main;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;

public class CTFConfig extends AbstractConfig {

  // ========== General Game Settings ==========
  private ConfigValue<Integer> gameLength =
      new ConfigValue<>("game.length", Integer.class, 900).setValidator(ConfigValidator.min(1));
  private ConfigValue<Integer> minPlayers =
      new ConfigValue<>("game.min-players", Integer.class, 2).setValidator(ConfigValidator.min(1));
  private ConfigValue<Integer> maxPlayers =
      new ConfigValue<>("game.max-players", Integer.class, 12).setValidator(ConfigValidator.min(1));
  private ConfigValue<Integer> maxPlayersPerTeam =
      new ConfigValue<>("game.max-players-per-team", Integer.class, 6)
          .setValidator(ConfigValidator.min(1));
  private ConfigValue<Boolean> enableFriendlyFire =
      new ConfigValue<>("game.enable-friendly-fire", Boolean.class, false);

  // ========== Phase Configuration ==========
  private ConfigValue<Boolean> buildPhaseEnabled =
      new ConfigValue<>("phases.build.enabled", Boolean.class, true);
  private ConfigValue<Integer> buildPhaseDuration =
      new ConfigValue<>("phases.build.duration", Integer.class, 45)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Boolean> buildPhaseAllowPVP =
      new ConfigValue<>("phases.build.allow-pvp", Boolean.class, false);
  private ConfigValue<Boolean> buildPhaseAllowBlockBreaking =
      new ConfigValue<>("phases.build.allow-block-breaking", Boolean.class, true);
  private ConfigValue<List> buildPhaseCountdownWarnings =
      new ConfigValue<>(
              "phases.build.countdown-warnings", List.class, List.of(60, 30, 10, 5, 4, 3, 2, 1))
          .setValidator(ListValidators.allInstanceOf(Integer.class));

  private ConfigValue<Integer> combatPhaseDuration =
      new ConfigValue<>("phases.combat.duration", Integer.class, 600)
          .setValidator(ConfigValidator.min(1));
  private ConfigValue<Boolean> combatPhaseAllowPVP =
      new ConfigValue<>("phases.combat.allow-pvp", Boolean.class, true);
  private ConfigValue<List> combatPhaseCountdownWarnings =
      new ConfigValue<>("phases.combat.countdown-warnings", List.class, List.of(300, 60, 30, 10))
          .setValidator(ListValidators.allInstanceOf(Integer.class));

  // ========== Team Configuration - Red ==========
  private ConfigValue<String> redTeamDisplayName =
      new ConfigValue<>("teams.red.display-name", String.class, "RED");
  private ConfigValue<String> redTeamColorCode =
      new ConfigValue<>("teams.red.color-code", String.class, "&c");
  private ConfigValue<List> redTeamRgbColor =
      new ConfigValue<>("teams.red.rgb-color", List.class, List.of(255, 0, 0))
          .setValidator(ListValidators.integerList(3, 3, 0, 255));
  private ConfigValue<String> redTeamBlockMaterial =
      new ConfigValue<>("teams.red.block-material", String.class, "RED_CONCRETE");
  private ConfigValue<String> redTeamFlagMaterial =
      new ConfigValue<>("teams.red.flag-material", String.class, "RED_BANNER");
  private ConfigValue<String> redTeamSpawnPoint =
      new ConfigValue<>("teams.red.spawn-point", String.class, "redSpawn");
  private ConfigValue<String> redTeamFlagPoint =
      new ConfigValue<>("teams.red.flag-point", String.class, "redFlag");

  // ========== Team Configuration - Blue ==========
  private ConfigValue<String> blueTeamDisplayName =
      new ConfigValue<>("teams.blue.display-name", String.class, "BLUE");
  private ConfigValue<String> blueTeamColorCode =
      new ConfigValue<>("teams.blue.color-code", String.class, "&9");
  private ConfigValue<List> blueTeamRgbColor =
      new ConfigValue<>("teams.blue.rgb-color", List.class, List.of(0, 0, 255))
          .setValidator(ListValidators.integerList(3, 3, 0, 255));
  private ConfigValue<String> blueTeamBlockMaterial =
      new ConfigValue<>("teams.blue.block-material", String.class, "BLUE_CONCRETE");
  private ConfigValue<String> blueTeamFlagMaterial =
      new ConfigValue<>("teams.blue.flag-material", String.class, "BLUE_BANNER");
  private ConfigValue<String> blueTeamSpawnPoint =
      new ConfigValue<>("teams.blue.spawn-point", String.class, "blueSpawn");
  private ConfigValue<String> blueTeamFlagPoint =
      new ConfigValue<>("teams.blue.flag-point", String.class, "blueFlag");

  // ========== Flag Mechanics ==========
  private ConfigValue<Boolean> flagAutoReturnEnabled =
      new ConfigValue<>("flags.auto-return-enabled", Boolean.class, true);
  private ConfigValue<Integer> flagAutoReturnTime =
      new ConfigValue<>("flags.auto-return-time", Integer.class, 15)
          .setValidator(ConfigValidator.min(1));
  private ConfigValue<Integer> flagAutoReturnSneakTime =
      new ConfigValue<>("flags.auto-return-sneak-time", Integer.class, 3)
          .setValidator(ConfigValidator.min(1));
  private ConfigValue<Double> flagAutoReturnSneakRadius =
      new ConfigValue<>("flags.auto-return-sneak-radius", Double.class, 2.0)
          .setValidator(ConfigValidator.min(0.1));
  private ConfigValue<Integer> flagPreventSneakReturnFinalSeconds =
      new ConfigValue<>("flags.prevent-sneak-return-final-seconds", Integer.class, 3)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Boolean> flagShowHolderGlow =
      new ConfigValue<>("flags.show-holder-glow", Boolean.class, true);
  private ConfigValue<Boolean> flagShowSpawnParticles =
      new ConfigValue<>("flags.show-spawn-particles", Boolean.class, true);
  private ConfigValue<Boolean> flagShowIdleAnimation =
      new ConfigValue<>("flags.show-idle-animation", Boolean.class, true);
  private ConfigValue<Boolean> flagDropOnDeath =
      new ConfigValue<>("flags.drop-on-death", Boolean.class, true);
  private ConfigValue<Boolean> flagDropOnDisconnect =
      new ConfigValue<>("flags.drop-on-disconnect", Boolean.class, true);

  // ========== Scoring System ==========
  private ConfigValue<Integer> scoringPointsToWin =
      new ConfigValue<>("scoring.points-to-win", Integer.class, 3)
          .setValidator(ConfigValidator.min(1));
  private ConfigValue<Integer> scoringPointsPerCapture =
      new ConfigValue<>("scoring.points-per-capture", Integer.class, 1)
          .setValidator(ConfigValidator.min(1));
  private ConfigValue<Boolean> scoringAllowDraw =
      new ConfigValue<>("scoring.allow-draw", Boolean.class, true);
  private ConfigValue<Integer> scoringEndGameDelay =
      new ConfigValue<>("scoring.end-game-delay", Integer.class, 15)
          .setValidator(ConfigValidator.min(0));

  private ConfigValue<Integer> rewardCaptureFlagCoins =
      new ConfigValue<>("scoring.rewards.capture-flag.coins", Integer.class, 10)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> rewardCaptureFlagXp =
      new ConfigValue<>("scoring.rewards.capture-flag.xp", Integer.class, 15)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> rewardWinGameCoins =
      new ConfigValue<>("scoring.rewards.win-game.coins", Integer.class, 30)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> rewardWinGameXp =
      new ConfigValue<>("scoring.rewards.win-game.xp", Integer.class, 20)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> rewardLoseGameCoins =
      new ConfigValue<>("scoring.rewards.lose-game.coins", Integer.class, 5)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> rewardLoseGameXp =
      new ConfigValue<>("scoring.rewards.lose-game.xp", Integer.class, 5)
          .setValidator(ConfigValidator.min(0));

  // ========== Ultimate System ==========
  private ConfigValue<Boolean> ultimateEnabled =
      new ConfigValue<>("ultimate.enabled", Boolean.class, true);
  private ConfigValue<Integer> ultimateSpawnTime =
      new ConfigValue<>("ultimate.spawn-time", Integer.class, 60)
          .setValidator(ConfigValidator.min(1));
  private ConfigValue<String> ultimateSpawnPoint =
      new ConfigValue<>("ultimate.spawn-point", String.class, "ultSpawn");
  private ConfigValue<Boolean> ultimateShowSpawnAnimation =
      new ConfigValue<>("ultimate.show-spawn-animation", Boolean.class, true);
  private ConfigValue<Boolean> ultimateAnnounceSpawn =
      new ConfigValue<>("ultimate.announce-spawn", Boolean.class, true);
  private ConfigValue<List> ultimateSpawnMessages =
      new ConfigValue<>(
              "ultimate.spawn-messages",
              List.class,
              List.of(
                  "&3The &lUltimate Perk&3 has spawned!", "&7&oFind it at the center of the map."))
          .setValidator(ListValidators.allInstanceOf(String.class));

  // ========== Capture Points ==========
  private ConfigValue<Boolean> capturePointsEnabled =
      new ConfigValue<>("capture-points.enabled", Boolean.class, true);
  private ConfigValue<Integer> capturePointsCount =
      new ConfigValue<>("capture-points.count", Integer.class, 2)
          .setValidator(ConfigValidator.min(0));

  private ConfigValue<Boolean> capturePointBuffSpeedEnabled =
      new ConfigValue<>("capture-points.buffs.speed.enabled", Boolean.class, true);
  private ConfigValue<Integer> capturePointBuffSpeedAmplifier =
      new ConfigValue<>("capture-points.buffs.speed.amplifier", Integer.class, 0)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> capturePointBuffSpeedDuration =
      new ConfigValue<>("capture-points.buffs.speed.duration", Integer.class, 25)
          .setValidator(ConfigValidator.min(1));

  private ConfigValue<Boolean> capturePointBuffRegenerationEnabled =
      new ConfigValue<>("capture-points.buffs.regeneration.enabled", Boolean.class, true);
  private ConfigValue<Integer> capturePointBuffRegenerationAmplifier =
      new ConfigValue<>("capture-points.buffs.regeneration.amplifier", Integer.class, 0)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> capturePointBuffRegenerationDuration =
      new ConfigValue<>("capture-points.buffs.regeneration.duration", Integer.class, 25)
          .setValidator(ConfigValidator.min(1));

  private ConfigValue<Boolean> capturePointBuffResistanceEnabled =
      new ConfigValue<>("capture-points.buffs.resistance.enabled", Boolean.class, false);
  private ConfigValue<Integer> capturePointBuffResistanceAmplifier =
      new ConfigValue<>("capture-points.buffs.resistance.amplifier", Integer.class, 0)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> capturePointBuffResistanceDuration =
      new ConfigValue<>("capture-points.buffs.resistance.duration", Integer.class, 25)
          .setValidator(ConfigValidator.min(1));

  // ========== Building ==========
  private ConfigValue<Integer> buildingBlocksPerPlayer =
      new ConfigValue<>("building.blocks-per-player", Integer.class, 10)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Boolean> buildingAllowCustomBlocks =
      new ConfigValue<>("building.allow-custom-blocks", Boolean.class, false);
  private ConfigValue<Boolean> buildingWallEnabled =
      new ConfigValue<>("building.wall-enabled", Boolean.class, true);
  private ConfigValue<String> buildingWallMaterial =
      new ConfigValue<>("building.wall-material", String.class, "GREEN_CONCRETE");

  // ========== Respawn System ==========
  private ConfigValue<Boolean> respawnEnabled =
      new ConfigValue<>("respawn.enabled", Boolean.class, true);
  private ConfigValue<Integer> respawnDelay =
      new ConfigValue<>("respawn.delay", Integer.class, 3).setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> respawnInvulnerabilityTime =
      new ConfigValue<>("respawn.invulnerability-time", Integer.class, 3)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Boolean> respawnSpectatorMode =
      new ConfigValue<>("respawn.spectator-mode", Boolean.class, true);
  private ConfigValue<Boolean> respawnClearEffectsOnDeath =
      new ConfigValue<>("respawn.clear-effects-on-death", Boolean.class, true);

  // ========== Death Mechanics ==========
  private ConfigValue<Boolean> deathVoidDeathEnabled =
      new ConfigValue<>("death.void-death-enabled", Boolean.class, true);
  private ConfigValue<Integer> deathFloor =
      new ConfigValue<>("death.death-floor", Integer.class, -64);
  private ConfigValue<Boolean> deathResetOnVoidFall =
      new ConfigValue<>("death.reset-on-void-fall", Boolean.class, true);
  private ConfigValue<Boolean> deathKeepInventory =
      new ConfigValue<>("death.keep-inventory", Boolean.class, false);

  // ========== Visuals & Audio ==========
  private ConfigValue<Boolean> visualsFlagDisplayOnBack =
      new ConfigValue<>("visuals.flag-display-on-back", Boolean.class, true);
  private ConfigValue<Double> visualsFlagDisplayHeight =
      new ConfigValue<>("visuals.flag-display-height", Double.class, 1.0)
          .setValidator(ConfigValidator.min(0.0));
  private ConfigValue<Integer> visualsSpawnGlowRadius =
      new ConfigValue<>("visuals.spawn-glow-radius", Integer.class, 1)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Boolean> visualsParticleEffects =
      new ConfigValue<>("visuals.particle-effects", Boolean.class, true);
  private ConfigValue<Boolean> visualsSoundEffects =
      new ConfigValue<>("visuals.sound-effects", Boolean.class, true);

  // ========== Messages ==========
  private ConfigValue<String> messageFlagTaken =
      new ConfigValue<>(
          "messages.flag-taken",
          String.class,
          "{team_color}&l{player_name} &fhas taken the {opposing_team_color}&l{opposing_team} Flag");
  private ConfigValue<String> messageFlagDropped =
      new ConfigValue<>(
          "messages.flag-dropped",
          String.class,
          "The {team_color}&l{team} Flag&f has been &c&lDROPPED&f!");
  private ConfigValue<String> messageFlagReturned =
      new ConfigValue<>(
          "messages.flag-returned",
          String.class,
          "{team_color}&l{team} Flag&f has been &2&lRETURNED&f.");
  private ConfigValue<String> messageFlagCaptured =
      new ConfigValue<>(
          "messages.flag-captured",
          String.class,
          "{team_color}&l{player_name} &fhas captured the {opposing_team_color}&l{opposing_team} Flag");
  private ConfigValue<String> messageTeamWin =
      new ConfigValue<>(
          "messages.team-win", String.class, "&f&lGame Over! {team_color}{team} Team has won!");
  private ConfigValue<String> messageGameDraw =
      new ConfigValue<>("messages.game-draw", String.class, "&f&lGame Over! &3It's a draw!");
  private ConfigValue<String> messageTimeWarning =
      new ConfigValue<>("messages.time-warning", String.class, "&e{time} remaining!");

  // ========== Debug ==========
  private ConfigValue<Boolean> debugLogPhaseTransitions =
      new ConfigValue<>("debug.log-phase-transitions", Boolean.class, true);
  private ConfigValue<Boolean> debugLogFlagEvents =
      new ConfigValue<>("debug.log-flag-events", Boolean.class, true);
  private ConfigValue<Boolean> debugLogCaptureEvents =
      new ConfigValue<>("debug.log-capture-events", Boolean.class, true);
  private ConfigValue<Boolean> debugVerboseLogging =
      new ConfigValue<>("debug.verbose-logging", Boolean.class, false);

  // Singleton
  private static class Singleton {
    private static final CTFConfig INSTANCE = new CTFConfig();
  }

  public static CTFConfig getInstance() {
    return Singleton.INSTANCE;
  }

  private CTFConfig() {}

  @Override
  public void log(String message) {
    Main.log(message);
  }

  @Override
  public String getName() {
    return "ctf";
  }

  @Override
  public JavaPlugin getMain() {
    return Main.getInstance();
  }

  @Override
  public void loadData() {
    // General game settings
    gameLength = getConfigValue(gameLength);
    minPlayers = getConfigValue(minPlayers);
    maxPlayers = getConfigValue(maxPlayers);
    maxPlayersPerTeam = getConfigValue(maxPlayersPerTeam);
    enableFriendlyFire = getConfigValue(enableFriendlyFire);

    // Phase configuration
    buildPhaseEnabled = getConfigValue(buildPhaseEnabled);
    buildPhaseDuration = getConfigValue(buildPhaseDuration);
    buildPhaseAllowPVP = getConfigValue(buildPhaseAllowPVP);
    buildPhaseAllowBlockBreaking = getConfigValue(buildPhaseAllowBlockBreaking);
    buildPhaseCountdownWarnings = getConfigValue(buildPhaseCountdownWarnings);
    combatPhaseDuration = getConfigValue(combatPhaseDuration);
    combatPhaseAllowPVP = getConfigValue(combatPhaseAllowPVP);
    combatPhaseCountdownWarnings = getConfigValue(combatPhaseCountdownWarnings);

    // Team configuration
    redTeamDisplayName = getConfigValue(redTeamDisplayName);
    redTeamColorCode = getConfigValue(redTeamColorCode);
    redTeamRgbColor = getConfigValue(redTeamRgbColor);
    redTeamBlockMaterial = getConfigValue(redTeamBlockMaterial);
    redTeamFlagMaterial = getConfigValue(redTeamFlagMaterial);
    redTeamSpawnPoint = getConfigValue(redTeamSpawnPoint);
    redTeamFlagPoint = getConfigValue(redTeamFlagPoint);

    blueTeamDisplayName = getConfigValue(blueTeamDisplayName);
    blueTeamColorCode = getConfigValue(blueTeamColorCode);
    blueTeamRgbColor = getConfigValue(blueTeamRgbColor);
    blueTeamBlockMaterial = getConfigValue(blueTeamBlockMaterial);
    blueTeamFlagMaterial = getConfigValue(blueTeamFlagMaterial);
    blueTeamSpawnPoint = getConfigValue(blueTeamSpawnPoint);
    blueTeamFlagPoint = getConfigValue(blueTeamFlagPoint);

    // Flag mechanics
    flagAutoReturnEnabled = getConfigValue(flagAutoReturnEnabled);
    flagAutoReturnTime = getConfigValue(flagAutoReturnTime);
    flagAutoReturnSneakTime = getConfigValue(flagAutoReturnSneakTime);
    flagAutoReturnSneakRadius = getConfigValue(flagAutoReturnSneakRadius);
    flagPreventSneakReturnFinalSeconds = getConfigValue(flagPreventSneakReturnFinalSeconds);
    flagShowHolderGlow = getConfigValue(flagShowHolderGlow);
    flagShowSpawnParticles = getConfigValue(flagShowSpawnParticles);
    flagShowIdleAnimation = getConfigValue(flagShowIdleAnimation);
    flagDropOnDeath = getConfigValue(flagDropOnDeath);
    flagDropOnDisconnect = getConfigValue(flagDropOnDisconnect);

    // Scoring
    scoringPointsToWin = getConfigValue(scoringPointsToWin);
    scoringPointsPerCapture = getConfigValue(scoringPointsPerCapture);
    scoringAllowDraw = getConfigValue(scoringAllowDraw);
    scoringEndGameDelay = getConfigValue(scoringEndGameDelay);
    rewardCaptureFlagCoins = getConfigValue(rewardCaptureFlagCoins);
    rewardCaptureFlagXp = getConfigValue(rewardCaptureFlagXp);
    rewardWinGameCoins = getConfigValue(rewardWinGameCoins);
    rewardWinGameXp = getConfigValue(rewardWinGameXp);
    rewardLoseGameCoins = getConfigValue(rewardLoseGameCoins);
    rewardLoseGameXp = getConfigValue(rewardLoseGameXp);

    // Ultimate
    ultimateEnabled = getConfigValue(ultimateEnabled);
    ultimateSpawnTime = getConfigValue(ultimateSpawnTime);
    ultimateSpawnPoint = getConfigValue(ultimateSpawnPoint);
    ultimateShowSpawnAnimation = getConfigValue(ultimateShowSpawnAnimation);
    ultimateAnnounceSpawn = getConfigValue(ultimateAnnounceSpawn);
    ultimateSpawnMessages = getConfigValue(ultimateSpawnMessages);

    // Capture points
    capturePointsEnabled = getConfigValue(capturePointsEnabled);
    capturePointsCount = getConfigValue(capturePointsCount);
    capturePointBuffSpeedEnabled = getConfigValue(capturePointBuffSpeedEnabled);
    capturePointBuffSpeedAmplifier = getConfigValue(capturePointBuffSpeedAmplifier);
    capturePointBuffSpeedDuration = getConfigValue(capturePointBuffSpeedDuration);
    capturePointBuffRegenerationEnabled = getConfigValue(capturePointBuffRegenerationEnabled);
    capturePointBuffRegenerationAmplifier = getConfigValue(capturePointBuffRegenerationAmplifier);
    capturePointBuffRegenerationDuration = getConfigValue(capturePointBuffRegenerationDuration);
    capturePointBuffResistanceEnabled = getConfigValue(capturePointBuffResistanceEnabled);
    capturePointBuffResistanceAmplifier = getConfigValue(capturePointBuffResistanceAmplifier);
    capturePointBuffResistanceDuration = getConfigValue(capturePointBuffResistanceDuration);

    // Building
    buildingBlocksPerPlayer = getConfigValue(buildingBlocksPerPlayer);
    buildingAllowCustomBlocks = getConfigValue(buildingAllowCustomBlocks);
    buildingWallEnabled = getConfigValue(buildingWallEnabled);
    buildingWallMaterial = getConfigValue(buildingWallMaterial);

    // Respawn
    respawnEnabled = getConfigValue(respawnEnabled);
    respawnDelay = getConfigValue(respawnDelay);
    respawnInvulnerabilityTime = getConfigValue(respawnInvulnerabilityTime);
    respawnSpectatorMode = getConfigValue(respawnSpectatorMode);
    respawnClearEffectsOnDeath = getConfigValue(respawnClearEffectsOnDeath);

    // Death
    deathVoidDeathEnabled = getConfigValue(deathVoidDeathEnabled);
    deathFloor = getConfigValue(deathFloor);
    deathResetOnVoidFall = getConfigValue(deathResetOnVoidFall);
    deathKeepInventory = getConfigValue(deathKeepInventory);

    // Visuals
    visualsFlagDisplayOnBack = getConfigValue(visualsFlagDisplayOnBack);
    visualsFlagDisplayHeight = getConfigValue(visualsFlagDisplayHeight);
    visualsSpawnGlowRadius = getConfigValue(visualsSpawnGlowRadius);
    visualsParticleEffects = getConfigValue(visualsParticleEffects);
    visualsSoundEffects = getConfigValue(visualsSoundEffects);

    // Messages
    messageFlagTaken = getConfigValue(messageFlagTaken);
    messageFlagDropped = getConfigValue(messageFlagDropped);
    messageFlagReturned = getConfigValue(messageFlagReturned);
    messageFlagCaptured = getConfigValue(messageFlagCaptured);
    messageTeamWin = getConfigValue(messageTeamWin);
    messageGameDraw = getConfigValue(messageGameDraw);
    messageTimeWarning = getConfigValue(messageTimeWarning);

    // Debug
    debugLogPhaseTransitions = getConfigValue(debugLogPhaseTransitions);
    debugLogFlagEvents = getConfigValue(debugLogFlagEvents);
    debugLogCaptureEvents = getConfigValue(debugLogCaptureEvents);
    debugVerboseLogging = getConfigValue(debugVerboseLogging);
  }

  // ========== Getters ==========

  // General game settings
  public int getGameLength() {
    return gameLength.getValue();
  }

  public int getMinPlayers() {
    return minPlayers.getValue();
  }

  public int getMaxPlayers() {
    return maxPlayers.getValue();
  }

  public int getMaxPlayersPerTeam() {
    return maxPlayersPerTeam.getValue();
  }

  public boolean isEnableFriendlyFire() {
    return enableFriendlyFire.getValue();
  }

  // Phase configuration
  public boolean isBuildPhaseEnabled() {
    return buildPhaseEnabled.getValue();
  }

  public int getBuildPhaseDuration() {
    return buildPhaseDuration.getValue();
  }

  public boolean isBuildPhaseAllowPVP() {
    return buildPhaseAllowPVP.getValue();
  }

  public boolean isBuildPhaseAllowBlockBreaking() {
    return buildPhaseAllowBlockBreaking.getValue();
  }

  public List<Integer> getBuildPhaseCountdownWarnings() {
    return (List<Integer>) (List<?>) buildPhaseCountdownWarnings.getValue();
  }

  public int getCombatPhaseDuration() {
    return combatPhaseDuration.getValue();
  }

  public boolean isCombatPhaseAllowPVP() {
    return combatPhaseAllowPVP.getValue();
  }

  public List<Integer> getCombatPhaseCountdownWarnings() {
    return (List<Integer>) (List<?>) combatPhaseCountdownWarnings.getValue();
  }

  // Team configuration - Red
  public String getRedTeamDisplayName() {
    return redTeamDisplayName.getValue();
  }

  public String getRedTeamColorCode() {
    return redTeamColorCode.getValue();
  }

  public List<Integer> getRedTeamRgbColor() {
    return (List<Integer>) (List<?>) redTeamRgbColor.getValue();
  }

  public Material getRedTeamBlockMaterial() {
    return Material.valueOf(redTeamBlockMaterial.getValue());
  }

  public Material getRedTeamFlagMaterial() {
    return Material.valueOf(redTeamFlagMaterial.getValue());
  }

  public String getRedTeamSpawnPoint() {
    return redTeamSpawnPoint.getValue();
  }

  public String getRedTeamFlagPoint() {
    return redTeamFlagPoint.getValue();
  }

  // Team configuration - Blue
  public String getBlueTeamDisplayName() {
    return blueTeamDisplayName.getValue();
  }

  public String getBlueTeamColorCode() {
    return blueTeamColorCode.getValue();
  }

  public List<Integer> getBlueTeamRgbColor() {
    return (List<Integer>) (List<?>) blueTeamRgbColor.getValue();
  }

  public Material getBlueTeamBlockMaterial() {
    return Material.valueOf(blueTeamBlockMaterial.getValue());
  }

  public Material getBlueTeamFlagMaterial() {
    return Material.valueOf(blueTeamFlagMaterial.getValue());
  }

  public String getBlueTeamSpawnPoint() {
    return blueTeamSpawnPoint.getValue();
  }

  public String getBlueTeamFlagPoint() {
    return blueTeamFlagPoint.getValue();
  }

  // Flag mechanics
  public boolean isFlagAutoReturnEnabled() {
    return flagAutoReturnEnabled.getValue();
  }

  public int getFlagAutoReturnTime() {
    return flagAutoReturnTime.getValue();
  }

  public int getFlagAutoReturnSneakTime() {
    return flagAutoReturnSneakTime.getValue();
  }

  public double getFlagAutoReturnSneakRadius() {
    return flagAutoReturnSneakRadius.getValue();
  }

  public int getFlagPreventSneakReturnFinalSeconds() {
    return flagPreventSneakReturnFinalSeconds.getValue();
  }

  public boolean isFlagShowHolderGlow() {
    return flagShowHolderGlow.getValue();
  }

  public boolean isFlagShowSpawnParticles() {
    return flagShowSpawnParticles.getValue();
  }

  public boolean isFlagShowIdleAnimation() {
    return flagShowIdleAnimation.getValue();
  }

  public boolean isFlagDropOnDeath() {
    return flagDropOnDeath.getValue();
  }

  public boolean isFlagDropOnDisconnect() {
    return flagDropOnDisconnect.getValue();
  }

  // Scoring
  public int getScoringPointsToWin() {
    return scoringPointsToWin.getValue();
  }

  public int getScoringPointsPerCapture() {
    return scoringPointsPerCapture.getValue();
  }

  public boolean isScoringAllowDraw() {
    return scoringAllowDraw.getValue();
  }

  public int getScoringEndGameDelay() {
    return scoringEndGameDelay.getValue();
  }

  public int getRewardCaptureFlagCoins() {
    return rewardCaptureFlagCoins.getValue();
  }

  public int getRewardCaptureFlagXp() {
    return rewardCaptureFlagXp.getValue();
  }

  public int getRewardWinGameCoins() {
    return rewardWinGameCoins.getValue();
  }

  public int getRewardWinGameXp() {
    return rewardWinGameXp.getValue();
  }

  public int getRewardLoseGameCoins() {
    return rewardLoseGameCoins.getValue();
  }

  public int getRewardLoseGameXp() {
    return rewardLoseGameXp.getValue();
  }

  // Ultimate
  public boolean isUltimateEnabled() {
    return ultimateEnabled.getValue();
  }

  public int getUltimateSpawnTime() {
    return ultimateSpawnTime.getValue();
  }

  public String getUltimateSpawnPoint() {
    return ultimateSpawnPoint.getValue();
  }

  public boolean isUltimateShowSpawnAnimation() {
    return ultimateShowSpawnAnimation.getValue();
  }

  public boolean isUltimateAnnounceSpawn() {
    return ultimateAnnounceSpawn.getValue();
  }

  public List<String> getUltimateSpawnMessages() {
    return (List<String>) (List<?>) ultimateSpawnMessages.getValue();
  }

  // Capture points
  public boolean isCapturePointsEnabled() {
    return capturePointsEnabled.getValue();
  }

  public int getCapturePointsCount() {
    return capturePointsCount.getValue();
  }

  public boolean isCapturePointBuffSpeedEnabled() {
    return capturePointBuffSpeedEnabled.getValue();
  }

  public int getCapturePointBuffSpeedAmplifier() {
    return capturePointBuffSpeedAmplifier.getValue();
  }

  public int getCapturePointBuffSpeedDuration() {
    return capturePointBuffSpeedDuration.getValue();
  }

  public boolean isCapturePointBuffRegenerationEnabled() {
    return capturePointBuffRegenerationEnabled.getValue();
  }

  public int getCapturePointBuffRegenerationAmplifier() {
    return capturePointBuffRegenerationAmplifier.getValue();
  }

  public int getCapturePointBuffRegenerationDuration() {
    return capturePointBuffRegenerationDuration.getValue();
  }

  public boolean isCapturePointBuffResistanceEnabled() {
    return capturePointBuffResistanceEnabled.getValue();
  }

  public int getCapturePointBuffResistanceAmplifier() {
    return capturePointBuffResistanceAmplifier.getValue();
  }

  public int getCapturePointBuffResistanceDuration() {
    return capturePointBuffResistanceDuration.getValue();
  }

  // Building
  public int getBuildingBlocksPerPlayer() {
    return buildingBlocksPerPlayer.getValue();
  }

  public boolean isBuildingAllowCustomBlocks() {
    return buildingAllowCustomBlocks.getValue();
  }

  public boolean isBuildingWallEnabled() {
    return buildingWallEnabled.getValue();
  }

  public Material getBuildingWallMaterial() {
    return Material.valueOf(buildingWallMaterial.getValue());
  }

  // Respawn
  public boolean isRespawnEnabled() {
    return respawnEnabled.getValue();
  }

  public int getRespawnDelay() {
    return respawnDelay.getValue();
  }

  public int getRespawnInvulnerabilityTime() {
    return respawnInvulnerabilityTime.getValue();
  }

  public boolean isRespawnSpectatorMode() {
    return respawnSpectatorMode.getValue();
  }

  public boolean isRespawnClearEffectsOnDeath() {
    return respawnClearEffectsOnDeath.getValue();
  }

  // Death
  public boolean isDeathVoidDeathEnabled() {
    return deathVoidDeathEnabled.getValue();
  }

  public int getDeathFloor() {
    return deathFloor.getValue();
  }

  public boolean isDeathResetOnVoidFall() {
    return deathResetOnVoidFall.getValue();
  }

  public boolean isDeathKeepInventory() {
    return deathKeepInventory.getValue();
  }

  // Visuals
  public boolean isVisualsFlagDisplayOnBack() {
    return visualsFlagDisplayOnBack.getValue();
  }

  public double getVisualsFlagDisplayHeight() {
    return visualsFlagDisplayHeight.getValue();
  }

  public int getVisualsSpawnGlowRadius() {
    return visualsSpawnGlowRadius.getValue();
  }

  public boolean isVisualsParticleEffects() {
    return visualsParticleEffects.getValue();
  }

  public boolean isVisualsSoundEffects() {
    return visualsSoundEffects.getValue();
  }

  // Messages
  public String getMessageFlagTaken() {
    return messageFlagTaken.getValue();
  }

  public String getMessageFlagDropped() {
    return messageFlagDropped.getValue();
  }

  public String getMessageFlagReturned() {
    return messageFlagReturned.getValue();
  }

  public String getMessageFlagCaptured() {
    return messageFlagCaptured.getValue();
  }

  public String getMessageTeamWin() {
    return messageTeamWin.getValue();
  }

  public String getMessageGameDraw() {
    return messageGameDraw.getValue();
  }

  public String getMessageTimeWarning() {
    return messageTimeWarning.getValue();
  }

  // Debug
  public boolean isDebugLogPhaseTransitions() {
    return debugLogPhaseTransitions.getValue();
  }

  public boolean isDebugLogFlagEvents() {
    return debugLogFlagEvents.getValue();
  }

  public boolean isDebugLogCaptureEvents() {
    return debugLogCaptureEvents.getValue();
  }

  public boolean isDebugVerboseLogging() {
    return debugVerboseLogging.getValue();
  }
}
