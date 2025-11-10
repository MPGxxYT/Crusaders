package me.mortaldev.crusaders.menus.classes;

import java.util.*;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.listeners.ChatPromptListener;
import me.mortaldev.crusaders.menus.basicmenu.*;
import me.mortaldev.crusaders.menus.factories.ConfirmMenu;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.ConfiguredTrait;
import me.mortaldev.crusaders.modules.classes.trait.Passive;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import net.kyori.adventure.text.Component;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class ClassesManageMenu extends BasicMenu<LoadoutItem> {

  public static final int ORDER_SLOT = 7;
  public static final int BACK_SLOT = 0;
  private final Classes classes;

  public ClassesManageMenu(MenuData menuData, Classes classes) {
    super(
        menuData,
        classes.getLoadout(),
        MenuConfig.disabledConfig().toBuilder()
            .enableOrder(true)
            .orderSlot(ORDER_SLOT)
            .enableBack(true)
            .backSlot(BACK_SLOT)
            .build());
    this.classes = classes;
    allowBottomInventoryClick(true);
  }

  @Override
  public BasicMenu<LoadoutItem> getNewMenuInstance(MenuData menuData, Set<LoadoutItem> dataSet) {
    return new ClassesManageMenu(menuData, classes);
  }

  @Override
  public String getInventoryName() {
    return "Editing class: " + classes.getId();
  }

  @Override
  public Consumer<InventoryClickEvent> backButton() {
    return (event) ->
        GUIManager.getInstance().openGUI(new ClassesMenu(menuData), (Player) event.getWhoClicked());
  }

  @Override
  public ItemStack getDataButtonDisplayStack(LoadoutItem data, Player player) {
    return ItemStackHelper.builder(data.getAdjustedStack())
        .addLore()
        .addLore("&7( left-click to edit name )")
        .addLore("&7( middle-click to remove )")
        .addLore("&7( right-click to edit description )")
        .build();
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(
      LoadoutItem data, MenuData menuData) {
    return (event) -> {
      Player player = (Player) event.getWhoClicked();
      if (event.getClick() == ClickType.MIDDLE) { // MIDDLE CLICK
        ConfirmMenu confirmMenu =
            ConfirmMenu.builder()
                .prompt("Remove loadout item?")
                .centerItem(data.getAdjustedStack())
                .confirm(
                    confirmPlayer -> {
                      classes.removeLoadoutItem(data);
                      ClassesManager.getInstance().update(classes);
                      GUIManager.getInstance()
                          .openGUI(new ClassesManageMenu(menuData, classes), confirmPlayer);
                    })
                .cancel(
                    cancelPlayer ->
                        GUIManager.getInstance()
                            .openGUI(new ClassesManageMenu(menuData, classes), cancelPlayer))
                .build();
        GUIManager.getInstance().openGUI(confirmMenu, player);
      } else if (event.isLeftClick()) { // LEFT CLICK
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
            (string) -> {
              data.setDisplayName(string);
              ClassesManager.getInstance().update(classes);
              GUIManager.getInstance().openGUI(new ClassesManageMenu(menuData, classes), player);
            });
      } else if (event.isRightClick()) { // RIGHT CLICK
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
            (string) -> {
              data.setDescription(string);
              ClassesManager.getInstance().update(classes);
              GUIManager.getInstance().openGUI(new ClassesManageMenu(menuData, classes), player);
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

  @Override
  public HashMap<InventoryButton, Integer> getCustomButtons() {
    return new HashMap<>() {
      {
        put(IconButton(), 2);
        put(NameAndDescriptionButton(), 3);
        put(PowersButton(), 4);
        put(CostButton(), 5);
        put(AddItemButton(), 8);
      }
    };
  }

  private InventoryButton CostButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.SUNFLOWER)
                    .name("&3&lCost")
                    .addLore("&7The cost to purchase this class.")
                    .addLore()
                    .addLore("&3Current:&f " + classes.getCost() + " Coins")
                    .addLore()
                    .addLore("&7( click to change )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              new AnvilGUI.Builder()
                  .plugin(Main.getInstance())
                  .title("Cost")
                  .itemLeft(
                      ItemStackHelper.builder(Material.SUNFLOWER)
                          .name(String.valueOf(classes.getCost()))
                          .build())
                  .onClick(
                      (slot, stateSnapshot) -> {
                        if (slot == 2) {
                          String textEntry = stateSnapshot.getText();
                          textEntry = textEntry.trim();
                          String pattern = "^[0-9]\\d*$";
                          Pattern regex = Pattern.compile(pattern);
                          Matcher matcher = regex.matcher(textEntry);
                          if (!matcher.matches() || textEntry.isBlank()) {
                            player.sendMessage(TextUtil.format("&cPlease enter a valid number."));
                            player.playSound(player.getLocation(), getDenySound(), 1, 1);
                            GUIManager.getInstance()
                                .openGUI(new ClassesManageMenu(menuData, classes), player);
                            return Collections.emptyList();
                          }
                          classes.setCost(Integer.parseInt(textEntry));
                          ClassesManager.getInstance().update(classes);
                          GUIManager.getInstance()
                              .openGUI(new ClassesManageMenu(menuData, classes), player);
                        }
                        return Collections.emptyList();
                      })
                  .open(player);
            });
  }

  private InventoryButton PowersButton() {
    return new InventoryButton()
        .creator(
            player -> {
              ItemStackHelper.Builder builder =
                  ItemStackHelper.builder(Material.WIND_CHARGE)
                      .name("&3&lPowers")
                      .addLore("&7The abilities & passives of this class.")
                      .addLore();
              for (ConfiguredTrait ability : classes.getConfiguredAbilities()) {
                builder
                    .addLore("&3&l" + ability.getName())
                    .addLore(" &f" + ability.getDescription())
                    .addLore();
              }
              for (ConfiguredTrait passive : classes.getConfiguredPassives()) {
                builder
                    .addLore("&3&l" + passive.getName())
                    .addLore(" &f" + passive.getDescription())
                    .addLore();
              }
              return builder.addLore("&7( click to edit )").build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              // TODO: class powers editor
            });
  }

  private InventoryButton IconButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ITEM_FRAME)
                    .name("&3&lIcon")
                    .addLore("&7The display material used with this class.")
                    .addLore("")
                    .addLore("&3Current: &f" + classes.getIcon().name())
                    .addLore()
                    .addLore("&7( click to change )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              new AnvilGUI.Builder()
                  .plugin(Main.getInstance())
                  .title("Change Icon")
                  .itemLeft(
                      ItemStackHelper.builder(Material.ITEM_FRAME)
                          .name(classes.getIcon().name())
                          .build())
                  .onClick(
                      (slot, stateSnapshot) -> {
                        if (slot == 2) {
                          String textEntry = stateSnapshot.getText();
                          textEntry = textEntry.trim();
                          if (textEntry.isEmpty()) {
                            GUIManager.getInstance()
                                .openGUI(new ClassesManageMenu(menuData, classes), player);
                            return new ArrayList<>();
                          }
                          try {
                            Material material = Material.valueOf(textEntry);
                            classes.setIcon(material);
                            ClassesManager.getInstance().update(classes);
                          } catch (IllegalArgumentException e) {
                            player.playSound(player.getLocation(), getDenySound(), 1, 1);
                          }
                          GUIManager.getInstance()
                              .openGUI(new ClassesManageMenu(menuData, classes), player);
                        }
                        return Collections.emptyList();
                      })
                  .open(player);
            });
  }

  private InventoryButton NameAndDescriptionButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.PAPER)
                    .name("&3&lName & Description")
                    .addLore("&7Change the name and description of this class.")
                    .addLore()
                    .addLore("&3&lName: &f" + classes.getName())
                    .addLore("&3&lDescription:")
                    .addLore(
                        " &f"
                            + (classes.getDescription().isEmpty()
                                ? "<none>"
                                : classes.getDescription()))
                    .addLore()
                    .addLore("&7( left-click to edit name )")
                    .addLore("&7( right-click to edit description )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              if (event.isLeftClick()) {
                player.closeInventory();
                Component message =
                    TextUtil.format(
                        "&7(Lasts 30s) &3Enter the new name for the class: ##&7[Original]##sgt:"
                            + classes.getName()
                            + "##ttp:&7Click for original name.");
                player.sendMessage(message);
                ChatPromptListener.makeRequest(
                    player,
                    30 * 20L,
                    (string) -> {
                      classes.setName(string);
                      ClassesManager.getInstance().update(classes);
                      GUIManager.getInstance()
                          .openGUI(new ClassesManageMenu(menuData, classes), player);
                    });
              } else if (event.isRightClick()) {
                new AnvilGUI.Builder()
                    .plugin(Main.getInstance())
                    .title("Edit Description")
                    .itemLeft(
                        ItemStackHelper.builder(Material.PAPER)
                            .name(
                                classes.getDescription().isEmpty() ? " " : classes.getDescription())
                            .build())
                    .onClick(
                        (slot, stateSnapshot) -> {
                          if (slot == 2) {
                            String textEntry = stateSnapshot.getText();
                            textEntry = textEntry.trim();
                            if (textEntry.isEmpty()) {
                              GUIManager.getInstance()
                                  .openGUI(new ClassesManageMenu(menuData, classes), player);
                              return Collections.emptyList();
                            }
                            classes.setDescription(textEntry);
                            ClassesManager.getInstance().update(classes);
                            GUIManager.getInstance()
                                .openGUI(new ClassesManageMenu(menuData, classes), player);
                          }
                          return Collections.emptyList();
                        })
                    .open(player);
              }
            });
  }

  private InventoryButton AddItemButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.BUCKET)
                    .name("&6&lAdd Item")
                    .addLore("&7Add a loadout item to the class.")
                    .addLore("&7Only ONE type of armor in each class.")
                    .addLore()
                    .addLore("&7( click with item to add )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              ItemStack cursor = event.getCursor();
              if (cursor == null || cursor.isEmpty()) {
                return;
              }
              classes.getLoadout().add(new LoadoutItem(cursor.clone()));
              ClassesManager.getInstance().update(classes);
              GUIManager.getInstance().openGUI(new ClassesManageMenu(menuData, classes), player);
            });
  }
}
