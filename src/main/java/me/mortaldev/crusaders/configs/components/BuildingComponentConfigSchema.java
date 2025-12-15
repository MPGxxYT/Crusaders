package me.mortaldev.crusaders.configs.components;

import me.mortaldev.config2.ConfigSchema;
import me.mortaldev.config2.GenerateWrapper;
import me.mortaldev.config2.RegisterConfig;
import me.mortaldev.config2.Validator;

import java.util.List;

@RegisterConfig(path = "components/building.yml")
@GenerateWrapper
public class BuildingComponentConfigSchema extends ConfigSchema {

  public BuildingComponentConfigSchema() {
    super("building");

    header(
        """
            ====================================================================
                           Building Component Configuration
            ====================================================================
            Configuration for block placement limits and build restrictions.
            ====================================================================""");

    section("building")
        .header("Block Limits")
        .intValue("blocks-per-player", 10, Validator.min(0), "Number of team blocks given")
        .boolValue("allow-custom-blocks", false, "Can place non-team blocks?")
        .header("Height Restrictions")
        .intValue("max-height", 320, Validator.min(1), "Maximum build height")
        .intValue("min-height", -64, null, "Minimum build height")
        .header("Build Protection")
        .boolValue("protect-team-blocks", false, "Prevent enemies from breaking team blocks")
        .header("Dividing Wall")
        .boolValue("wall-enabled", true, "Spawn dividing wall?")
        .stringList(
            "wall-corners",
            List.of("wallCorner1", "wallCorner2"),
            Validator.notNull(),
            "Template point names")
        .stringValue("wall-material", "GREEN_CONCRETE", Validator.notNull(), "Wall block material");
  }
}
