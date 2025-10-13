package me.mortaldev.crusaders.modules.spawn;

import me.mortaldev.crusaders.configs.MainConfig;
import me.mortaldev.crusaders.modules.main.MainData;
import me.mortaldev.crusaders.modules.main.MainDataCRUD;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.sidebar.ISidebarContext;
import me.mortaldev.crusaders.modules.sidebar.Placeholder;
import me.mortaldev.crusaders.modules.sidebar.PlaceholderData;
import me.mortaldev.crusaders.modules.sidebar.SidebarGroup;
import me.mortaldev.crusaders.utils.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.List;

public class SpawnManager implements ISidebarContext, Listener {

  public static final MainData MAIN_DATA = MainDataCRUD.getInstance().get();

  private static class Singleton {
    private static final SpawnManager INSTANCE = new SpawnManager();
  }

  public static SpawnManager getInstance() {
    return Singleton.INSTANCE;
  }

  private SpawnManager() {}

  private final SidebarGroup sidebarGroup = new SidebarGroup(this);

  public SidebarGroup getSidebarGroup() {
    return sidebarGroup;
  }

  @EventHandler
  public void onJoin(PlayerJoinEvent event) {
    event.joinMessage(Component.empty());
    MAIN_DATA
        .getSpawnWorld()
        .sendMessage(TextUtil.format("&e" + event.getPlayer().getName() + "&7 has entered CTF."));
    teleportSpawn(event.getPlayer());
  }

  @EventHandler
  public void onQuit(PlayerQuitEvent event) {
    event.quitMessage(Component.empty());
    MainDataCRUD.getInstance()
        .get()
        .getSpawnWorld()
        .sendMessage(TextUtil.format("&e" + event.getPlayer().getName() + "&7 left CTF."));
    sidebarGroup.removePlayer(event.getPlayer());
  }

  @EventHandler
  public void onWorldChange(PlayerChangedWorldEvent event) {
    if (event.getFrom() != MAIN_DATA.getSpawnWorld()) {
      return;
    }
    sidebarGroup.removePlayer(event.getPlayer());
  }

  public void teleportSpawn(Player player) {
    Location spawn = MainDataCRUD.getInstance().get().getSpawn();
    player.teleport(spawn);
    sidebarGroup.addPlayer(player);
    refreshSidebar();
    player.setHealth(20);
    player.setFoodLevel(20);
  }

  public void refreshSidebar() {
    sidebarGroup
        .getPlayerSidebars()
        .forEach((player, sidebar) -> sidebar.update(getInitialPlaceholderData(player)));
  }

  @Override
  public String getContextId() {
    return "spawn";
  }

  @Override
  public List<String> getSidebarLines() {
    return MainConfig.getInstance().getSpawnSidebarText();
  }

  @Override
  public String getSidebarTitle() {
    return MainConfig.getInstance().getSpawnSidebarTitle();
  }

  @Override
  public PlaceholderData getInitialPlaceholderData(Player player) {
    PlaceholderData placeholderData = new PlaceholderData();
    Profile profile =
        ProfileManager.getInstance()
            .getByID(player.getUniqueId().toString())
            .orElse(Profile.create(player.getUniqueId().toString()));
    ProfileManager.getInstance().add(profile);
    placeholderData.updateData(Placeholder.PLAYER_LEVEL, String.valueOf(profile.getLevel()));
    placeholderData.updateData(Placeholder.PLAYER_COINS, String.valueOf(profile.getCoins()));
    placeholderData.updateData(Placeholder.PLAYER_CREDITS, String.valueOf(profile.getCredits()));
    return placeholderData;
  }
}
