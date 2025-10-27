package me.mortaldev.crusaders.modules.match.ctf;

import java.util.*;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.MainConfig;
import me.mortaldev.crusaders.configs.SidebarConfig;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.IMatch;
import me.mortaldev.crusaders.modules.match.IMatchPhase;
import me.mortaldev.crusaders.modules.sidebar.ISidebarContext;
import me.mortaldev.crusaders.modules.sidebar.Placeholder;
import me.mortaldev.crusaders.modules.sidebar.PlaceholderData;
import me.mortaldev.crusaders.modules.sidebar.SidebarGroup;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.crusaders.utils.Utils;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class CTFBuildPhase implements IMatchPhase<CTFMatch>, ISidebarContext {
  private final SidebarGroup sidebarGroup = new SidebarGroup(this);
  private Map<Location, BlockData> locationBlockDataMap = new HashMap<>();
  private final PlaceholderData placeholderData = new PlaceholderData();
  private BukkitTask timerTask;

  @Override
  public void start(CTFMatch match) {
    prepBoard(match);
    placeWalls(match);
    announceStart(match);
    beginTimer(match);
  }

  private void announceStart(CTFMatch match) {
    int buildTime = MainConfig.getInstance().getCtfBuildModeLength();
    String timeDisplay = formatTime(buildTime);

    for (Player player : match.getLobby().getPlayers()) {
      player.sendMessage(TextUtil.format("&8&m                                           "));
      player.sendMessage(TextUtil.format("&a&lBUILD MODE STARTED!"));
      player.sendMessage(TextUtil.format("&7You have &a" + timeDisplay + "s &7 to prepare!"));
      player.sendMessage(TextUtil.format("&8&m                                           "));
      player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);

      // Initial tab list footer
      player.sendPlayerListFooter(
          TextUtil.format("&8&m                    &r\n" +
                          "&a&lBuild Time: " + timeDisplay + "\n" +
                          "&8&m                    "));
    }
  }

  private void beginTimer(CTFMatch match) {
    timerTask =
        new BukkitRunnable() {
          private int timeRemaining = MainConfig.getInstance().getCtfBuildModeLength();

          @Override
          public void run() {
            if (timeRemaining <= 0) {
              // Send final messages before transitioning
              for (Player player : match.getLobby().getPlayers()) {
                player.sendMessage(TextUtil.format("&c&lBUILD MODE ENDED!"));
                player.sendActionBar(TextUtil.format("&c&lBUILD MODE ENDED!"));
                player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0f, 1.0f);
              }
              match.nextPhase();
              return;
            }

            // Format time display
            String timeDisplay = formatTime(timeRemaining);
            String colorCode = getColorCode(timeRemaining);

            // Update sidebar
            String sidebarMessage = "&7" + timeRemaining + " second(s) left...";
            placeholderData.updateData(Placeholder.UPDATING_MESSAGE, sidebarMessage);
            sidebarGroup.updateAll(Placeholder.UPDATING_MESSAGE, sidebarMessage);

            // Send to all players
            for (Player player : match.getLobby().getPlayers()) {
              // Action bar - updates every second
              player.sendActionBar(
                  TextUtil.format(colorCode + "&lBuild Time: " + timeDisplay));

              // Tab list - update player list footer
              player.sendPlayerListFooter(
                  TextUtil.format("&8&m                    &r\n" +
                                  colorCode + "&lBuild Time: " + timeDisplay + "\n" +
                                  "&8&m                    "));

              // Chat - send milestone messages
              if (timeRemaining == 60) {
                player.sendMessage(TextUtil.format("&e&l⚠ &61 minute remaining!"));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
              } else if (timeRemaining == 30) {
                player.sendMessage(TextUtil.format("&e&l⚠ &630 seconds remaining!"));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.7f);
              } else if (timeRemaining == 10) {
                player.sendMessage(TextUtil.format("&c&l⚠ &c10 seconds remaining!"));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 2.0f);
              } else if (timeRemaining <= 5 && timeRemaining > 0) {
                player.sendMessage(TextUtil.format("&c&l" + timeRemaining));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1.0f, 2.0f);
              }
            }

            timeRemaining--;
          }
        }.runTaskTimer(Main.getInstance(), 0L, 20L);
  }

  private String formatTime(int seconds) {
    int minutes = seconds / 60;
    int remainingSeconds = seconds % 60;
    if (minutes > 0) {
      return String.format("%d:%02d", minutes, remainingSeconds);
    } else {
      return String.valueOf(remainingSeconds);
    }
  }

  private String getColorCode(int timeRemaining) {
    if (timeRemaining <= 10) {
      return "&c"; // Red for last 10 seconds
    } else if (timeRemaining <= 30) {
      return "&6"; // Gold for last 30 seconds
    } else {
      return "&a"; // Green otherwise
    }
  }

  private void prepBoard(CTFMatch match) {
    placeholderData.updateData(Placeholder.MAP_NAME, match.getLobby().getMap().getDisplayName());
    placeholderData.updateData(
        Placeholder.UPDATING_MESSAGE,
        "&7" + MainConfig.getInstance().getCtfBuildModeLength() + " second(s) left...");
    match
        .getLobby()
        .getPlayers()
        .forEach(
            player -> {
              sidebarGroup.addPlayer(player);
              // Re-apply team formatting after sidebar sets a new scoreboard
              match.setupPlayerTeamFormatting(player);
              CTFTeam playerTeam = match.getPlayerTeam(player);
              sidebarGroup.updatePlayer(
                  player,
                  Placeholder.PLAYER_TEAM,
                  playerTeam.getColorCode() + "&l" + playerTeam.getName());
              match.spawn(player);
            });
  }

  public void placeWalls(CTFMatch ctfMatch) {
    Lobby lobby = ctfMatch.getLobby();
    Template template = lobby.getMap().getTemplate();
    World world = lobby.getWorld();
    Location wallCorner1 = template.getPointWithWorld("wallCorner1", world).getLocation();
    Location wallCorner2 = template.getPointWithWorld("wallCorner2", world).getLocation();

    locationBlockDataMap =
        Utils.setBlocksInRegion(
            wallCorner1, wallCorner2, Material.GREEN_CONCRETE, new HashSet<>(), 1);
  }

  @Override
  public void end(CTFMatch match) {
    Utils.revertBlocks(locationBlockDataMap);
    if (timerTask != null && !timerTask.isCancelled()) {
      timerTask.cancel();
    }
    sidebarGroup.clear();

    // Clear tab list footer for all players
    for (Player player : match.getLobby().getPlayers()) {
      player.sendPlayerListFooter(Component.empty());
    }
  }

  @Override
  public String getContextId() {
    return "ctfbuildphase";
  }

  @Override
  public List<String> getSidebarLines() {
    return SidebarConfig.getInstance().getCtfBuildSidebarText();
  }

  @Override
  public String getSidebarTitle() {
    return SidebarConfig.getInstance().getCtfBuildSidebarTitle();
  }

  @Override
  public PlaceholderData getInitialPlaceholderData(Player player) {
    return placeholderData;
  }
}
