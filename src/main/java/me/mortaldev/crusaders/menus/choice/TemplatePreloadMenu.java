package me.mortaldev.crusaders.menus.choice;

import java.util.function.Consumer;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplateManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class TemplatePreloadMenu extends InventoryGUI {

  private final Template template;
  private final Consumer<Template> templateConsumer;

  public TemplatePreloadMenu(Template template, Consumer<Template> templateConsumer) {
    this.template = template;
    this.templateConsumer = templateConsumer;
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 3 * 9, TextUtil.format("Preload Template"));
  }

  @Override
  public void decorate(Player player) {
    addButton(10, DefaultButton());
    addButton(12, GamemodeButton(Gamemode.CTF));
    addButton(14, GamemodeButton(Gamemode.KOTH));
    addButton(16, GamemodeButton(Gamemode.TDM));
    super.decorate(player);
  }

  private InventoryButton DefaultButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.OAK_SIGN)
                    .name("&3&lDefault")
                    .addLore("&7( click to select )")
                    .build())
        .consumer(
            event -> {
              templateConsumer.accept(template);
            });
  }

  public ItemStack getGamemodeStack(Gamemode gamemode) {
    return ItemStackHelper.builder(gamemode.getDisplayMaterial())
        .name("&3&l" + gamemode.getDisplayName())
        .addLore("&7( click to select )")
        .build();
  }

  private InventoryButton GamemodeButton(Gamemode gamemode) {
    return new InventoryButton()
        .creator(player -> getGamemodeStack(gamemode))
        .consumer(
            event -> {
              Template preloadedTemplateByGamemode =
                  TemplateManager.getInstance().getPreloadedTemplateByGamemode(gamemode);
              if (preloadedTemplateByGamemode == null) {
                templateConsumer.accept(template);
              } else {
                templateConsumer.accept(preloadedTemplateByGamemode);
              }
            });
  }
}
