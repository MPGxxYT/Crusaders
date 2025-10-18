package me.mortaldev.crusaders.modules.spawn;

import me.mortaldev.crusaders.configs.SidebarConfig;
import me.mortaldev.crusaders.menus.PlayMenu;
import me.mortaldev.crusaders.modules.buttons.Button;
import me.mortaldev.crusaders.modules.buttons.ButtonManager;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.main.MainData;
import me.mortaldev.crusaders.modules.main.MainDataCRUD;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.sidebar.ISidebarContext;
import me.mortaldev.crusaders.modules.sidebar.Placeholder;
import me.mortaldev.crusaders.modules.sidebar.PlaceholderData;
import me.mortaldev.crusaders.modules.sidebar.SidebarGroup;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.List;

public class SpawnManager implements ISidebarContext, Listener {

  public static final MainData MAIN_DATA = MainDataCRUD.getInstance().get();

  private static class Singleton {
    private static final SpawnManager INSTANCE = new SpawnManager();
  }

  public static SpawnManager getInstance() {
    return Singleton.INSTANCE;
  }

  private SpawnManager() {
  }

  public void init() {
    Button playButton =
        new Button("play_game")
            .creator(
                player1 ->
                    ItemStackHelper.builder(Material.ENDER_PEARL)
                        .name("&6&lPlay Crusaders")
                        .addLore("&7( click to play )")
                        .build())
            .consumer(event -> GUIManager.getInstance().openGUI(new PlayMenu(), event.getPlayer()));
    ButtonManager.getInstance().registerButton(playButton);
  }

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

  @EventHandler
  public void onDamage(EntityDamageEvent event) {
    if (!event.getEntityType().equals(EntityType.PLAYER)) {
      return;
    }
    Entity entity = event.getEntity();
    Location spawn = MainDataCRUD.getInstance().get().getSpawn();
    if (!entity.getWorld().equals(spawn.getWorld())) {
      return;
    }
    if (entity.getY() < 0) {
      entity.teleport(spawn);
    }
    event.setCancelled(true);
  }

  public void teleportSpawn(Player player) {
    Location spawn = MainDataCRUD.getInstance().get().getSpawn();
    player.teleport(spawn);
    sidebarGroup.addPlayer(player);
    refreshSidebar();
    player.setHealth(20);
    player.setFoodLevel(20);
    player.clearActivePotionEffects();
    giveItems(player);
  }

  public void giveItems(Player player) {
    PlayerInventory inventory = player.getInventory();
    clearItems(player); // Use clearItems to handle untracking
    inventory.setArmorContents(null);

    String playButtonId = "play_game";
    String ultimateSelectorId = "ultimate_selector";
    String classSelectorId = "class_selector";

    ItemStack playGame = ButtonManager.getInstance().getIcon(playButtonId, player);
    ItemStack lead =
        ItemStackHelper.builder(Material.LEAD)
            .name("&a&lSling")
            .addLore("&7Sling yourself forward!")
            .build();

    inventory.setItem(0, playGame);
    ButtonManager.getInstance().trackButton(player, 0, playButtonId);

    inventory.setItem(4, lead);

    ItemStack ultimateSelector = ButtonManager.getInstance().getIcon(ultimateSelectorId, player);
    inventory.setItem(7, ultimateSelector);
    ButtonManager.getInstance().trackButton(player, 7, ultimateSelectorId);

    ItemStack classSelector = ButtonManager.getInstance().getIcon(classSelectorId, player);
    inventory.setItem(8, classSelector);
    ButtonManager.getInstance().trackButton(player, 8, classSelectorId);
  }

  public void refreshSidebar() {
    sidebarGroup
        .getPlayerSidebars()
        .forEach((player, sidebar) -> sidebar.update(getInitialPlaceholderData(player)));
  }

  public void clearItems(Player player) {
    player.getInventory().clear();
    for (int i = 0; i < player.getInventory().getSize(); i++) {
      ButtonManager.getInstance().untrackButton(player, i);
    }
  }

  @Override
  public String getContextId() {
    return "spawn";
  }

  @Override
  public List<String> getSidebarLines() {
    return SidebarConfig.getInstance().getSpawnSidebarText();
  }

  @Override
  public String getSidebarTitle() {
    return SidebarConfig.getInstance().getSpawnSidebarTitle();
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
