package me.mortaldev.crusaders.menus.ultimates;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.ultimates.Ultimate;
import me.mortaldev.crusaders.modules.ultimates.UltimateManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

public class UltimateSelectionMenu extends InventoryGUI {

  private final Set<Ultimate> data = UltimateManager.getInstance().getSet();

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 3 * 9, TextUtil.format("Ultimates"));
  }

  public LinkedHashSet<Ultimate> getSorted() {
    return data.stream()
        .sorted(Comparator.comparing(Ultimate::getId, String.CASE_INSENSITIVE_ORDER))
        .collect(Collectors.toCollection(LinkedHashSet::new));
  }

  @Override
  public void decorate(Player player) {
    int slot = 10;
    int maxInRow = 7;
    int rows = 1;

    for (Ultimate ultimate : getSorted()) {
      addButton(slot, SelectOptionButton(ultimate));
      if (slot >= maxInRow + (rows * 9)) {
        rows++;
        slot += 9;
      }
      slot++;
    }
    super.decorate(player);
  }

  private InventoryButton SelectOptionButton(Ultimate ultimate) {
    ItemStack itemStack = UltimateManager.getInstance().getItemStack(ultimate);
    AtomicBoolean isAlreadySelected = new AtomicBoolean(false);
    ProfileManager profileManager = Main.getInstance().getServices().profiles();
    return new InventoryButton()
        .creator(
            player -> {
              Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());
              isAlreadySelected.set(profile.getUltimateID().equals(ultimate.getId()));
              return ItemStackHelper.builder(itemStack)
                  .removeLastLore(1)
                  .addItemFlags(ItemFlag.values())
                  .setGlowing(isAlreadySelected.get() ? true : null)
                  .addLore(isAlreadySelected.get() ? "&3&l [ SELECTED ]" : "&7 ( click to select )")
                  .build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              if (isAlreadySelected.get()) {
                Main.playDenySound(player);
                return;
              }
              Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());
              profile.setUltimateID(ultimate.getId());
              profileManager.update(profile);
              player.sendMessage(
                  TextUtil.format(
                      "&fYou have selected the &3&l" + ultimate.getName() + " &fUltimate!"));
              GUIManager.getInstance().openGUI(new UltimateSelectionMenu(), player);
            });
  }
}
