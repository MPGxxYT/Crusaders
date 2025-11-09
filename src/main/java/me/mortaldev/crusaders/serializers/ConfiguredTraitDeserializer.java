package me.mortaldev.crusaders.serializers;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import java.io.IOException;
import me.mortaldev.crusaders.modules.classes.trait.ConfiguredTrait;

public class ConfiguredTraitDeserializer extends JsonDeserializer<ConfiguredTrait> {

  @Override
  public ConfiguredTrait deserialize(JsonParser parser, DeserializationContext context)
      throws IOException {
    if (parser.currentToken() == JsonToken.VALUE_NULL) {
      return null;
    }

    if (parser.currentToken() != JsonToken.VALUE_STRING) {
      return (ConfiguredTrait)
          context.handleUnexpectedToken(
              ConfiguredTrait.class,
              parser.currentToken(),
              parser,
              "Expected a string to deserialize into a ConfiguredTrait.");
    }

    String type = parser.getText();
    return new ConfiguredTrait(type);
  }
}