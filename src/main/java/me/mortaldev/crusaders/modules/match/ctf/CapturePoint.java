package me.mortaldev.crusaders.modules.match.ctf;

import java.util.*;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitTask;

public class CapturePoint {
  private static final int CAPTURE_TIME_SECONDS = 5;
  private static final int CAPTURE_RADIUS = 3;
  private static final Material WHITE_GLASS = Material.WHITE_STAINED_GLASS;
  private static final Material RED_GLASS = Material.RED_STAINED_GLASS;
  private static final Material BLUE_GLASS = Material.BLUE_STAINED_GLASS;

  private CapturePointStatus status;
  private final CapturePointTypes type;
  private final Location point;

  // Capture progress tracking
  private CTFTeam capturingTeam; // Team currently capturing
  private double captureProgress; // 0.0 to 1.0 (0% to 100%)
  private BukkitTask captureTask;
  private final Set<UUID> playersOnPoint = new HashSet<>();
  private final List<Block> glassBlocks = new ArrayList<>();

  public CapturePoint(Location point) {
    this.status = CapturePointStatus.UNCAPPED;
    this.type = CapturePointTypes.getRandom();
    this.point = point;
    this.captureProgress = 0.0;
    this.capturingTeam = null;
    findGlassBlocks();
  }

  private void findGlassBlocks() {
    if (point == null || point.getWorld() == null) {
      return;
    }

    // Find all glass blocks within a 3-block radius
    for (int x = -CAPTURE_RADIUS; x <= CAPTURE_RADIUS; x++) {
      for (int y = -CAPTURE_RADIUS; y <= CAPTURE_RADIUS; y++) {
        for (int z = -CAPTURE_RADIUS; z <= CAPTURE_RADIUS; z++) {
          Block block = point.clone().add(x, y, z).getBlock();
          Material type = block.getType();
          if (type == WHITE_GLASS || type == RED_GLASS || type == BLUE_GLASS) {
            glassBlocks.add(block);
          }
        }
      }
    }
  }

  public void tick(CTFMatch match) {
    if (match == null) {
      return;
    }

    // Update players on point
    updatePlayersOnPoint(match);

    // Count teams on point
    Map<CTFTeam, Integer> teamCounts = new HashMap<>();
    for (UUID playerId : playersOnPoint) {
      Player player = Bukkit.getPlayer(playerId);
      if (player == null) {
        continue;
      }
      CTFTeam team = match.getPlayerTeam(player);
      if (team != null) {
        teamCounts.put(team, teamCounts.getOrDefault(team, 0) + 1);
      }
    }

    // Determine capture state
    boolean contested = teamCounts.size() > 1;
    CTFTeam dominantTeam = null;

    if (!contested && teamCounts.size() == 1) {
      dominantTeam = teamCounts.keySet().iterator().next();
    }

    // Handle capture logic
    if (contested) {
      // Point is contested - pause capture
      capturingTeam = null;
    } else if (dominantTeam != null) {
      // Team is on point
      CapturePointStatus targetStatus = getStatusFromTeam(dominantTeam);

      if (status == targetStatus) {
        // Team already owns this point - reset progress
        captureProgress = 0.0;
        capturingTeam = null;
      } else {
        // Team is capturing/clearing
        if (capturingTeam != dominantTeam) {
          // New team started capturing
          capturingTeam = dominantTeam;
        }

        // Progress capture
        double progressPerTick = 1.0 / (CAPTURE_TIME_SECONDS * 20.0); // 20 ticks per second

        if (status == CapturePointStatus.UNCAPPED) {
          // Capturing uncapped point
          captureProgress += progressPerTick;
        } else {
          // Clearing enemy-held point, then capturing
          captureProgress -= progressPerTick;

          if (captureProgress <= 0.0) {
            // Point cleared, now start capturing
            captureProgress = 0.0;
            status = CapturePointStatus.UNCAPPED;
            updateGlassVisual();
          }
        }

        // Check if capture complete
        if (captureProgress >= 1.0 && status == CapturePointStatus.UNCAPPED) {
          captureProgress = 1.0;
          status = targetStatus;
          capturingTeam = null;
          updateGlassVisual();
          onCaptured(match, dominantTeam);
        } else {
          // Update visual during capture
          updateGlassVisualProgress();
        }
      }
    } else {
      // No one on point
      capturingTeam = null;
      // Don't reset progress - it stays where it was
    }
  }

  private void updatePlayersOnPoint(CTFMatch match) {
    playersOnPoint.clear();
    if (match == null || match.getLobby() == null) {
      return;
    }

    for (Player player : match.getLobby().getPlayers()) {
      if (player == null || !player.isOnline()) {
        continue;
      }

      Location playerLoc = player.getLocation();
      if (playerLoc.getWorld() != point.getWorld()) {
        continue;
      }

      // Check if player is within capture radius horizontally and within reasonable vertical range
      double distance = playerLoc.distance(point);
      if (distance <= CAPTURE_RADIUS + 1) {
        playersOnPoint.add(player.getUniqueId());
      }
    }
  }

  private void updateGlassVisual() {
    Material targetMaterial = switch (status) {
      case RED_TEAM -> RED_GLASS;
      case BLUE_TEAM -> BLUE_GLASS;
      case UNCAPPED -> WHITE_GLASS;
    };

    for (Block block : glassBlocks) {
      block.setType(targetMaterial);
    }
  }

  private void updateGlassVisualProgress() {
    if (capturingTeam == null || glassBlocks.isEmpty()) {
      return;
    }

    Material capturingMaterial = switch (capturingTeam) {
      case RED -> RED_GLASS;
      case BLUE -> BLUE_GLASS;
    };

    Material currentMaterial = switch (status) {
      case RED_TEAM -> RED_GLASS;
      case BLUE_TEAM -> BLUE_GLASS;
      case UNCAPPED -> WHITE_GLASS;
    };

    // Calculate how many blocks should be converted based on progress
    int totalBlocks = glassBlocks.size();
    int blocksToConvert;

    if (status == CapturePointStatus.UNCAPPED) {
      // Capturing uncapped point
      blocksToConvert = (int) (totalBlocks * captureProgress);
    } else {
      // Clearing enemy point (progress goes backwards from 1.0 to 0.0)
      blocksToConvert = (int) (totalBlocks * (1.0 - captureProgress));
    }

    // Update blocks
    for (int i = 0; i < glassBlocks.size(); i++) {
      Block block = glassBlocks.get(i);
      if (i < blocksToConvert) {
        if (status == CapturePointStatus.UNCAPPED) {
          block.setType(capturingMaterial);
        } else {
          block.setType(WHITE_GLASS);
        }
      } else {
        block.setType(currentMaterial);
      }
    }
  }

  private void onCaptured(CTFMatch match, CTFTeam team) {
    // Point was successfully captured
    if (match == null || match.getLobby() == null) {
      return;
    }

    // Send capture message
    World world = match.getLobby().getWorld();
    if (world != null) {
      world.sendMessage(
          TextUtil.format(
              team.getColorCode()
                  + "&l"
                  + team.getName()
                  + " Team &fcaptured the &e"
                  + type.getName()
                  + " &fpoint!"));
    }

    // Play capture sound
    Location soundLoc = point.clone();
    if (soundLoc.getWorld() != null) {
      soundLoc.getWorld().playSound(soundLoc, Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 1.5f);
    }

    // Spawn particles at the capture point
    spawnCaptureParticles(team);
  }

  private void spawnCaptureParticles(CTFTeam team) {
    if (point == null || point.getWorld() == null) {
      return;
    }

    World world = point.getWorld();
    Location center = point.clone().add(0, 1, 0);

    // Create a burst of team-colored particles
    for (int i = 0; i < 20; i++) {
      double angle = (i / 20.0) * 2 * Math.PI;
      double radius = 2.0;
      double x = center.getX() + Math.cos(angle) * radius;
      double z = center.getZ() + Math.sin(angle) * radius;
      Location particleLoc = new Location(world, x, center.getY(), z);

      if (team == CTFTeam.RED) {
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

  public void applyBuffsToTeam(CTFMatch match, CTFTeam team) {
    if (match == null || status != getStatusFromTeam(team)) {
      return; // Only apply buffs if the team owns the point
    }

    Set<Player> teamPlayers = match.getTeam(team);
    if (teamPlayers == null) {
      return;
    }

    // Apply the buff based on the capture point type
    int duration = 20 * 60; // 60 seconds (infinite until they lose the point)
    int amplifier = 0; // Level 1

    for (Player player : teamPlayers) {
      if (player == null || !player.isOnline()) {
        continue;
      }

      PotionEffect effect = new PotionEffect(type.getEffectType(), duration, amplifier, false, true, true);
      player.addPotionEffect(effect);
    }
  }

  public void removeBuffsFromTeam(CTFMatch match, CTFTeam team) {
    if (match == null) {
      return;
    }

    Set<Player> teamPlayers = match.getTeam(team);
    if (teamPlayers == null) {
      return;
    }

    // Remove the specific buff from all team members
    for (Player player : teamPlayers) {
      if (player == null || !player.isOnline()) {
        continue;
      }

      player.removePotionEffect(type.getEffectType());
    }
  }

  private CapturePointStatus getStatusFromTeam(CTFTeam team) {
    return switch (team) {
      case RED -> CapturePointStatus.RED_TEAM;
      case BLUE -> CapturePointStatus.BLUE_TEAM;
    };
  }

  // Getters and setters
  public CapturePointStatus getStatus() {
    return status;
  }

  public void setStatus(CapturePointStatus status) {
    this.status = status;
    updateGlassVisual();
  }

  public CapturePointTypes getType() {
    return type;
  }

  public void setType(CapturePointTypes type) {
    // Type is now final and set in constructor
  }

  public Location getPoint() {
    return point;
  }

  public double getCaptureProgress() {
    return captureProgress;
  }

  public CTFTeam getCapturingTeam() {
    return capturingTeam;
  }

  public Set<UUID> getPlayersOnPoint() {
    return Collections.unmodifiableSet(playersOnPoint);
  }

  public void cleanup() {
    if (captureTask != null && !captureTask.isCancelled()) {
      captureTask.cancel();
    }
    playersOnPoint.clear();
    glassBlocks.clear();
  }
}
