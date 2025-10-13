package me.mortaldev.crusaders.match.ctf;

import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.MainConfig;
import me.mortaldev.crusaders.match.IMatch;
import me.mortaldev.crusaders.match.IMatchPhase;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.sidebar.ISidebarContext;
import me.mortaldev.crusaders.modules.sidebar.Placeholder;
import me.mortaldev.crusaders.modules.sidebar.PlaceholderData;
import me.mortaldev.crusaders.modules.sidebar.SidebarGroup;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.utils.Utils;
import org.bukkit.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class CTFBuildPhase implements IMatchPhase, ISidebarContext {
  private final SidebarGroup sidebarGroup = new SidebarGroup(this);
  private Map<Location, BlockData> locationBlockDataMap = new HashMap<>();
  private PlaceholderData placeholderData = new PlaceholderData();
  private ScheduledExecutorService scheduler;

  @Override
  public void start(IMatch match) {
    if (!(match instanceof CTFMatch ctfMatch)) {
      Main.warn("CTFBuildPhase was used with an incompatible match type!");
      match.end();
      return;
    }
    prepBoard(ctfMatch);
    placeWalls(ctfMatch);
    beginTimer(ctfMatch);
  }

  private void beginTimer(CTFMatch ctfMatch) {
    scheduler = Executors.newScheduledThreadPool(1);
    int buildTime = 30;
    AtomicInteger timeRemaining = new AtomicInteger(buildTime);

    scheduler.scheduleAtFixedRate(
        () -> {
          if (timeRemaining.get() <= 0) {
            scheduler.shutdown();
            Bukkit.getScheduler()
                .scheduleSyncDelayedTask(Main.getInstance(), ctfMatch::nextPhase);
            return;
          }

          placeholderData.updateData(
              Placeholder.UPDATING_MESSAGE, "&7" + timeRemaining.get() + " second(s) left...");
          sidebarGroup.updateAll(
              Placeholder.UPDATING_MESSAGE, "&7" + timeRemaining.get() + " second(s) left...");
          timeRemaining.decrementAndGet();
        },
        0,
        1,
        TimeUnit.SECONDS);
  }

  private void prepBoard(CTFMatch ctfMatch) {
    placeholderData.updateData(Placeholder.MAP_NAME, ctfMatch.getLobby().getMap().getDisplayName());
    placeholderData.updateData(Placeholder.UPDATING_MESSAGE, "&730 second(s) left...");
    ctfMatch
        .getLobby()
        .getPlayers()
        .forEach(
            player -> {
              sidebarGroup.addPlayer(player);
              CTFTeam playerTeam = ctfMatch.getPlayerTeam(player);
              sidebarGroup.updatePlayer(
                  player,
                  Placeholder.PLAYER_TEAM,
                  playerTeam.getColorCode() + "&l" + playerTeam.getName());
              ctfMatch.spawn(player);
            });
  }

  public void placeWalls(CTFMatch ctfMatch) {
    Lobby lobby = ctfMatch.getLobby();
    Template template = lobby.getMap().getTemplate();
    World world = lobby.getWorld();
    Location wallCorner1 = template.getPoint("wallCorner1", world).getLocation();
    Location wallCorner2 = template.getPoint("wallCorner2", world).getLocation();

    //    HashSet<Material> replacedMaterials = getReplacedMaterials();
    locationBlockDataMap =
        Utils.setBlocksInRegion(
            wallCorner1, wallCorner2, Material.GREEN_CONCRETE, new HashSet<>(), 1);
  }

  private static @NotNull HashSet<Material> getReplacedMaterials() {
    return new HashSet<>() {
      {
        addAll(Tag.BUTTONS.getValues());
        addAll(Tag.SLABS.getValues());
        addAll(Tag.FLOWERS.getValues());
        addAll(Tag.SMALL_FLOWERS.getValues());
        addAll(Tag.TALL_FLOWERS.getValues());
        addAll(Tag.SAPLINGS.getValues());
        addAll(Tag.BEE_GROWABLES.getValues());
        addAll(Tag.FENCES.getValues());
        addAll(Tag.TRAPDOORS.getValues());
        add(Material.DEAD_BUSH);
        add(Material.WATER);
        add(Material.LAVA);
        add(Material.TALL_GRASS);
        add(Material.LILY_PAD);
        add(Material.AIR);
        add(Material.SNOW);
        add(Material.BARRIER);
        add(Material.TORCH);
      }
    };
  }

  @Override
  public void end(IMatch match) {
    if (!(match instanceof CTFMatch ctfMatch)) {
      Main.warn("CTFBuildPhase was used with an incompatible match type!");
      match.end();
      return;
    }
    Utils.revertBlocks(locationBlockDataMap);
  }

  @Override
  public String getContextId() {
    return "ctfbuildphase";
  }

  @Override
  public List<String> getSidebarLines() {
    return MainConfig.getInstance().getCtfBuildSidebarText();
  }

  @Override
  public String getSidebarTitle() {
    return MainConfig.getInstance().getCtfBuildSidebarTitle();
  }

  @Override
  public PlaceholderData getInitialPlaceholderData(Player player) {
    return placeholderData;
  }
}
