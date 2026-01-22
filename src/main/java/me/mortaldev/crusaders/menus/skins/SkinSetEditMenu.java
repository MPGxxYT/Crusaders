package me.mortaldev.crusaders.menus.skins;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.listeners.ChatPromptListener;
import me.mortaldev.crusaders.menus.QuickSelectionMenu;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.modules.skins.Rarity;
import me.mortaldev.crusaders.modules.skins.SkinSet;
import me.mortaldev.crusaders.modules.skins.SkinSetRegistry;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import net.kyori.adventure.text.Component;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class SkinSetEditMenu extends InventoryGUI {

  private final SkinSetRegistry skinSetRegistry;
  private final MenuData menuData;
  private final SkinSet skinSet;

  public SkinSetEditMenu(MenuData menuData, SkinSet skinSet) {
    this.menuData = menuData;
    this.skinSet = skinSet;
    this.skinSetRegistry = Main.getInstance().getServices().require(SkinSetRegistry.class);
  }

  @Override
  public void decorate(Player player) {
    // Back button
    addButton(0, backButton());

    // Row 1: Basic info
    addButton(10, idButton());
    addButton(11, displayNameButton());
    addButton(12, descriptionButton());

    // Row 2: Properties
    addButton(19, classIdButton());
    addButton(20, rarityButton());
    addButton(21, saveButton());

    // Row 3: Armor pieces
    addButton(28, pieceButton(GearType.HELMET));
    addButton(29, pieceButton(GearType.CHESTPLATE));
    addButton(30, pieceButton(GearType.LEGGINGS));
    addButton(31, pieceButton(GearType.BOOTS));

    super.decorate(player);
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(
        null, 9 * 4, TextUtil.format("Edit: " + skinSet.getDisplayName()));
  }

  private InventoryButton backButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ARROW)
                    .name("&c&lBack")
                    .addLore("&7Return to sets list")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new SkinSetsListMenu(menuData), player);
            });
  }

  private InventoryButton idButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.NAME_TAG)
                    .name("&3&lID (Read-Only)")
                    .addLore("&7The unique identifier for this set.")
                    .addLore()
                    .addLore("&3Current: &f" + skinSet.getId())
                    .build())
        .consumer(
            event -> {
              // Read-only
            });
  }

  private InventoryButton displayNameButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.PAPER)
                    .name("&3&lDisplay Name")
                    .addLore("&7The name shown to players.")
                    .addLore()
                    .addLore("&3Current: &f" + skinSet.getDisplayName())
                    .addLore()
                    .addLore("&7( click to change )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              player.closeInventory();
              Component message =
                  TextUtil.format(
                      "&7(Lasts 30s) &3Enter the new display name: ##&7[Original]##sgt:"
                          + skinSet.getDisplayName()
                          + "##ttp:&7Click for original.");
              player.sendMessage(message);
              ChatPromptListener.makeRequest(
                  player,
                  30 * 20L,
                  (string) -> {
                    SkinSet updated =
                        new SkinSet(
                            skinSet.getId(),
                            string,
                            skinSet.getDescription(),
                            skinSet.getClassId(),
                            skinSet.getRarity(),
                            skinSet.getPieces());
                    skinSetRegistry.remove(skinSet);
                    skinSetRegistry.add(updated);
                    skinSetRegistry.update(updated);
                    GUIManager.getInstance()
                        .openGUI(new SkinSetEditMenu(menuData, updated), player);
                  });
            });
  }

  private InventoryButton descriptionButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.BOOK)
                    .name("&3&lDescription")
                    .addLore("&7The description of this set.")
                    .addLore()
                    .addLore(
                        "&3Current: &f"
                            + (skinSet.getDescription().isEmpty()
                                ? "<none>"
                                : skinSet.getDescription()))
                    .addLore()
                    .addLore("&7( click to change )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              player.closeInventory();
              Component message =
                  TextUtil.format(
                      "&7(Lasts 30s) &3Enter the new description: ##&7[Original]##sgt:"
                          + skinSet.getDescription()
                          + "##ttp:&7Click for original.");
              player.sendMessage(message);
              ChatPromptListener.makeRequest(
                  player,
                  30 * 20L,
                  (string) -> {
                    SkinSet updated =
                        new SkinSet(
                            skinSet.getId(),
                            skinSet.getDisplayName(),
                            string,
                            skinSet.getClassId(),
                            skinSet.getRarity(),
                            skinSet.getPieces());
                    skinSetRegistry.remove(skinSet);
                    skinSetRegistry.add(updated);
                    skinSetRegistry.update(updated);
                    GUIManager.getInstance()
                        .openGUI(new SkinSetEditMenu(menuData, updated), player);
                  });
            });
  }

  private InventoryButton classIdButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.LECTERN)
                    .name("&3&lClass ID")
                    .addLore("&7Which class this set belongs to.")
                    .addLore()
                    .addLore("&3Current: &f" + skinSet.getClassId())
                    .addLore()
                    .addLore("&7( click to select )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();

              // Open QuickSelectionMenu for class selection
              QuickSelectionMenu.builder(Main.getInstance().getServices().classesManager().getSet())
                  .title("&3Select Class")
                  .toItemStack(
                      classes ->
                          ItemStackHelper.builder(classes.getIcon())
                              .name("&3&l" + classes.getName())
                              .addLore("&7ID: &f" + classes.getId())
                              .build())
                  .onSelect(
                      (classes, p) -> {
                        SkinSet updated =
                            new SkinSet(
                                skinSet.getId(),
                                skinSet.getDisplayName(),
                                skinSet.getDescription(),
                                classes.getId(),
                                skinSet.getRarity(),
                                skinSet.getPieces());
                        skinSetRegistry.remove(skinSet);
                        skinSetRegistry.add(updated);
                        skinSetRegistry.update(updated);

                        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
                      })
                  .returnTo(
                      () -> new SkinSetEditMenu(menuData, skinSetRegistry.get(skinSet.getId())))
                  .open(player);
            });
  }

  private InventoryButton rarityButton() {
    return new InventoryButton()
        .creator(
            player -> {
              Material mat =
                  switch (skinSet.getRarity()) {
                    case COMMON -> Material.IRON_INGOT;
                    case RARE -> Material.GOLD_INGOT;
                    case EPIC -> Material.DIAMOND;
                    case LEGENDARY -> Material.NETHERITE_INGOT;
                  };

              return ItemStackHelper.builder(mat)
                  .name("&3&lRarity")
                  .addLore("&7The rarity tier of this set.")
                  .addLore()
                  .addLore("&3Current: &f" + skinSet.getRarity().name())
                  .addLore()
                  .addLore("&7( click to select )")
                  .build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();

              // Open QuickSelectionMenu for rarity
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
                        return ItemStackHelper.builder(mat).name("&3&l" + rarity.name()).build();
                      })
                  .onSelect(
                      (rarity, p) -> {
                        SkinSet updated =
                            new SkinSet(
                                skinSet.getId(),
                                skinSet.getDisplayName(),
                                skinSet.getDescription(),
                                skinSet.getClassId(),
                                rarity,
                                skinSet.getPieces());
                        skinSetRegistry.remove(skinSet);
                        skinSetRegistry.add(updated);
                        skinSetRegistry.update(updated);

                        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
                      })
                  .returnTo(
                      () -> new SkinSetEditMenu(menuData, skinSetRegistry.get(skinSet.getId())))
                  .open(player);
            });
  }

  private InventoryButton pieceButton(GearType gearType) {
    return new InventoryButton()
        .creator(
            player -> {
              String currentSkinId = skinSet.getSkinId(gearType);
              String status = currentSkinId != null ? currentSkinId : "<not set>";

              return ItemStackHelper.builder(gearType.getBaseMaterial())
                  .name("&3&l" + gearType.getDisplayName())
                  .addLore("&7The skin ID for this armor piece.")
                  .addLore()
                  .addLore("&3Current: &f" + status)
                  .addLore()
                  .addLore("&e&lLEFT CLICK &7to select skin")
                  .addLore("&c&lRIGHT CLICK &7to clear")
                  .build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();

              // Right click to clear
              if (event.isRightClick()) {
                Map<GearType, String> newPieces = new HashMap<>(skinSet.getPieces());
                newPieces.remove(gearType);

                SkinSet updated =
                    new SkinSet(
                        skinSet.getId(),
                        skinSet.getDisplayName(),
                        skinSet.getDescription(),
                        skinSet.getClassId(),
                        skinSet.getRarity(),
                        newPieces);
                skinSetRegistry.remove(skinSet);
                skinSetRegistry.add(updated);
                skinSetRegistry.update(updated);

                player.sendMessage(TextUtil.format("&aCleared " + gearType.getDisplayName()));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1f);
                GUIManager.getInstance().openGUI(new SkinSetEditMenu(menuData, updated), player);
                return;
              }

              // Left click to select from skin list
              GUIManager.getInstance()
                  .openGUI(new SkinSetPieceSelectionMenu(menuData, skinSet, gearType), player);
            });
  }

  private InventoryButton saveButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.EMERALD)
                    .name("&a&lSave")
                    .addLore("&7Save this set to disk.")
                    .addLore()
                    .addLore("&7( click to save )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              skinSetRegistry.update(skinSet);
              player.sendMessage(TextUtil.format("&aSaved set: &f" + skinSet.getDisplayName()));
              player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1.5f);
            });
  }
}
