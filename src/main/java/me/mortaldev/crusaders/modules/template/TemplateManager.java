package me.mortaldev.crusaders.modules.template;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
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

  private static final String CTF_PREMADE_ID = "CTF_premade";
  private static final String KOTH_PREMADE_ID = "KOTH_premade";
  private static final String TDM_PREMADE_ID = "TDM_premade";

  private static final Set<String> CTF_POINT_IDS =
      new HashSet<>(
          Arrays.asList(
              "blueSpawn",
              "redSpawn",
              "blueFlag",
              "redFlag",
              "capturePoint1",
              "capturePoint2",
              "ultSpawn",
              "wallCorner1",
              "wallCorner2",
              "lobbySpawn"));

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
    if (getByID(CTF_PREMADE_ID).isEmpty()) {
      add(createCTFPremadeTemplate());
    }
    if (getByID(KOTH_PREMADE_ID).isEmpty()) {
      Template template = Template.create(KOTH_PREMADE_ID);
      template.setPremade(true);
      add(template); // TODO: Make premade for other modes
    }
    if (getByID(TDM_PREMADE_ID).isEmpty()) {
      Template template = Template.create(TDM_PREMADE_ID);
      template.setPremade(true);
      add(template); // TODO: Make premade for other modes
    }
  }

  private Template createCTFPremadeTemplate() {
    Template ctfPremade = Template.create(CTF_PREMADE_ID);
    for (String pointId : CTF_POINT_IDS) {
      ctfPremade.addPoint(pointId);
    }
    ctfPremade.setPremade(true);
    return ctfPremade;
  }

  /**
   * Gets the preloaded template for a specific gamemode.
   *
   * @param gamemode The gamemode to get the template for
   * @return An Optional containing the template if found
   */
  public Optional<Template> getPreloadedTemplateByGamemode(Gamemode gamemode) {
    if (gamemode == null) {
      return Optional.empty();
    }
    String templateId = gamemode.name() + "_premade";
    return getByID(templateId).filter(Template::getPremade);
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
