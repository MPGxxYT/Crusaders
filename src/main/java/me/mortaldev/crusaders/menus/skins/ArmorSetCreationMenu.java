package me.mortaldev.crusaders.menus.skins;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.QuickSelectionMenu;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.modules.skins.Rarity;
import me.mortaldev.crusaders.modules.skins.Skin;
import me.mortaldev.crusaders.modules.skins.SkinRegistry;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class ArmorSetCreationMenu extends InventoryGUI {

  private final MenuData menuData;
  private final ClassesManager classesManager = Main.getInstance().getServices().classesManager();
  private final SkinRegistry skinRegistry = Main.getInstance().getServices().require(SkinRegistry.class);
  private String formatString = "{class}_default_{gear}";
  private String selectedClassId = null;
  private Rarity selectedRarity = Rarity.COMMON;

  public ArmorSetCreationMenu(MenuData menuData) {
    this.menuData = menuData;
  }

  public ArmorSetCreationMenu(
      MenuData menuData, String formatString, String selectedClassId, Rarity selectedRarity) {
    this.menuData = menuData;
    this.formatString = formatString;
    this.selectedClassId = selectedClassId;
    this.selectedRarity = selectedRarity;
  }

  @Override
  public void decorate(Player player) {
    // Back button
    addButton(0, backButton());

    // Format string button
    addButton(11, formatStringButton());

    // Class selection button
    addButton(13, classSelectionButton());

    // Rarity selection button
    addButton(15, raritySelectionButton());

    // Preview
    addButton(20, previewButton(GearType.HELMET));
    addButton(21, previewButton(GearType.CHESTPLATE));
    addButton(22, previewButton(GearType.LEGGINGS));
    addButton(23, previewButton(GearType.BOOTS));

    // Create button
    if (selectedClassId != null) {
      addButton(31, createButton());
    }

    super.decorate(player);
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 9 * 4, TextUtil.format("&6&lCreate Armor Set"));
  }

  private InventoryButton backButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ARROW)
                    .name("&c&lBack")
                    .addLore("&7Return to skins management.")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new SkinsListMenu(menuData), player);
            });
  }

  private InventoryButton formatStringButton() {
    return new InventoryButton()
        .creator(
            player -> {
              ItemStackHelper.Builder builder =
                  ItemStackHelper.builder(Material.NAME_TAG)
                      .name("&3&lFormat String")
                      .addLore("&7Define the naming pattern for skins.")
                      .addLore()
                      .addLore("&7Current format:")
                      .addLore("&f  " + formatString)
                      .addLore()
                      .addLore("&7Available variables:")
                      .addLore("&f  {class} &7- Class ID")
                      .addLore("&f  {gear} &7- Gear type (helmet, chestplate, etc.)")
                      .addLore()
                      .addLore("&7This format is used for both the")
                      .addLore("&7skin ID and CustomStack ID.")
                      .addLore()
                      .addLore("&7( click to edit )");

              return builder.build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              new AnvilGUI.Builder()
                  .plugin(Main.getInstance())
                  .title("Format String")
                  .itemLeft(
                      ItemStackHelper.builder(Material.PAPER).name(formatString).build())
                  .onClick(
                      (slot, stateSnapshot) -> {
                        if (slot == 2) {
                          String newFormat = stateSnapshot.getText().trim();
                          if (!newFormat.isBlank()) {
                            formatString = newFormat;
                          }
                          Bukkit.getScheduler()
                              .runTask(
                                  Main.getInstance(),
                                  () -> {
                                    GUIManager.getInstance()
                                        .openGUI(
                                            new ArmorSetCreationMenu(
                                                menuData,
                                                formatString,
                                                selectedClassId,
                                                selectedRarity),
                                            player);
                                  });
                        }
                        return List.of();
                      })
                  .open(player);
            });
  }

  private InventoryButton classSelectionButton() {
    return new InventoryButton()
        .creator(
            player -> {
              ItemStackHelper.Builder builder =
                  ItemStackHelper.builder(Material.PLAYER_HEAD)
                      .name("&3&lClass Selection")
                      .addLore("&7Select the class for this armor set.");

              if (selectedClassId == null) {
                builder.addLore("&7Current: &c&lNone Selected");
              } else {
                String className =
                    classesManager
                        .getByID(selectedClassId)
                        .map(Classes::getName)
                        .orElse(selectedClassId);
                builder.addLore("&7Current: &f" + className);
              }

              builder.addLore("").addLore("&7( click to select )");

              return builder.build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();

              List<Classes> allClasses =
                  classesManager.getSet().stream()
                      .sorted(Comparator.comparing(Classes::getName))
                      .toList();

              if (allClasses.isEmpty()) {
                player.sendMessage(TextUtil.format("&cNo classes available!"));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1f, 0.5f);
                return;
              }

              QuickSelectionMenu.builder(allClasses)
                  .title("&3Select Class")
                  .toItemStack(
                      clazz -> {
                        boolean isSelected =
                            selectedClassId != null && selectedClassId.equals(clazz.getId());
                        return ItemStackHelper.builder(clazz.getIcon())
                            .name("&3&l" + clazz.getName())
                            .addLore("&7ID: &f" + clazz.getId())
                            .addLore("&7" + clazz.getDescription())
                            .addLore()
                            .addLore(isSelected ? "&a&l✓ Selected" : "&7( click to select )")
                            .build();
                      })
                  .onSelect(
                      (clazz, p) -> {
                        selectedClassId = clazz.getId();
                        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1.5f);
                      })
                  .returnTo(
                      () ->
                          new ArmorSetCreationMenu(
                              menuData, formatString, selectedClassId, selectedRarity))
                  .open(player);
            });
  }

  private InventoryButton raritySelectionButton() {
    return new InventoryButton()
        .creator(
            player -> {
              ItemStackHelper.Builder builder =
                  ItemStackHelper.builder(Material.DIAMOND)
                      .name("&3&lRarity Selection")
                      .addLore("&7Select the rarity for this armor set.")
                      .addLore()
                      .addLore("&7Current: &f" + selectedRarity.name())
                      .addLore()
                      .addLore("&7( click to select )");

              return builder.build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();

              QuickSelectionMenu.builder(Arrays.asList(Rarity.values()))
                  .title("&3Select Rarity")
                  .toItemStack(
                      rarity -> {
                        Material mat =
                            switch (rarity) {
                              case COMMON -> Material.IRON_INGOT;
                              case RARE -> Material.GOLD_INGOT;
                              case EPIC -> Material.DIAMOND;
                              case LEGENDARY -> Material.NETHERITE_INGOT;
                            };
                        boolean isSelected = rarity == selectedRarity;
                        return ItemStackHelper.builder(mat)
                            .name("&3&l" + rarity.name())
                            .addLore("&7Rarity tier: " + rarity.name())
                            .addLore()
                            .addLore(isSelected ? "&a&l✓ Selected" : "&7( click to select )")
                            .build();
                      })
                  .onSelect(
                      (rarity, p) -> {
                        selectedRarity = rarity;
                        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1.5f);
                      })
                  .returnTo(
                      () ->
                          new ArmorSetCreationMenu(
                              menuData, formatString, selectedClassId, selectedRarity))
                  .open(player);
            });
  }

  private InventoryButton previewButton(GearType gearType) {
    return new InventoryButton()
        .creator(
            player -> {
              String gearName = gearType.name().toLowerCase();
              String previewId = applyFormat(formatString, selectedClassId, gearName);

              ItemStackHelper.Builder builder =
                  ItemStackHelper.builder(gearType.getBaseMaterial())
                      .name("&7Preview: &f" + gearType.getDisplayName())
                      .addLore("&7This item will be created:")
                      .addLore()
                      .addLore("&7ID: &f" + previewId)
                      .addLore("&7CustomStack ID: &f" + previewId)
                      .addLore("&7Type: &f" + gearType.getDisplayName())
                      .addLore("&7Rarity: &f" + selectedRarity.name());

              if (selectedClassId != null) {
                String className =
                    classesManager
                        .getByID(selectedClassId)
                        .map(Classes::getName)
                        .orElse(selectedClassId);
                builder.addLore("&7Class: &f" + className);
              }

              // Check if it already exists
              if (skinRegistry.exists(previewId)) {
                builder.addLore("").addLore("&c&l⚠ Already exists!");
              }

              return builder.build();
            })
        .consumer(event -> {});
  }

  private InventoryButton createButton() {
    return new InventoryButton()
        .creator(
            player -> {
              int existingCount = 0;
              List<String> conflicts = new ArrayList<>();

              for (GearType gearType :
                  List.of(
                      GearType.HELMET, GearType.CHESTPLATE, GearType.LEGGINGS, GearType.BOOTS)) {
                String gearName = gearType.name().toLowerCase();
                String id = applyFormat(formatString, selectedClassId, gearName);
                if (skinRegistry.exists(id)) {
                  existingCount++;
                  conflicts.add(id);
                }
              }

              ItemStackHelper.Builder builder =
                  ItemStackHelper.builder(Material.LIME_DYE)
                      .name("&2&lCreate Armor Set")
                      .addLore("&7Click to create all 4 armor pieces.");

              if (existingCount > 0) {
                builder
                    .addLore()
                    .addLore("&c&lWarning: " + existingCount + " items already exist!")
                    .addLore("&cThey will be skipped:");
                for (String conflict : conflicts) {
                  builder.addLore("&c  - " + conflict);
                }
              }

              builder.addLore("").addLore("&7( click to create )");

              return builder.build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();

              if (selectedClassId == null) {
                player.sendMessage(TextUtil.format("&cPlease select a class first!"));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1f, 0.5f);
                return;
              }

              int created = 0;
              int skipped = 0;

              String className =
                  classesManager
                      .getByID(selectedClassId)
                      .map(Classes::getName)
                      .orElse(selectedClassId);

              for (GearType gearType :
                  List.of(
                      GearType.HELMET, GearType.CHESTPLATE, GearType.LEGGINGS, GearType.BOOTS)) {
                String gearName = gearType.name().toLowerCase();
                String id = applyFormat(formatString, selectedClassId, gearName);
                String displayName = className + " " + gearType.getDisplayName();

                if (skinRegistry.exists(id)) {
                  skipped++;
                  continue;
                }

                Skin skin = new Skin(id, displayName, gearType, id, selectedRarity, selectedClassId);
                skinRegistry.add(skin);
                skinRegistry.update(skin);
                created++;
              }

              player.sendMessage(
                  TextUtil.format(
                      "&aCreated " + created + " armor pieces" + (skipped > 0 ? " (&c" + skipped + " skipped)" : "!")));
              player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.5f);

              GUIManager.getInstance().openGUI(new SkinsListMenu(menuData), player);
            });
  }

  private String applyFormat(String format, String classId, String gearName) {
    if (classId == null) {
      return format;
    }
    return format.replace("{class}", classId).replace("{gear}", gearName);
  }
}
