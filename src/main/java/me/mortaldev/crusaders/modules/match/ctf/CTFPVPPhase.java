package me.mortaldev.crusaders.modules.match.ctf;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.MainConfig;
import me.mortaldev.crusaders.configs.SidebarConfig;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.IMatchPhase;
import me.mortaldev.crusaders.modules.animations.UltimateAnimation;
import me.mortaldev.crusaders.modules.buttons.ButtonManager;
import me.mortaldev.crusaders.modules.sidebar.ISidebarContext;
import me.mortaldev.crusaders.modules.sidebar.Placeholder;
import me.mortaldev.crusaders.modules.sidebar.PlaceholderData;
import me.mortaldev.crusaders.modules.sidebar.SidebarGroup;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.utils.TextUtil;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class CTFPVPPhase implements IMatchPhase<CTFMatch>, ISidebarContext {

  // Sidebar and scoreboard
  private final SidebarGroup sidebarGroup = new SidebarGroup(this);
  private final PlaceholderData placeholderData = new PlaceholderData();

  // Data
  private CTFMatch match;

  // Game state
  private BukkitTask timerTask;
  private CTFScore redTeamScore = CTFScore.ZERO;
  private CTFScore blueTeamScore = CTFScore.ZERO;
  private FlagStatus redTeamFlag = FlagStatus.SAFE;
  private FlagStatus blueTeamFlag = FlagStatus.SAFE;
  private CapturePointStatus capturePointStatus1 = CapturePointStatus.UNCAPPED;
  private CapturePointStatus capturePointStatus2 = CapturePointStatus.UNCAPPED;
  private final CapturePointTypes capturePointType1;
  private final CapturePointTypes capturePointType2;

  // Ultimate tracking
  private BukkitTask ultimateTask;
  private Player ultimateHolder;
  private BukkitTask ultimateHolderTask;
  private UltimateAnimation currentAnimation;

  public CTFPVPPhase() {
    capturePointType1 = CapturePointTypes.getRandom();
    capturePointType2 = CapturePointTypes.getRandomWithExclusion(capturePointType1);
  }

  @Override
  public void start(CTFMatch match) {
    this.match = match;
    prepBoard(match);
    beginTimer(match);
    match.setAllowPVP(true);
    beginUltimateTimer(match);
  }

  public void prepBoard(CTFMatch match) {
    placeholderData.updateData(Placeholder.MAP_NAME, match.getLobby().getMap().getDisplayName());
    placeholderData.updateData(Placeholder.RED_SCORE, redTeamScore.getText());
    placeholderData.updateData(Placeholder.BLUE_SCORE, blueTeamScore.getText());
    placeholderData.updateData(
        Placeholder.RED_FLAG_STATUS, redTeamFlag.getColorCode() + "&l" + redTeamFlag.getName());
    placeholderData.updateData(
        Placeholder.BLUE_FLAG_STATUS, blueTeamFlag.getColorCode() + "&l" + blueTeamFlag.getName());
    placeholderData.updateData(Placeholder.CAPTURE_POINT_STATUS_1, capturePointStatus1.getName());
    placeholderData.updateData(Placeholder.CAPTURE_POINT_STATUS_2, capturePointStatus2.getName());
    placeholderData.updateData(Placeholder.CAPTURE_POINT_TYPE_1, capturePointType1.getName());
    placeholderData.updateData(Placeholder.CAPTURE_POINT_TYPE_2, capturePointType2.getName());
    match.getLobby().getPlayers().forEach(sidebarGroup::addPlayer);
  }

  // ========== Ultimate Holder Management ==========

  public void setUltimateHolder(Player player) {
    this.ultimateHolder = player;

    if (ultimateHolderTask != null) {
      ultimateHolderTask.cancel();
    }

    ultimateHolderTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (ultimateHolder == null || !ultimateHolder.isOnline()) {
              this.cancel();
              return;
            }
            ultimateHolder
                .getWorld()
                .spawnParticle(
                    Particle.END_ROD, ultimateHolder.getLocation().add(0, 0.5, 0), 1, 0, 0, 0, 0);
          }
        }.runTaskTimer(Main.getInstance(), 0L, 10L);
  }

  public void clearUltimateHolder() {
    if (ultimateHolder != null) {
      match.getLobby().getButtonManager().untrackButton(ultimateHolder, "ultDiamond");
    }
    this.ultimateHolder = null;

    if (ultimateHolderTask != null) {
      ultimateHolderTask.cancel();
      ultimateHolderTask = null;
    }
  }

  public void dropUltimate(Player player) {
    clearUltimateHolder();
  }

  public Optional<Player> getUltimateHolder() {
    return Optional.ofNullable(ultimateHolder);
  }

  // ========== Ultimate Spawning ==========

  public void beginUltimateTimer(CTFMatch match) {
    clearUltimateHolder();

    if (ultimateTask != null) {
      ultimateTask.cancel();
    }

    int ctfUltimateSpawnTime = MainConfig.getInstance().getCtfUltimateSpawnTime();
    AtomicInteger secondsCounter = new AtomicInteger(ctfUltimateSpawnTime);

    ultimateTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (secondsCounter.getAndDecrement() <= 0) {
              spawnUltimate(match);
              this.cancel();
            }
          }
        }.runTaskTimer(Main.getInstance(), 0, 20L);
  }

  public void spawnUltimate(CTFMatch match) {
    try {
      if (match == null || match.getLobby() == null) {
        Main.warn("Cannot spawn ultimate - match or lobby is null");
        return;
      }

      World world = match.getLobby().getWorld();
      if (world == null) {
        Main.warn("Cannot spawn ultimate - world is null");
        return;
      }

      Template template = match.getLobby().getMap().getTemplate();
      if (template == null) {
        Main.warn("Cannot spawn ultimate - template is null");
        return;
      }

      var point = template.getPointWithWorld("ultSpawn", world);
      if (point == null) {
        Main.warn("Cannot spawn ultimate - ultSpawn point not found in template");
        return;
      }

      Location ultSpawn = point.getLocation();
      if (ultSpawn == null) {
        Main.warn("Cannot spawn ultimate - ultSpawn location is null");
        return;
      }

      // Get the ultimate item
      ItemStack itemStack = match.getLobby().getButtonManager().getIcon("ultDiamond", null);
      if (itemStack == null) {
        Main.warn("Cannot spawn ultimate - ultDiamond button icon is null");
        return;
      }

      // Cancel any existing animation
      if (currentAnimation != null) {
        currentAnimation.cancel();
      }

      // Create and start new animation
      currentAnimation = new UltimateAnimation();
      currentAnimation.startAnimation(ultSpawn, itemStack, item -> {});
    } catch (Exception e) {
      Main.severe("Error spawning ultimate in CTFPVPPhase");
      e.printStackTrace();
    }
  }

  // ========== Game Timer ==========

  public void beginTimer(CTFMatch match) {
    AtomicInteger gameLength = new AtomicInteger(MainConfig.getInstance().getCtfGameLength() * 60);

    timerTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            int remainingSeconds = gameLength.get();

            if (remainingSeconds > 0) {
              announceTimeRemaining(match, remainingSeconds);
            }

            if (gameLength.getAndDecrement() <= 0) {
              match.nextPhase();
            }
          }
        }.runTaskTimer(Main.getInstance(), 0, 20);
  }

  private void announceTimeRemaining(CTFMatch match, int seconds) {
    String message = null;

    if (seconds % 60 == 0 && seconds > 60) {
      int minutes = seconds / 60;
      if (minutes == 5) {
        message = "&e" + minutes + " minutes remaining!";
      }
    } else if (seconds == 60) {
      message = "&e1 minute remaining!";
    } else if (seconds == 30 || seconds <= 10) {
      message = "&e" + seconds + " seconds remaining!";
    }

    if (message != null) {
      String finalMessage = message;
      match.getLobby().getPlayers().forEach(p -> p.sendMessage(TextUtil.format(finalMessage)));
    }
  }

  // ========== Phase Lifecycle ==========

  @Override
  public void end(CTFMatch match) {
    // Cancel timer task with null safety
    if (timerTask != null) {
      try {
        if (!timerTask.isCancelled()) {
          timerTask.cancel();
        }
      } catch (Exception e) {
        Main.severe("Error cancelling timer task in CTFPVPPhase");
        e.printStackTrace();
      }
      timerTask = null;
    }

    // Clear ultimate holder
    clearUltimateHolder();

    // Cancel ultimate task with null safety
    if (ultimateTask != null) {
      try {
        if (!ultimateTask.isCancelled()) {
          ultimateTask.cancel();
        }
      } catch (Exception e) {
        Main.severe("Error cancelling ultimate task in CTFPVPPhase");
        e.printStackTrace();
      }
      ultimateTask = null;
    }

    // Cancel animation with null safety
    if (currentAnimation != null) {
      try {
        currentAnimation.cancel();
      } catch (Exception e) {
        Main.severe("Error cancelling animation in CTFPVPPhase");
        e.printStackTrace();
      }
      currentAnimation = null;
    }

    // Clear sidebar
    try {
      sidebarGroup.clear();
    } catch (Exception e) {
      Main.severe("Error clearing sidebar in CTFPVPPhase");
      e.printStackTrace();
    }
  }

  // ========== Sidebar Implementation ==========

  @Override
  public String getContextId() {
    return "ctfpvpphase";
  }

  @Override
  public List<String> getSidebarLines() {
    return SidebarConfig.getInstance().getCtfPvpSidebarText();
  }

  @Override
  public String getSidebarTitle() {
    return SidebarConfig.getInstance().getCtfPvpSidebarTitle();
  }

  @Override
  public PlaceholderData getInitialPlaceholderData(Player player) {
    return placeholderData;
  }
}
