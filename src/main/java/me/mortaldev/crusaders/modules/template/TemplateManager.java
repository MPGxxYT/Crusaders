package me.mortaldev.crusaders.modules.template;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDManager;
import me.mortaldev.crudapi.loading.AutoRegister;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

@AutoRegister
public class TemplateManager extends CRUDManager<Template> {
  private static class Singleton {
    private static final TemplateManager INSTANCE = new TemplateManager();
  }

  public static TemplateManager getInstance() {
    return Singleton.INSTANCE;
  }

  private TemplateManager() {
    CRUDRegistry.getInstance().register(this);
  }

  @Override
  public Template getNewInstance(String string) {
    return Template.create(string);
  }

  public void preloadTemplates() {
    if (getByID("CTF_premade").isEmpty()) {
      add(createCTFPremadeTemplate());
    }
    if (getByID("KOTH_premade").isEmpty()) {
      Template template = Template.create("KOTH_premade");
      template.setPremade(true);
      add(template); // TODO: Make premade for other modes
    }
    if (getByID("TDM_premade").isEmpty()) {
      Template template = Template.create("TDM_premade");
      template.setPremade(true);
      add(template); // TODO: Make premade for other modes
    }
  }

  private Template createCTFPremadeTemplate() {
    Template ctfPremade = Template.create("CTF_premade");
    Set<String> points =
        new HashSet<>() {
          {
            add("blueSpawn");
            add("redSpawn");
            add("blueFlag");
            add("redFlag");
            add("capturePoint1");
            add("capturePoint2");
            add("ultSpawn");
            add("wallCorner1");
            add("wallCorner2");
            add("lobbySpawn");
          }
        };
    for (String point : points) {
      ctfPremade.addPoint(point);
    }
    ctfPremade.setPremade(true);
    return ctfPremade;
  }

  public Template getPreloadedTemplateByGamemode(Gamemode gamemode) {
    return getSet().stream()
        .filter(
            template ->
                Objects.equals(template.getId(), gamemode.name() + "_premade")
                    && template.getPremade())
        .findFirst()
        .orElse(null);
  }

  public ItemStack getTemplateItemStack(Template template) {
    ItemStackHelper.Builder builder =
        ItemStackHelper.builder(Material.ITEM_FRAME)
            .name("&3" + template.getId())
            .addLore("&fPoints: " + template.getPoints().size())
            .addLore("")
            .addLore("&7( left-click to manage )")
            .addLore("&7( right-click to delete )");
    return builder.build();
  }

  @Override
  public CRUD<Template> getCRUD() {
    return TemplateCRUD.getInstance();
  }

  @Override
  public void log(String string) {
    Main.log(string);
  }
}
