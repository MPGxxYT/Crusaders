package me.mortaldev.crusaders.modules.lobby;

import me.mortaldev.crusaders.menus.classes.ClassSelectionMenu;
import me.mortaldev.crusaders.menus.ultimates.UltimateSelectionMenu;
import me.mortaldev.crusaders.modules.buttons.Button;
import me.mortaldev.crusaders.modules.itemsadder.ItemsAdderAPI;
import me.mortaldev.crusaders.modules.spawn.SpawnManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Material;

public class LobbyButtonFactory {

  private final SpawnManager spawnManager;

  public LobbyButtonFactory(SpawnManager spawnManager) {
    this.spawnManager = spawnManager;
  }

  public Button createLeaveButton() {
    return new Button("leave")
        .creator(
            player ->
                ItemStackHelper.builder(ItemsAdderAPI.getCustomStack("exit", Material.RED_BED))
                    .name("&c&lLeave Lobby")
                    .addLore("&7Click to leave and return to spawn.")
                    .build())
        .consumer(
            event -> spawnManager.teleportSpawn(event.getPlayer()));
  }

  public Button createClassSelectorButton() {
    return new Button("class_selector")
        .creator(
            player ->
                ItemStackHelper.builder(Material.NETHER_STAR)
                    .name("&9&lClasses")
                    .addLore("&7Select your class.")
                    .build())
        .consumer(
            event -> GUIManager.getInstance().openGUI(new ClassSelectionMenu(), event.getPlayer()));
  }

  public Button createUltimateSelectorButton() {
    return new Button("ultimate_selector")
        .creator(
            player ->
                ItemStackHelper.builder(Material.DIAMOND)
                    .name("&1&lUltimates")
                    .addLore("&7Select your ultimate.")
                    .addLore("&cThis cannot be changed once a game has begun!")
                    .build())
        .consumer(
            event ->
                GUIManager.getInstance().openGUI(new UltimateSelectionMenu(), event.getPlayer()));
  }
}
