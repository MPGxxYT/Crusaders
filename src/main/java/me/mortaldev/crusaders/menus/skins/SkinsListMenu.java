package me.mortaldev.crusaders.menus.skins;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.QuickSelectionMenu;
import me.mortaldev.crusaders.menus.basicmenu.BasicMenu;
import me.mortaldev.crusaders.menus.basicmenu.EnumFilter;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.basicmenu.OrderOption;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.modules.itemsadder.ItemsAdderAPI;
import me.mortaldev.crusaders.modules.skins.Rarity;
import me.mortaldev.crusaders.modules.skins.Skin;
import me.mortaldev.crusaders.modules.skins.SkinRegistry;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class SkinsListMenu extends BasicMenu<Skin> {

  private String selectedClassFilter; // null means "All Classes"
  private final SkinRegistry skinRegistry;

  public SkinsListMenu(MenuData menuData) {
    this(menuData, null);
  }

  public SkinsListMenu(MenuData menuData, String selectedClassFilter) {
    super(menuData, Main.getInstance().getServices().skins().getSet());
    this.skinRegistry = Main.getInstance().getServices().skins();
    this.selectedClassFilter = selectedClassFilter;
  }

  @Override
  public Set<Skin> getDataSet() {
    // Apply class filter on top of base dataset
    Set<Skin> baseSet = super.getDataSet();
    if (selectedClassFilter == null) {
      return baseSet;
    }
    return baseSet.stream()
        .filter(skin -> skin.isCompatibleWithClass(selectedClassFilter))
        .collect(Collectors.toSet());
  }

  @Override
  public BasicMenu<Skin> getNewMenuInstance(MenuData menuData, Set<Skin> dataSet) {
    return new SkinsListMenu(menuData, selectedClassFilter);
  }

  @Override
  public String getInventoryName() {
    return "Skins Management";
  }

  @Override
  public Consumer<InventoryClickEvent> backButton() {
    return event -> {
      Player player = (Player) event.getWhoClicked();
      GUIManager.getInstance().openGUI(new SkinsAdminMenu(menuData), player);
    };
  }

  @Override
  public boolean hasCreateButton() {
    return true;
  }

  @Override
  public Runnable createNewData(String textEntry, InventoryClickEvent event, MenuData menuData) {
    return () -> {
      Player player = (Player) event.getWhoClicked();
      Skin skin = new Skin(textEntry, textEntry, GearType.HELMET, "", Rarity.COMMON, null);
      skinRegistry.add(skin);
      skinRegistry.update(skin);
      GUIManager.getInstance().openGUI(new SkinEditMenu(menuData, skin), player);
    };
  }

  @Override
  public boolean isDuplicate(String id) {
    return skinRegistry.exists(id);
  }

  @Override
  public Predicate<Skin> getSearchPredicate(String searchQuery) {
    return skin ->
        skin.getId().toLowerCase().contains(searchQuery.toLowerCase())
            || skin.getDisplayName().toLowerCase().contains(searchQuery.toLowerCase());
  }

  @Override
  public ItemStack getDataButtonDisplayStack(Skin skin, Player player) {
    ItemStack customStack =
        ItemsAdderAPI.getCustomStack(skin.getCustomStackId(), skin.getGearType().getBaseMaterial());

    String classInfo =
        skin.isUniversal() ? "&7Universal (any class)" : "&7Class: &f" + skin.getClassId();

    return ItemStackHelper.builder(customStack)
        .name("&3" + skin.getDisplayName())
        .addLore("&7ID: &f" + skin.getId())
        .addLore("&7Type: &f" + skin.getGearType().getDisplayName())
        .addLore("&7Rarity: &f" + skin.getRarity().name())
        .addLore(classInfo)
        .addLore()
        .addLore("&7CustomStack: &f" + skin.getCustomStackId())
        .addLore()
        .addLore("&e&lLEFT CLICK &7to edit")
        .addLore("&c&lSHIFT+RIGHT CLICK &7to delete")
        .build();
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(Skin skin, MenuData menuData) {
    return event -> {
      Player player = (Player) event.getWhoClicked();

      // Delete on shift+right click
      if (event.isShiftClick() && event.isRightClick()) {
        skinRegistry.remove(skin);
        player.sendMessage(TextUtil.format("&cDeleted skin: &f" + skin.getDisplayName()));
        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 1f);
        GUIManager.getInstance().openGUI(new SkinsListMenu(menuData), player);
        return;
      }

      // Edit on left click
      if (event.isLeftClick()) {
        GUIManager.getInstance().openGUI(new SkinEditMenu(menuData, skin), player);
      }
    };
  }

  @Override
  public List<OrderOption<Skin>> getOrderOptions() {
    return List.of(
        new OrderOption<>(
            "alphabetical",
            "Alphabetical",
            Comparator.comparing(Skin::getId, String.CASE_INSENSITIVE_ORDER)),
        new OrderOption<>("rarity", "Rarity", Comparator.comparing(Skin::getRarity).reversed()),
        new OrderOption<>("type", "Type", Comparator.comparing(skin -> skin.getGearType().name())));
  }

  @Override
  public List<EnumFilter<Skin, ?>> getEnumFilters() {
    return List.of(
        new EnumFilter<>("gear-type", "Gear Type", GearType.class, Skin::getGearType),
        new EnumFilter<>("rarity", "Rarity", Rarity.class, Skin::getRarity));
  }

  @Override
  public HashMap<InventoryButton, Integer> getCustomButtons() {
    HashMap<InventoryButton, Integer> buttons = new HashMap<>();

    // Override filter button to add class filter at slot 2
    buttons.put(customFilterButton(), 2);

    // Create armor set button at slot 7
    buttons.put(createArmorSetButton(), 7);

    return buttons;
  }

  private InventoryButton customFilterButton() {
    return new InventoryButton()
        .creator(
            player -> {
              List<EnumFilter<Skin, ?>> enumFilters = getEnumFilters();
              int activeIndex = menuData.getActiveFilterIndex();

              ItemStackHelper.Builder builder =
                  ItemStackHelper.builder(Material.HOPPER)
                      .name("&3&lFilters")
                      .addLore("&7Manage and apply filters to the list.")
                      .addLore("");

              // Class filter (always shown first, before enum filters)
              addClassFilterLore(builder);

              // Enum filters
              for (int i = 0; i < enumFilters.size(); i++) {
                EnumFilter<Skin, ?> filter = enumFilters.get(i);
                String currentSetting =
                    menuData
                        .getEnumFilter(filter.filterId())
                        .map(val -> ((MenuData.IDisplayName) val).getDisplayName())
                        .orElse("All");
                builder.addLore("&7  " + filter.filterName() + ": &f" + currentSetting);
              }

              builder
                  .addLore("")
                  .addLore("&bLeft-Click: &7Change class filter.")
                  .addLore("&bRight-Click: &7Cycle other filters.");

              return builder.build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();

              if (event.isLeftClick()) {
                // Open class selection menu
                List<Classes> allClasses =
                    Main.getInstance().getServices().classesManager().getSet().stream()
                        .sorted(Comparator.comparing(Classes::getName))
                        .toList();

                // Add "All Classes" option
                List<ClassOption> options = new ArrayList<>();
                options.add(new ClassOption(null, "All Classes", Material.BARRIER));
                for (Classes clazz : allClasses) {
                  options.add(new ClassOption(clazz.getId(), clazz.getName(), clazz.getIcon()));
                }

                QuickSelectionMenu.builder(options)
                    .title("&3Filter by Class")
                    .toItemStack(
                        option -> {
                          boolean isSelected =
                              (selectedClassFilter == null && option.id == null)
                                  || (selectedClassFilter != null
                                      && selectedClassFilter.equals(option.id));
                          return ItemStackHelper.builder(option.icon)
                              .name("&3&l" + option.name)
                              .addLore(
                                  option.id == null
                                      ? "&7Show all skins"
                                      : "&7Show only " + option.name + " skins")
                              .addLore()
                              .addLore(isSelected ? "&a&l✓ Selected" : "&7( click to select )")
                              .build();
                        })
                    .onSelect(
                        (option, p) -> {
                          selectedClassFilter = option.id;
                          p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1.5f);
                        })
                    .returnTo(() -> new SkinsListMenu(menuData, selectedClassFilter))
                    .open(player);
              } else if (event.isRightClick()) {
                // Cycle enum filters (original behavior)
                List<EnumFilter<Skin, ?>> filters = getEnumFilters();
                if (!filters.isEmpty()) {
                  menuData.cycleActiveFilter(filters.size());
                  GUIManager.getInstance()
                      .openGUI(new SkinsListMenu(menuData, selectedClassFilter), player);
                  player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1.5f);
                }
              }
            });
  }

  private void addClassFilterLore(ItemStackHelper.Builder builder) {
    if (selectedClassFilter == null) {
      builder.addLore("&7  Class: &f&lAll Classes");
    } else {
      String className =
          Main.getInstance()
              .getServices()
              .classesManager()
              .getByID(selectedClassFilter)
              .map(Classes::getName)
              .orElse(selectedClassFilter);
      builder.addLore("&7  Class: &f" + className);
    }
  }

  private static class ClassOption {
    final String id;
    final String name;
    final Material icon;

    ClassOption(String id, String name, Material icon) {
      this.id = id;
      this.name = name;
      this.icon = icon;
    }
  }

  private InventoryButton createArmorSetButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ARMOR_STAND)
                    .name("&6&lCreate Armor Set")
                    .addLore("&7Quickly create a full armor set")
                    .addLore("&7(helmet, chestplate, leggings, boots)")
                    .addLore("&7for a specific class.")
                    .addLore()
                    .addLore("&7( click to open creator )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new ArmorSetCreationMenu(menuData), player);
            });
  }
}
