package me.mortaldev.crusaders.configs.components;

import me.mortaldev.config2.ConfigSchema;
import me.mortaldev.config2.GenerateWrapper;
import me.mortaldev.config2.RegisterConfig;
import me.mortaldev.config2.Validator;

@RegisterConfig(path = "components/team.yml")
@GenerateWrapper
public class TeamComponentConfigSchema extends ConfigSchema {

  public TeamComponentConfigSchema() {
    super("team");

    header(
        """
            ====================================================================
                             Team Component Configuration
            ====================================================================
            Configuration for team management, colors, materials, and spawn points.
            ====================================================================""");

    section("red")
        .header("Red Team Configuration")
        .stringValue("display-name", "Red", Validator.notNull(), "Team display name")
        .stringValue("color-code", "&c", Validator.notNull(), "Minecraft color code")
        .intListValue(
            "rgb-color",
            java.util.List.of(255, 0, 0),
            Validator.notNull(),
            "RGB color values [R, G, B]")
        .stringValue("block-material", "RED_CONCRETE", Validator.notNull(), "Team block material")
        .stringValue("flag-material", "RED_BANNER", Validator.notNull(), "Team flag material")
        .stringValue("spawn-point", "redSpawn", Validator.notNull(), "Template point name")
        .stringValue("flag-point", "redFlag", Validator.notNull(), "Template point name");

    section("blue")
        .header("Blue Team Configuration")
        .stringValue("display-name", "Blue", Validator.notNull(), "Team display name")
        .stringValue("color-code", "&9", Validator.notNull(), "Minecraft color code")
        .intListValue(
            "rgb-color",
            java.util.List.of(0, 0, 255),
            Validator.notNull(),
            "RGB color values [R, G, B]")
        .stringValue("block-material", "BLUE_CONCRETE", Validator.notNull(), "Team block material")
        .stringValue("flag-material", "BLUE_BANNER", Validator.notNull(), "Team flag material")
        .stringValue("spawn-point", "blueSpawn", Validator.notNull(), "Template point name")
        .stringValue("flag-point", "blueFlag", Validator.notNull(), "Template point name");
  }
}
