package me.mortaldev.crusaders.menus.classes;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.listeners.ChatPromptListener;
import me.mortaldev.crusaders.menus.basicmenu.*;
import me.mortaldev.crusaders.menus.factories.ConfirmMenu;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class LoadoutItemsMenu extends BasicMenu<LoadoutItem> {

  private final ClassesManager classesManager;
  private final Classes classes;

  public LoadoutItemsMenu(MenuData menuData, Classes classes) {
    super(
        menuData,
        classes.getLoadout(),
        MenuConfig.disabledConfig().toBuilder()
            .enableOrder(true)
            .orderSlot(1)
            .enableBack(true)
            .backSlot(0)
            .build());
    this.classes = classes;
    this.classesManager = Main.getInstance().getServices().require(ClassesManager.class);
    allowBottomInventoryClick(true);
  }

  @Override
  public BasicMenu<LoadoutItem> getNewMenuInstance(MenuData menuData, Set<LoadoutItem> dataSet) {
    return new LoadoutItemsMenu(menuData, classes);
  }

  @Override
  public String getInventoryName() {
    return "Loadout: " + classes.getName();
  }

  @Override
  public Consumer<InventoryClickEvent> backButton() {
    return event -> {
      Player player = (Player) event.getWhoClicked();
      GUIManager.getInstance().openGUI(new ClassesManageMenu(new MenuData(), classes), player);
    };
  }

  public ItemStack getCreateButtonStack(Player player) {
    return ItemStackHelper.builder(Material.BUCKET)
        .name("&6&lAdd Item")
        .addLore("&7Add a loadout item to the class.")
        .addLore()
        .addLore("&7( click with item to add )")
        .build();
  }

  @Override
  public void decorate(Player player) {
    addButton(
        8,
        new InventoryButton()
            .creator(this::getCreateButtonStack)
            .consumer(this::createButtonConsumer));
    super.decorate(player);
  }

  public void createButtonConsumer(InventoryClickEvent event) {
    Player player = (Player) event.getWhoClicked();
    ItemStack cursor = event.getCursor();
    if (cursor.isEmpty()) {
      return;
    }
    classes.getLoadout().add(new LoadoutItem(cursor.clone()));
    classesManager.update(classes);
    GUIManager.getInstance().openGUI(new LoadoutItemsMenu(menuData, classes), player);
  }

  @Override
  public ItemStack getDataButtonDisplayStack(LoadoutItem data, Player player) {
    return ItemStackHelper.builder(data.getAdjustedStack())
        .addLore()
        .addLore("&7( left-click to edit name )")
        .addLore("&7( shift-click to remove )")
        .addLore("&7( right-click to edit description )")
        .build();
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(
      LoadoutItem data, MenuData menuData) {
    return event -> {
      Player player = (Player) event.getWhoClicked();
      if (event.getClick() == ClickType.SHIFT_LEFT || event.getClick() == ClickType.SHIFT_RIGHT) {
        ConfirmMenu confirmMenu =
            ConfirmMenu.builder()
                .prompt("Remove loadout item?")
                .centerItem(data.getAdjustedStack())
                .confirm(
                    confirmPlayer -> {
                      classes.removeLoadoutItem(data);
                      classesManager.update(classes);
                      GUIManager.getInstance()
                          .openGUI(new LoadoutItemsMenu(menuData, classes), confirmPlayer);
                    })
                .cancel(
                    cancelPlayer ->
                        GUIManager.getInstance()
                            .openGUI(new LoadoutItemsMenu(menuData, classes), cancelPlayer))
                .build();
        GUIManager.getInstance().openGUI(confirmMenu, player);
      } else if (event.isLeftClick()) {
        player.closeInventory();
        Component message =
            TextUtil.format(
                "&7(Lasts 30s) &3Enter the new &lname&3 for the item: ##&7[Original]##sgt:"
                    + data.getDisplayName()
                    + "##ttp:&7Click for original.");
        player.sendMessage(message);
        ChatPromptListener.makeRequest(
            player,
            30 * 20L,
            string -> {
              data.setDisplayName(string);
              classesManager.update(classes);
              GUIManager.getInstance().openGUI(new LoadoutItemsMenu(menuData, classes), player);
            });
      } else if (event.isRightClick()) {
        player.closeInventory();
        Component message =
            TextUtil.format(
                "&7(Lasts 30s) &3Enter the new &ldescription&3 for the item: ##&7[Original]##sgt:"
                    + data.getDescription()
                    + "##ttp:&7Click for original.");
        player.sendMessage(message);
        ChatPromptListener.makeRequest(
            player,
            30 * 20L,
            string -> {
              data.setDescription(string);
              classesManager.update(classes);
              GUIManager.getInstance().openGUI(new LoadoutItemsMenu(menuData, classes), player);
            });
      }
    };
  }

  @Override
  public List<OrderOption<LoadoutItem>> getOrderOptions() {
    return List.of(
        new OrderOption<>(
            "type",
            "Type",
            Comparator.comparing(
                (LoadoutItem item) -> item.getAdjustedStack().getType().name(),
                String.CASE_INSENSITIVE_ORDER)));
  }
}
