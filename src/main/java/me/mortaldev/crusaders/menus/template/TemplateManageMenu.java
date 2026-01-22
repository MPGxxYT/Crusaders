package me.mortaldev.crusaders.menus.template;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.listeners.TemplatePointPrompt;
import me.mortaldev.crusaders.menus.basicmenu.BasicMenu;
import me.mortaldev.crusaders.menus.basicmenu.EnumFilter;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.basicmenu.OrderOption;
import me.mortaldev.crusaders.menus.factories.ConfirmMenu;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplateManager;
import me.mortaldev.crusaders.modules.template.TemplatePoint;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class TemplateManageMenu extends BasicMenu<TemplatePoint> {

  private final Template template;
  private final MenuData menuData;

  public TemplateManageMenu(MenuData menuData, Template template) {
    super(menuData, template.getPoints());
    this.template = template;
    this.menuData = menuData;
  }

  @Override
  public BasicMenu<TemplatePoint> getNewMenuInstance(
      MenuData menuData, Set<TemplatePoint> dataSet) {
    return new TemplateManageMenu(menuData, template);
  }

  @Override
  public String getInventoryName() {
    return "Edit Points";
  }

  @Override
  public Consumer<InventoryClickEvent> backButton() {
    return event ->
        GUIManager.getInstance()
            .openGUI(new TemplatesMenu(menuData), (Player) event.getWhoClicked());
  }

  @Override
  public boolean hasCreateButton() {
    return true;
  }

  @Override
  public Runnable createNewData(String textEntry, InventoryClickEvent event, MenuData menuData) {
    return () -> {
      TemplatePoint templatePoint = new TemplatePoint(textEntry);
      promptUser(event, templatePoint);
    };
  }

  @Override
  public boolean isDuplicate(String id) {
    return template.getPoints().stream().anyMatch(point -> point.getId().equalsIgnoreCase(id));
  }

  @Override
  public Predicate<TemplatePoint> getSearchPredicate(String searchQuery) {
    return templatePoint -> templatePoint.getId().contains(searchQuery);
  }

  @Override
  public ItemStack getDataButtonDisplayStack(TemplatePoint data, Player player) {
    ItemStackHelper.Builder builder =
        ItemStackHelper.builder(Material.NETHER_STAR)
            .name("&3&l" + data.getId())
            .addLore("&3Location:");
    if (data.getLocation() == null) {
      builder.addLore("&7[unassigned]");
    } else {
      builder
          .addLore(" &fX: &e" + data.getLocation().getX())
          .addLore(" &fY: &e" + data.getLocation().getY())
          .addLore(" &fZ: &e" + data.getLocation().getZ())
          .addLore(" &fPITCH: &e" + data.getLocation().getPitch())
          .addLore(" &fYAW: &e" + data.getLocation().getYaw());
    }
    return builder
        .addLore()
        .addLore("&7( left-click to edit )")
        .addLore("&7( right-click to delete )")
        .build();
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(
      TemplatePoint data, MenuData menuData) {
    return (event) -> {
      Player player = (Player) event.getWhoClicked();
      if (event.getClick().isLeftClick()) {
        promptUser(event, data);
      } else if (event.isRightClick()) {
        ItemStack centerItem =
            ItemStackHelper.builder(getDataButtonDisplayStack(data, player))
                .removeLastLore(2)
                .build();
        ConfirmMenu confirmMenu =
            ConfirmMenu.builder()
                .prompt("Delete Point: " + data.getId())
                .centerItem(centerItem)
                .confirm(
                    (player1) -> {
                      Main.getInstance()
                          .getServices()
                          .require(TemplateManager.class)
                          .update(template);
                      GUIManager.getInstance()
                          .openGUI(new TemplateManageMenu(menuData, template), player);
                    })
                .cancel(
                    (player1 ->
                        GUIManager.getInstance()
                            .openGUI(new TemplateManageMenu(menuData, template), player)))
                .build();
        GUIManager.getInstance().openGUI(confirmMenu, player);
      }
    };
  }

  private void promptUser(InventoryClickEvent event, TemplatePoint data) {
    Player player = (Player) event.getWhoClicked();
    player.sendMessage(TextUtil.format("&3Click a block to set location OR"));
    player.sendMessage(TextUtil.format("&3click anywhere to set to your current location."));
    player.closeInventory();
    TemplatePointPrompt.prompt(
        player,
        (location) -> {
          data.setLocation(location);
          player.sendMessage(
              TextUtil.format(
                  "&7Point &e"
                      + data.getId()
                      + "&7 set to &e"
                      + location.getX()
                      + ", "
                      + location.getY()
                      + ", "
                      + location.getZ()));
          template.addPoint(data);
          Main.getInstance().getServices().require(TemplateManager.class).update(template);
          GUIManager.getInstance().openGUI(new TemplateManageMenu(menuData, template), player);
        });
  }

  @Override
  public List<OrderOption<TemplatePoint>> getOrderOptions() {
    return List.of(
        new OrderOption<>(
            "alphabetical",
            "Alphabetical",
            Comparator.comparing(TemplatePoint::getId, String.CASE_INSENSITIVE_ORDER)));
  }
}
