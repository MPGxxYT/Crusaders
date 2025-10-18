package me.mortaldev.crusaders.menus.classes;

import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import org.bukkit.Bukkit;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

public class ClassSelectionMenu extends InventoryGUI {

  private final Set<Classes> classes =
      ClassesManager.getInstance()
          .getSet(); // TODO: change to only pick completely working classes.

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 3 * 9, TextUtil.format("Classes"));
  }

  @Override
  public void decorate(Player player) {
    int slot = 10;
    int maxInRow = 7;
    int rows = 1;
    for (Classes aClass : classes) {
      addButton(slot, SelectClassesButton(aClass));
      slot++;
      if (slot >= maxInRow + (rows * 9)) {
        rows++;
        slot += 9;
      }
    }
    super.decorate(player);
  }

  private InventoryButton SelectClassesButton(Classes classes) {
    ItemStack itemStack = ClassesManager.getInstance().getItemStack(classes);
    AtomicBoolean hasClass = new AtomicBoolean(false);
    return new InventoryButton()
        .creator(
            player -> {
              Profile profile =
                  ProfileManager.getInstance()
                      .getByID(player.getUniqueId().toString())
                      .orElse(Profile.create(player.getUniqueId().toString()));
              ProfileManager.getInstance().add(profile);
              hasClass.set(profile.getClassesID().equals(classes.getId()));
              ItemStack stack =
                  ItemStackHelper.builder(itemStack)
                      .removeLastLore(1)
                      .addLore(hasClass.get() ? "&3&lSELECTED" : "&7( click to select )")
                      .addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES)
                      .build();
              if (hasClass.get()) {
                stack.addUnsafeEnchantment(Enchantment.INFINITY, 1);
              }
              return stack;
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              if (hasClass.get()) {
                Main.playDenySound(player);
                return;
              }
              Profile profile =
                  ProfileManager.getInstance()
                      .getByID(player.getUniqueId().toString())
                      .orElse(Profile.create(player.getUniqueId().toString()));
              ProfileManager.getInstance().add(profile);
              profile.setClassesID(classes.getId());
              ProfileManager.getInstance().update(profile);
              player.sendMessage(
                  TextUtil.format(
                      "&fYou have selected the &3&l" + classes.getName() + " &fclass!"));
              GUIManager.getInstance().openGUI(new ClassSelectionMenu(), player);
            });
  }
}
