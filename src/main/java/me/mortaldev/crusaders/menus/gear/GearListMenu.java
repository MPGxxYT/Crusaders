package me.mortaldev.crusaders.menus.gear;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.basicmenu.BasicMenu;
import me.mortaldev.crusaders.menus.basicmenu.EnumFilter;
import me.mortaldev.crusaders.menus.basicmenu.MenuConfig;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.basicmenu.OrderOption;
import me.mortaldev.crusaders.menus.classes.ClassesManageMenu;
import me.mortaldev.crusaders.menus.factories.ConfirmMenu;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.gear.GearSlot;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class GearListMenu extends BasicMenu<GearSlot> {

  public static final int CREATE_SLOT = 6;
  public static final int ORDER_SLOT = 7;
  public static final int BACK_SLOT = 0;
  private final Classes classes;

  public GearListMenu(MenuData menuData, Classes classes) {
    super(
        menuData,
        new HashSet<>(classes.getGear()),
        MenuConfig.disabledConfig().toBuilder()
            .enableCreate(true)
            .createSlot(6)
            .enableOrder(true)
            .orderSlot(ORDER_SLOT)
            .enableBack(true)
            .backSlot(BACK_SLOT)
            .build());
    this.classes = classes;
  }

  @Override
  public BasicMenu<GearSlot> getNewMenuInstance(MenuData menuData, Set<GearSlot> dataSet) {
    return new GearListMenu(menuData, classes);
  }

  @Override
  public String getInventoryName() {
    return "Gear: " + classes.getId();
  }

  @Override
  public Consumer<InventoryClickEvent> backButton() {
    return (event) ->
        GUIManager.getInstance()
            .openGUI(new ClassesManageMenu(menuData, classes), (Player) event.getWhoClicked());
  }

  @Override
  public boolean hasCreateButton() {
    return true;
  }

  @Override
  public boolean skipCreateAnvil() {
    return true;
  }

  @Override
  public void onCreateButtonClick(InventoryClickEvent event, MenuData menuData) {
    Player player = (Player) event.getWhoClicked();
    // Open gear type selection - ID will be auto-generated
    GUIManager.getInstance().openGUI(new GearTypeSelectMenu(menuData, classes), player);
  }

  @Override
  public Runnable createNewData(String textEntry, InventoryClickEvent event, MenuData menuData) {
    // Not used since we skip the anvil
    return () -> {};
  }

  @Override
  public boolean isDuplicate(String id) {
    return classes.getGearSlot(id) != null;
  }

  @Override
  public Predicate<GearSlot> getSearchPredicate(String searchQuery) {
    String lower = searchQuery.toLowerCase();
    return slot ->
        slot.getId().toLowerCase().contains(lower)
            || slot.getDisplayName().toLowerCase().contains(lower);
  }

  @Override
  public ItemStack getDataButtonDisplayStack(GearSlot data, Player player) {
    String slotDisplay;
    if (data.getGearType().isArmor()) {
      slotDisplay = "Armor";
    } else if (data.getInventorySlot() < 0) {
      slotDisplay = "Auto";
    } else {
      slotDisplay = String.valueOf(data.getInventorySlot());
    }

    ItemStackHelper.Builder builder = ItemStackHelper.builder(data.getGearType().getBaseMaterial())
        .name("&3&l" + data.getDisplayName())
        .addLore("&7ID: &f" + data.getId())
        .addLore("&7Type: &f" + data.getGearType().getDisplayName())
        .addLore("&7Slot: &f" + slotDisplay);

    if (data.isAbilityManaged()) {
      builder.addLore("&7Ability: &f" + data.getAbilityType());
    }

    builder.addLore()
        .addLore("&7Attributes:")
        .addLore(data.getAttributes().toLoreDev())
        .addLore()
        .addLore("&7( left-click to edit )");

    if (!data.isAbilityManaged()) {
      builder.addLore("&7( right-click to delete )");
    } else {
      builder.addLore("&8( managed by ability )");
    }

    return builder.build();
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(GearSlot data, MenuData menuData) {
    return (event) -> {
      Player player = (Player) event.getWhoClicked();

      if (event.isRightClick()) {
        // Prevent deletion of ability-managed GearSlots
        if (data.isAbilityManaged()) {
          player.sendMessage(TextUtil.format("&cThis gear slot is managed by an ability and cannot be deleted."));
          player.playSound(player.getLocation(), getDenySound(), 1, 1);
          return;
        }

        // Delete confirmation
        ConfirmMenu confirmMenu =
            ConfirmMenu.builder()
                .prompt("Delete gear slot?")
                .centerItem(
                    ItemStackHelper.builder(data.getGearType().getBaseMaterial())
                        .name(data.getDisplayName())
                        .build())
                .confirm(
                    confirmPlayer -> {
                      classes.removeGearSlot(data);
                      ClassesManager.getInstance().update(classes);
                      GUIManager.getInstance()
                          .openGUI(new GearListMenu(menuData, classes), confirmPlayer);
                    })
                .cancel(
                    cancelPlayer ->
                        GUIManager.getInstance()
                            .openGUI(new GearListMenu(menuData, classes), cancelPlayer))
                .build();
        GUIManager.getInstance().openGUI(confirmMenu, player);
      } else if (event.isLeftClick()) {
        // Open edit menu
        GUIManager.getInstance().openGUI(new GearSlotManageMenu(menuData, classes, data), player);
      }
    };
  }

  @Override
  public Sound getDenySound() {
    return Sound.BLOCK_NOTE_BLOCK_BASS;
  }

  @Override
  public List<OrderOption<GearSlot>> getOrderOptions() {
    return List.of(
        new OrderOption<>(
            "name",
            "Name",
            Comparator.comparing(GearSlot::getDisplayName, String.CASE_INSENSITIVE_ORDER)),
        new OrderOption<>("type", "Type", Comparator.comparing(slot -> slot.getGearType().name())),
        new OrderOption<>("slot", "Slot", Comparator.comparingInt(GearSlot::getInventorySlot)));
  }

  @Override
  public List<EnumFilter<GearSlot, ?>> getEnumFilters() {
    return List.of(
        new EnumFilter<>("gearType", "Gear Type", GearType.class, GearSlot::getGearType));
  }
}
