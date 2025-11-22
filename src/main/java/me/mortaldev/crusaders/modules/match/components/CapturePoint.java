package me.mortaldev.crusaders.modules.match.components;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.codehaus.plexus.util.StringUtils;

/**
 * Represents a single capture point with team ownership, visual feedback, and capture mechanics.
 * Extracted from CapturePointComponent for better code organization.
 *
 * @param <T> The team enum type
 * @param <C> The match context type
 */
public class CapturePoint<T extends Enum<T>, C extends MatchContext> {
  // Constants
  private static final int CAPTURE_TIME_SECONDS = 5;
  private static final double CAPTURE_RADIUS = 2.5;
  private static final int BLOCK_RADIUS = 3;
  private static final Material WHITE_GLASS = Material.WHITE_STAINED_GLASS;
  private static final Material RED_GLASS = Material.RED_STAINED_GLASS;
  private static final Material BLUE_GLASS = Material.BLUE_STAINED_GLASS;
  private static final int DECAY_DELAY_TICKS = 20; // 1 second delay before decay starts

  // Dynamic capture speed
  private static final double PLAYER_ADVANTAGE_MULTIPLIER = 0.5; // Each extra player adds 50% speed (configurable)

  private final String id;
  private final Location point;
  private final PotionEffect buff;
  private final Class<T> teamClass;

  // Provider functions (injected from component)
  private Function<T, Color> teamColorProvider;
  private Function<T, String> teamNameProvider;
  private Function<T, String> teamColorCodeProvider;
  private Function<Player, T> playerTeamProvider;
  private Function<T, Set<Player>> teamPlayersProvider;
  private Function<Player, Boolean> spectatorCheckProvider;

  // Callbacks
  private BiConsumer<T, CapturePoint<T, C>> captureCallback;
  private Consumer<T> clearCallback;

  // Status tracking
  private T controllingTeam; // null = uncapped
  private T capturingTeam; // Team currently capturing
  private T lastCapturingTeam; // Team that was last capturing (for decay visuals)
  private double captureProgress; // 0.0 to 1.0 (0% to 100%)

  // Player tracking
  private final Set<UUID> playersOnPoint = new HashSet<>();

  // Visual tracking
  private final List<Block> glassBlocks = new ArrayList<>();
  private final List<Integer> glassBlockOrder = new ArrayList<>(); // Randomized order

  // Decay tracking
  private int ticksSinceLastPlayer = 0;

  // Animation tracking
  private int animationTick = 0;

  public CapturePoint(String id, Location point, PotionEffect buff, Class<T> teamClass) {
    this.id = id;
    this.point = point;
    this.buff = buff;
    this.teamClass = teamClass;
    this.controllingTeam = null;
    this.captureProgress = 0.0;
    this.capturingTeam = null;
    findGlassBlocks();
  }

  // ========== Callback Setters ==========

  public void setCaptureCallback(BiConsumer<T, CapturePoint<T, C>> callback) {
    this.captureCallback = callback;
  }

  public void setClearCallback(Consumer<T> callback) {
    this.clearCallback = callback;
  }

  // ========== Provider Setters ==========

  public void setTeamColorProvider(Function<T, Color> provider) {
    this.teamColorProvider = provider;
  }

  public void setTeamNameProvider(Function<T, String> provider) {
    this.teamNameProvider = provider;
  }

  public void setTeamColorCodeProvider(Function<T, String> provider) {
    this.teamColorCodeProvider = provider;
  }

  public void setPlayerTeamProvider(Function<Player, T> provider) {
    this.playerTeamProvider = provider;
  }

  public void setTeamPlayersProvider(Function<T, Set<Player>> provider) {
    this.teamPlayersProvider = provider;
  }

  public void setSpectatorCheckProvider(Function<Player, Boolean> provider) {
    this.spectatorCheckProvider = provider;
  }

  // ========== Core Logic ==========

  private void findGlassBlocks() {
    if (point == null || point.getWorld() == null) {
      return;
    }

    // Find all glass blocks within a 3-block radius
    for (int x = -BLOCK_RADIUS; x <= BLOCK_RADIUS; x++) {
      for (int y = -BLOCK_RADIUS; y <= BLOCK_RADIUS; y++) {
        for (int z = -BLOCK_RADIUS; z <= BLOCK_RADIUS; z++) {
          Block block = point.clone().add(x, y, z).getBlock();
          Material type = block.getType();
          if (type == WHITE_GLASS || type == RED_GLASS || type == BLUE_GLASS) {
            glassBlocks.add(block);
          }
        }
      }
    }

    // Create randomized order for glass block conversion
    for (int i = 0; i < glassBlocks.size(); i++) {
      glassBlockOrder.add(i);
    }
    Collections.shuffle(glassBlockOrder);

    Main.debugLog("CapturePoint " + id + " found " + glassBlocks.size() + " glass blocks");
  }

  public void tick(C context) {
    if (context == null || context.getLobby() == null) {
      Main.debugLog("Context or lobby is null for capture point " + id);
      return;
    }

    // Update players on point
    updatePlayersOnPoint(context);

    // Debug: Log if we have players on the point
    if (!playersOnPoint.isEmpty() && animationTick % 20 == 0) {
      Main.debugLog("CapturePoint " + id + " has " + playersOnPoint.size() + " players on it");
    }

    // Increment animation tick
    animationTick++;

    // Count teams on point
    Map<T, Integer> teamCounts = new EnumMap<>(teamClass);
    for (T team : teamClass.getEnumConstants()) {
      teamCounts.put(team, 0);
    }

    for (UUID playerId : playersOnPoint) {
      Player player = Bukkit.getPlayer(playerId);
      if (player == null || playerTeamProvider == null) {
        continue;
      }
      T team = playerTeamProvider.apply(player);
      if (team != null) {
        teamCounts.put(team, teamCounts.getOrDefault(team, 0) + 1);
      }
    }

    // Determine capture state and calculate player advantage
    boolean contested = teamCounts.values().stream().filter(count -> count > 0).count() > 1;
    T dominantTeam = null;
    int playerAdvantage = 0; // Extra players beyond the first

    if (!contested) {
      for (Map.Entry<T, Integer> entry : teamCounts.entrySet()) {
        if (entry.getValue() > 0) {
          dominantTeam = entry.getKey();
          playerAdvantage = entry.getValue() - 1; // First player = normal speed, extras add bonus
          break;
        }
      }
    } else {
      // Calculate net advantage in contested scenarios
      List<Integer> counts = teamCounts.values().stream().filter(c -> c > 0).sorted().toList();
      if (counts.size() >= 2) {
        int highest = counts.get(counts.size() - 1);
        int secondHighest = counts.get(counts.size() - 2);
        playerAdvantage = highest - secondHighest - 1; // Net advantage beyond neutralization

        if (playerAdvantage >= 0) {
          // Find the team with the highest count
          for (Map.Entry<T, Integer> entry : teamCounts.entrySet()) {
            if (entry.getValue() == highest) {
              dominantTeam = entry.getKey();
              contested = false; // No longer truly contested if there's a net advantage
              break;
            }
          }
        }
      }
    }

    // Handle capture logic with dynamic speed
    handleCaptureLogic(context, contested, dominantTeam, playerAdvantage);

    // Reset decay timer if someone is on the point
    if (!playersOnPoint.isEmpty()) {
      ticksSinceLastPlayer = 0;
    }

    // Play idle animation every 20 ticks (1 second) & upkeep current effects
    if (animationTick % 20 == 0) {
      playIdleAnimation();
      applyBuffsToTeam(controllingTeam);
    }
  }

  private void handleCaptureLogic(C context, boolean contested, T dominantTeam, int playerAdvantage) {
    if (contested) {
      // Point is contested - pause capture
      capturingTeam = null;
    } else if (dominantTeam != null) {
      // Calculate dynamic capture speed based on player advantage
      // Base speed: 1.0, Each extra player adds PLAYER_ADVANTAGE_MULTIPLIER
      double speedMultiplier = 1.0 + (playerAdvantage * PLAYER_ADVANTAGE_MULTIPLIER);

      // Team is on point
      if (Objects.equals(controllingTeam, dominantTeam)) {
        // Team already owns this point
        if (captureProgress < 1.0) {
          // Point was being cleared - restore it back to fully captured
          capturingTeam = dominantTeam;
          double progressPerTick = (1.0 / (CAPTURE_TIME_SECONDS * 20.0)) * speedMultiplier;
          captureProgress += progressPerTick;

          if (captureProgress >= 1.0) {
            captureProgress = 1.0;
            capturingTeam = null;
          }

          updateGlassVisualProgress();
        } else {
          // Point is fully captured and secure
          captureProgress = 1.0;
          capturingTeam = null;
        }
      } else {
        // Team is capturing/clearing
        if (!Objects.equals(capturingTeam, dominantTeam)) {
          // New team started capturing
          capturingTeam = dominantTeam;

          if (controllingTeam != null && captureProgress == 0.0) {
            captureProgress = 1.0;
          }
        }

        // Progress capture with dynamic speed
        double progressPerTick = (1.0 / (CAPTURE_TIME_SECONDS * 20.0)) * speedMultiplier;

        if (controllingTeam == null) {
          // Uncapped point
          if (captureProgress > 0.0
              && lastCapturingTeam != null
              && !Objects.equals(lastCapturingTeam, dominantTeam)) {
            // Different team - must clear existing progress first
            captureProgress -= progressPerTick;

            if (captureProgress <= 0.0) {
              captureProgress = 0.0;
              lastCapturingTeam = dominantTeam;
            }
          } else {
            // Capturing uncapped point
            captureProgress += progressPerTick;
            lastCapturingTeam = dominantTeam;
          }
        } else {
          // Clearing enemy-held point
          captureProgress -= progressPerTick;

          if (captureProgress <= 0.0) {
            // Point cleared
            captureProgress = 0.0;
            T oldControllingTeam = controllingTeam;
            controllingTeam = null;
            updateGlassVisual();

            // Remove buffs from team that lost the point
            removeBuffsFromTeam(oldControllingTeam);
            if (clearCallback != null) {
              clearCallback.accept(oldControllingTeam);
            }
          }
        }

        // Check if capture complete
        if (captureProgress >= 1.0 && controllingTeam == null) {
          controllingTeam = dominantTeam;
          capturingTeam = null;
          captureProgress = 1.0;
          updateGlassVisual();
          onCaptured(context, dominantTeam);
        } else {
          // Update visual during capture
          updateGlassVisualProgress();
        }
      }
    } else {
      // No one on point
      capturingTeam = null;
      ticksSinceLastPlayer++;

      // After 1 second delay, start decaying progress
      if (ticksSinceLastPlayer > DECAY_DELAY_TICKS
          && captureProgress > 0.0
          && captureProgress < 1.0) {
        double progressPerTick = 1.0 / (CAPTURE_TIME_SECONDS * 20.0);

        if (controllingTeam == null) {
          // Uncapped point - decay back to 0
          captureProgress -= progressPerTick;

          if (captureProgress <= 0.0) {
            captureProgress = 0.0;
          }
        } else {
          // Owned point - decay back to 1.0
          captureProgress += progressPerTick;

          if (captureProgress >= 1.0) {
            captureProgress = 1.0;
          }
        }

        updateGlassVisualProgress();
      }
    }
  }

  private void updatePlayersOnPoint(C context) {
    playersOnPoint.clear();
    if (context == null || context.getLobby() == null) {
      return;
    }

    for (Player player : context.getLobby().getPlayers()) {
      if (player == null || !player.isOnline()) {
        continue;
      }

      // Skip spectators (dead players)
      if (spectatorCheckProvider != null && spectatorCheckProvider.apply(player)) {
        continue;
      }

      Location playerLoc = player.getLocation();
      if (!playerLoc.getWorld().equals(point.getWorld())) {
        continue;
      }

      // Check if player is within capture radius
      double distance = playerLoc.distance(point);
      if (distance <= CAPTURE_RADIUS + 1) {
        // Check if player is standing on glass or gold block
        Block blockBelow = playerLoc.clone().subtract(0, 1, 0).getBlock();
        Material blockType = blockBelow.getType();

        if (blockType == Material.WHITE_STAINED_GLASS
            || blockType == Material.RED_STAINED_GLASS
            || blockType == Material.BLUE_STAINED_GLASS
            || blockType == Material.GOLD_BLOCK) {
          playersOnPoint.add(player.getUniqueId());
        }
      }
    }
  }

  // ========== Visual Methods ==========

  private Material getGlassMaterial(T team) {
    if (team == null || teamColorProvider == null) {
      return WHITE_GLASS;
    }
    Color color = teamColorProvider.apply(team);
    if (color.equals(Color.RED)) {
      return RED_GLASS;
    } else if (color.equals(Color.BLUE)) {
      return BLUE_GLASS;
    }
    return WHITE_GLASS;
  }

  private void updateGlassVisual() {
    Material targetMaterial = getGlassMaterial(controllingTeam);

    for (Block block : glassBlocks) {
      block.setType(targetMaterial);
    }
  }

  private void updateGlassVisualProgress() {
    if (glassBlocks.isEmpty()) {
      return;
    }

    Material currentMaterial = getGlassMaterial(controllingTeam);

    int totalBlocks = glassBlocks.size();
    int blocksToConvert;

    if (capturingTeam == null) {
      // Decay happening
      if (controllingTeam == null && lastCapturingTeam != null) {
        // Uncapped point decaying back to white
        Material decayingMaterial = getGlassMaterial(lastCapturingTeam);

        blocksToConvert = (int) (totalBlocks * captureProgress);

        for (int i = 0; i < glassBlocks.size(); i++) {
          int index = glassBlockOrder.get(i);
          Block block = glassBlocks.get(index);

          if (i < blocksToConvert) {
            block.setType(decayingMaterial);
          } else {
            block.setType(WHITE_GLASS);
          }
        }
      } else {
        // Owned point decaying back to team color
        blocksToConvert = (int) (totalBlocks * captureProgress);

        for (int i = 0; i < glassBlocks.size(); i++) {
          int index = glassBlockOrder.get(i);
          Block block = glassBlocks.get(index);

          int reverseI = totalBlocks - 1 - i;

          if (reverseI < blocksToConvert) {
            block.setType(currentMaterial);
          } else {
            block.setType(WHITE_GLASS);
          }
        }
      }
    } else {
      // Someone is actively capturing
      Material capturingMaterial = getGlassMaterial(capturingTeam);

      if (controllingTeam == null) {
        // Check if we're clearing another team's progress
        if (lastCapturingTeam != null && !Objects.equals(lastCapturingTeam, capturingTeam)) {
          // Clearing existing progress
          Material oldTeamMaterial = getGlassMaterial(lastCapturingTeam);

          blocksToConvert = (int) (totalBlocks * captureProgress);

          for (int i = 0; i < glassBlocks.size(); i++) {
            int index = glassBlockOrder.get(i);
            Block block = glassBlocks.get(index);

            if (i < blocksToConvert) {
              block.setType(oldTeamMaterial);
            } else {
              block.setType(WHITE_GLASS);
            }
          }
        } else {
          // Capturing uncapped point
          blocksToConvert = (int) (totalBlocks * captureProgress);

          for (int i = 0; i < glassBlocks.size(); i++) {
            int index = glassBlockOrder.get(i);
            Block block = glassBlocks.get(index);

            if (i < blocksToConvert) {
              block.setType(capturingMaterial);
            } else {
              block.setType(WHITE_GLASS);
            }
          }
        }
      } else {
        // Point is owned
        if (Objects.equals(controllingTeam, capturingTeam)) {
          // Owning team restoring
          blocksToConvert = (int) (totalBlocks * captureProgress);

          for (int i = 0; i < glassBlocks.size(); i++) {
            int index = glassBlockOrder.get(i);
            Block block = glassBlocks.get(index);

            int reverseI = totalBlocks - 1 - i;

            if (reverseI < blocksToConvert) {
              block.setType(currentMaterial);
            } else {
              block.setType(WHITE_GLASS);
            }
          }
        } else {
          // Enemy clearing the point
          blocksToConvert = (int) (totalBlocks * (1.0 - captureProgress));

          for (int i = 0; i < glassBlocks.size(); i++) {
            int index = glassBlockOrder.get(i);
            Block block = glassBlocks.get(index);

            if (i < blocksToConvert) {
              block.setType(WHITE_GLASS);
            } else {
              block.setType(currentMaterial);
            }
          }
        }
      }
    }
  }

  // ========== Particle & Animation Methods ==========

  private void playIdleAnimation() {
    if (point == null || point.getWorld() == null) {
      return;
    }

    World world = point.getWorld();
    Location centerLoc = point.clone().add(0.5, 0.5, 0.5);

    // Determine the team color based on status
    Color teamColor;
    Particle teamParticle;

    if (controllingTeam != null && teamColorProvider != null) {
      teamColor = teamColorProvider.apply(controllingTeam);
      teamParticle = teamColor.equals(Color.RED) ? Particle.FLAME : Particle.SOUL;
    } else {
      teamColor = Color.WHITE;
      teamParticle = Particle.END_ROD;
    }

    // Create a subtle spiral effect
    double angle = (animationTick % 360) * (Math.PI / 180.0);
    double radius = 1.5;
    double height = Math.sin(animationTick * 0.05) * 0.3;

    double x = centerLoc.getX() + Math.cos(angle) * radius;
    double z = centerLoc.getZ() + Math.sin(angle) * radius;
    double y = centerLoc.getY() + 1.5 + height;
    Location spiralLoc = new Location(world, x, y, z);

    world.spawnParticle(
        Particle.DUST, spiralLoc, 1, 0, 0, 0, 0, new Particle.DustOptions(teamColor, 0.8f));

    // Add buff-type specific particle every 3 seconds
    if (animationTick % 60 == 0 && controllingTeam != null) {
      Particle buffParticle = getBuffParticle();
      world.spawnParticle(buffParticle, centerLoc.clone().add(0, 1, 0), 3, 0.3, 0.3, 0.3, 0.01);
    }

    // Active capture ring
    if (!playersOnPoint.isEmpty() && capturingTeam != null && teamColorProvider != null) {
      for (int i = 0; i < 8; i++) {
        double ringAngle = (i / 8.0) * 2 * Math.PI;
        double ringRadius = 2.0;
        double ringX = centerLoc.getX() + Math.cos(ringAngle) * ringRadius;
        double ringZ = centerLoc.getZ() + Math.sin(ringAngle) * ringRadius;
        Location ringLoc = new Location(world, ringX, centerLoc.getY() + 0.1, ringZ);

        Color capturingColor = teamColorProvider.apply(capturingTeam);
        world.spawnParticle(
            Particle.DUST, ringLoc, 1, 0, 0, 0, 0, new Particle.DustOptions(capturingColor, 0.5f));
      }
    }
  }

  private Particle getBuffParticle() {
    PotionEffectType type = buff.getType();
    if (type.equals(PotionEffectType.SPEED)) {
      return Particle.CLOUD;
    } else if (type.equals(PotionEffectType.REGENERATION)) {
      return Particle.HEART;
    } else if (type.equals(PotionEffectType.RESISTANCE)) {
      return Particle.CRIT;
    }
    return Particle.END_ROD;
  }

  private void onCaptured(C context, T team) {
    if (context == null || context.getLobby() == null) {
      return;
    }

    // Send capture message
    World world = context.getLobby().getWorld();
    if (world != null && teamNameProvider != null && teamColorCodeProvider != null) {
      String teamName = teamNameProvider.apply(team);
      String colorCode = teamColorCodeProvider.apply(team);

      context
          .getLobby()
          .broadcast(
              colorCode + "&l" + teamName + " Team &fhas captured &e&l" + getBuffName() + "&f.");
    }

    // Play capture sound
    Location soundLoc = point.clone();
    if (soundLoc.getWorld() != null) {
      soundLoc.getWorld().playSound(soundLoc, Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 1.5f);
    }

    // Spawn particles
    spawnCaptureParticles(team);
    applyBuffsToTeam(team);
    if (captureCallback != null) {
      captureCallback.accept(team, this);
    }
  }

  private void spawnCaptureParticles(T team) {
    if (point == null || point.getWorld() == null || teamColorProvider == null) {
      return;
    }

    World world = point.getWorld();
    Location center = point.clone().add(0, 1, 0).toCenterLocation();
    Color teamColor = teamColorProvider.apply(team);

    // Create a burst of team-colored particles
    for (int i = 0; i < 20; i++) {
      double angle = (i / 20.0) * 2 * Math.PI;
      double radius = 2.0;
      double x = center.getX() + Math.cos(angle) * radius;
      double z = center.getZ() + Math.sin(angle) * radius;
      Location particleLoc = new Location(world, x, center.getY(), z);

      if (teamColor.equals(Color.RED)) {
        world.spawnParticle(Particle.FLAME, particleLoc, 5, 0.1, 0.1, 0.1, 0.02);
        world.spawnParticle(
            Particle.DUST,
            particleLoc,
            3,
            0.1,
            0.1,
            0.1,
            new Particle.DustOptions(Color.RED, 1.5f));
      } else {
        world.spawnParticle(Particle.SOUL, particleLoc, 3, 0.1, 0.1, 0.1, 0.02);
        world.spawnParticle(
            Particle.DUST,
            particleLoc,
            3,
            0.1,
            0.1,
            0.1,
            new Particle.DustOptions(Color.BLUE, 1.5f));
      }
    }
  }

  // ========== Buff Methods ==========

  public void applyBuffsToTeam(T team) {
    if (controllingTeam == null
        || !Objects.equals(controllingTeam, team)
        || teamPlayersProvider == null) {
      return;
    }

    Set<Player> teamPlayers = teamPlayersProvider.apply(team);
    if (teamPlayers == null) {
      return;
    }

    int duration = 20 * 60; // 60 seconds

    for (Player player : teamPlayers) {
      if (player == null || !player.isOnline()) {
        continue;
      }

      PotionEffect existingEffect = player.getPotionEffect(buff.getType());
      int baseAmplifier = 0;

      if (existingEffect != null && existingEffect.getDuration() > duration) {
        // Infinite or very long duration effect (like class passive) - stack on top
        baseAmplifier = existingEffect.getAmplifier() + 1;
      } else if (existingEffect != null && existingEffect.getDuration() <= duration) {
        if (existingEffect.getDuration() > 20 * 30) {
          // Effect has > 30 seconds remaining, no need to refresh yet
          continue;
        }
        // Check if this is a temporary boost (very short duration, high amplifier)
        // Don't refresh temporary effects like ultimates - let them expire naturally
        if (existingEffect.getDuration() < 20 * 10 && existingEffect.getAmplifier() > buff.getAmplifier() + 1) {
          // This looks like a temporary boost (e.g., Tailwind ultimate)
          // Skip refreshing - let it expire and the player will get their base effect back
          continue;
        }
        baseAmplifier = existingEffect.getAmplifier();
      }

      PotionEffect effect =
          new PotionEffect(buff.getType(), duration, baseAmplifier, false, false, true);
      player.addPotionEffect(effect);
    }
  }

  public void removeBuffsFromTeam(T team) {
    if (team == null || teamPlayersProvider == null) {
      return;
    }

    Set<Player> teamPlayers = teamPlayersProvider.apply(team);
    if (teamPlayers == null) {
      return;
    }

    for (Player player : teamPlayers) {
      if (player == null || !player.isOnline()) {
        continue;
      }

      PotionEffect currentEffect = player.getPotionEffect(buff.getType());
      if (currentEffect == null) {
        continue;
      }

      player.removePotionEffect(buff.getType());

      if (currentEffect.getAmplifier() > 0) {
        int baseDuration = Integer.MAX_VALUE;
        int baseAmplifier = currentEffect.getAmplifier() - 1;

        PotionEffect kitEffect =
            new PotionEffect(buff.getType(), baseDuration, baseAmplifier, false, false, true);
        player.addPotionEffect(kitEffect);
      }
    }
  }



  // ========== Getters and Setters ==========

  public String getBuffName() {
    return StringUtils.capitalizeFirstLetter(getBuff().getType().getKey().value().toLowerCase().replace("_", " "));
  }
  public String getBuffNameFormatted() {
    return getBuff().getType().getKey().value().toLowerCase();
  }

  public String getId() {
    return id;
  }

  public Location getCenter() {
    return point;
  }

  public PotionEffect getBuff() {
    return buff;
  }

  public T getControllingTeam() {
    return controllingTeam;
  }

  public void setControllingTeam(T team) {
    this.controllingTeam = team;
    updateGlassVisual();
  }

  public double getCaptureProgress() {
    return captureProgress;
  }

  public T getCapturingTeam() {
    return capturingTeam;
  }

  public Set<UUID> getPlayersOnPoint() {
    return Collections.unmodifiableSet(playersOnPoint);
  }

  public void cleanup() {
    playersOnPoint.clear();
    glassBlocks.clear();
  }
}
