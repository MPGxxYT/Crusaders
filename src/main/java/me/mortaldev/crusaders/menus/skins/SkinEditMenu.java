package me.mortaldev.crusaders.menus.skins;

import java.util.Arrays;
import java.util.Collections;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.listeners.ChatPromptListener;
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
import net.kyori.adventure.text.Component;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class SkinEditMenu extends InventoryGUI {

  private final MenuData menuData;
  private final Skin skin;

  public SkinEditMenu(MenuData menuData, Skin skin) {
    this.menuData = menuData;
    this.skin = skin;
    System.out.println("[DEBUG] SkinEditMenu created with skin: " + skin.getId() + ", gearType: " + skin.getGearType() + ", rarity: " + skin.getRarity());
  }

  @Override
  public void decorate(Player player) {
    // Back button
    addButton(0, backButton());

    // ID (read-only)
    addButton(10, idButton());

    // Display name
    addButton(11, displayNameButton());

    // Gear type
    addButton(12, gearTypeButton());

    // CustomStack ID
    addButton(13, customStackIdButton());

    // Rarity
    addButton(14, rarityButton());

    // Class restriction
    addButton(15, classRestrictionButton());

    // Save button
    addButton(16, saveButton());

    super.decorate(player);
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 9 * 3, TextUtil.format("Edit: " + skin.getDisplayName()));
  }

  private InventoryButton backButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ARROW)
                    .name("&c&lBack")
                    .addLore("&7Return to skins list")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new SkinsListMenu(menuData), player);
            });
  }

  private InventoryButton idButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.NAME_TAG)
                    .name("&3&lID (Read-Only)")
                    .addLore("&7The unique identifier for this skin.")
                    .addLore()
                    .addLore("&3Current: &f" + skin.getId())
                    .build())
        .consumer(
            event -> {
              // Read-only, no action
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
                    .addLore("&3Current: &f" + skin.getDisplayName())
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
                          + skin.getDisplayName()
                          + "##ttp:&7Click for original.");
              player.sendMessage(message);
              ChatPromptListener.makeRequest(
                  player,
                  30 * 20L,
                  (string) -> {
                    // Create new skin with updated display name
                    Skin updated =
                        new Skin(
                            skin.getId(),
                            string,
                            skin.getGearType(),
                            skin.getCustomStackId(),
                            skin.getRarity(),
                            skin.getClassId());
                    SkinRegistry.getInstance().update(updated);
                    GUIManager.getInstance().openGUI(new SkinEditMenu(menuData, updated), player);
                  });
            });
  }

  private InventoryButton gearTypeButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(skin.getGearType().getBaseMaterial())
                    .name("&3&lGear Type")
                    .addLore("&7The equipment slot this skin is for.")
                    .addLore()
                    .addLore("&3Current: &f" + skin.getGearType().name())
                    .addLore()
                    .addLore("&7( click to select )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();

              // Open QuickSelectionMenu for gear type
              QuickSelectionMenu.builder(Arrays.asList(GearType.values()))
                  .title("&3Select Gear Type")
                  .toItemStack(
                      gearType ->
                          ItemStackHelper.builder(gearType.getBaseMaterial())
                              .name("&3&l" + gearType.getDisplayName())
                              .addLore("&7" + gearType.name())
                              .build())
                  .onSelect(
                      (gearType, p) -> {
                        // Create updated skin
                        Skin updated =
                            new Skin(
                                skin.getId(),
                                skin.getDisplayName(),
                                gearType,
                                skin.getCustomStackId(),
                                skin.getRarity(),
                                skin.getClassId());
                        SkinRegistry.getInstance().update(updated);

                        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
                      })
                  .returnTo(() -> new SkinEditMenu(menuData, SkinRegistry.getInstance().get(skin.getId())))
                  .open(player);
            });
  }

  private InventoryButton customStackIdButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ENDER_EYE)
                    .name("&3&lCustomStack ID")
                    .addLore("&7The ItemsAdder custom item ID.")
                    .addLore()
                    .addLore("&3Current: &f" + skin.getCustomStackId())
                    .addLore()
                    .addLore("&7( click to change )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              new AnvilGUI.Builder()
                  .plugin(Main.getInstance())
                  .title("CustomStack ID")
                  .itemLeft(
                      ItemStackHelper.builder(Material.ENDER_EYE)
                          .name(skin.getCustomStackId())
                          .build())
                  .onClick(
                      (slot, stateSnapshot) -> {
                        if (slot == 2) {
                          String textEntry = stateSnapshot.getText().trim();
                          Skin updated =
                              new Skin(
                                  skin.getId(),
                                  skin.getDisplayName(),
                                  skin.getGearType(),
                                  textEntry,
                                  skin.getRarity(),
                                  skin.getClassId());
                          SkinRegistry.getInstance().update(updated);
                          GUIManager.getInstance()
                              .openGUI(new SkinEditMenu(menuData, updated), player);
                        }
                        return Collections.emptyList();
                      })
                  .open(player);
            });
  }

  private InventoryButton rarityButton() {
    return new InventoryButton()
        .creator(
            player -> {
              Material mat =
                  switch (skin.getRarity()) {
                    case COMMON -> Material.IRON_INGOT;
                    case RARE -> Material.GOLD_INGOT;
                    case EPIC -> Material.DIAMOND;
                    case LEGENDARY -> Material.NETHERITE_INGOT;
                  };

              return ItemStackHelper.builder(mat)
                  .name("&3&lRarity")
                  .addLore("&7The rarity tier of this skin.")
                  .addLore()
                  .addLore("&3Current: &f" + skin.getRarity().name())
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
                        return ItemStackHelper.builder(mat)
                            .name("&3&l" + rarity.name())
                            .build();
                      })
                  .onSelect(
                      (rarity, p) -> {
                        // Create updated skin
                        Skin updated =
                            new Skin(
                                skin.getId(),
                                skin.getDisplayName(),
                                skin.getGearType(),
                                skin.getCustomStackId(),
                                rarity,
                                skin.getClassId());
                        SkinRegistry.getInstance().update(updated);

                        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
                      })
                  .returnTo(() -> new SkinEditMenu(menuData, SkinRegistry.getInstance().get(skin.getId())))
                  .open(player);
            });
  }

  private InventoryButton classRestrictionButton() {
    return new InventoryButton()
        .creator(
            player -> {
              String classInfo = skin.isUniversal() ? "None (Universal)" : skin.getClassId();

              return ItemStackHelper.builder(Material.LECTERN)
                  .name("&3&lClass Restriction")
                  .addLore("&7Which class can use this skin.")
                  .addLore("&7Set to 'none' for universal skins.")
                  .addLore()
                  .addLore("&3Current: &f" + classInfo)
                  .addLore()
                  .addLore("&e&lLEFT CLICK &7to select class")
                  .addLore("&c&lRIGHT CLICK &7to clear (universal)")
                  .build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();

              // Right click to clear
              if (event.isRightClick()) {
                Skin updated =
                    new Skin(
                        skin.getId(),
                        skin.getDisplayName(),
                        skin.getGearType(),
                        skin.getCustomStackId(),
                        skin.getRarity(),
                        null);
                SkinRegistry.getInstance().update(updated);
                player.sendMessage(TextUtil.format("&aSet to universal (no class restriction)"));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1f);
                GUIManager.getInstance().openGUI(new SkinEditMenu(menuData, updated), player);
                return;
              }

              // Left click to select from existing classes
              QuickSelectionMenu.builder(ClassesManager.getInstance().getSet())
                  .title("&3Select Class")
                  .toItemStack(
                      classes ->
                          ItemStackHelper.builder(classes.getIcon())
                              .name("&3&l" + classes.getName())
                              .addLore("&7ID: &f" + classes.getId())
                              .build())
                  .onSelect(
                      (classes, p) -> {
                        Skin updated =
                            new Skin(
                                skin.getId(),
                                skin.getDisplayName(),
                                skin.getGearType(),
                                skin.getCustomStackId(),
                                skin.getRarity(),
                                classes.getId());
                        SkinRegistry.getInstance().update(updated);

                        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
                      })
                  .returnTo(() -> new SkinEditMenu(menuData, SkinRegistry.getInstance().get(skin.getId())))
                  .open(player);
            });
  }

  private InventoryButton saveButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.EMERALD)
                    .name("&a&lSave")
                    .addLore("&7Save this skin to disk.")
                    .addLore()
                    .addLore("&7( click to save )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              SkinRegistry.getInstance().update(skin);
              player.sendMessage(TextUtil.format("&aSaved skin: &f" + skin.getDisplayName()));
              player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1.5f);
            });
  }
}
