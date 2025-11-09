package me.mortaldev.crusaders.serializers;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import java.io.IOException;
import me.mortaldev.crusaders.modules.classes.trait.ConfiguredTrait;

public class ConfiguredTraitSerializer extends JsonSerializer<ConfiguredTrait> {
  @Override
  public void serialize(
      ConfiguredTrait trait, JsonGenerator jsonGenerator, SerializerProvider serializerProvider)
      throws IOException {
    if (trait == null) {
      jsonGenerator.writeNull();
    } else {
      // Serialize as just the type string
      jsonGenerator.writeString(trait.getType());
    }
  }
}