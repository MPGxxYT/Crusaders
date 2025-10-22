package me.mortaldev.crusaders.modules.match.ctf;

import java.util.*;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.MainConfig;
import me.mortaldev.crusaders.configs.SidebarConfig;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.IMatchPhase;
import me.mortaldev.crusaders.modules.sidebar.ISidebarContext;
import me.mortaldev.crusaders.modules.sidebar.Placeholder;
import me.mortaldev.crusaders.modules.sidebar.PlaceholderData;
import me.mortaldev.crusaders.modules.sidebar.SidebarGroup;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.utils.Utils;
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
    beginTimer(match);
  }

  private void beginTimer(CTFMatch match) {
    timerTask =
        new BukkitRunnable() {
          private int timeRemaining = MainConfig.getInstance().getCtfBuildModeLength();

          @Override
          public void run() {
            if (timeRemaining <= 0) {
              match.nextPhase();
              return;
            }

            String message = "&7" + timeRemaining + " second(s) left...";
            placeholderData.updateData(Placeholder.UPDATING_MESSAGE, message);
            sidebarGroup.updateAll(Placeholder.UPDATING_MESSAGE, message);

            timeRemaining--;
          }
        }.runTaskTimer(Main.getInstance(), 0L, 20L);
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
