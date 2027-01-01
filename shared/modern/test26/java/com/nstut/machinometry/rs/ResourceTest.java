package com.nstut.machinometry.rs;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ResourceTest {
    @Test void allInstrumentsResolveInventoryGeometryRecipesAndDrops() throws IOException {
        String assets = "/assets/" + Dial.MOD + "/";
        String data = "/data/" + Dial.MOD + "/";
        for (var dial : Dial.values()) {
            String id = Dial.MOD + ":" + dial.path();
            var model = json(assets + "items/" + dial.path()).getAsJsonObject("model");
            assertEquals("minecraft:model", model.get("type").getAsString());
            assertEquals(Dial.MOD + ":block/" + dial.path(), model.get("model").getAsString());
            assertTrue(json(assets + "models/block/" + dial.path()).getAsJsonArray("elements").size() >= 7);
            var recipe = json(data + "recipe/" + dial.path());
            assertEquals(id, recipe.getAsJsonObject("result").get("id").getAsString());
            String previous = switch (dial.path()) {
                case "item_disk_depletion" -> "item_disk_exhaustion";
                case "fluid_disk_depletion" -> "fluid_disk_exhaustion";
                case "item_extraction" -> "item_insertion";
                case "fluid_insertion" -> "item_extraction";
                case "fluid_extraction" -> "fluid_insertion";
                default -> null;
            };
            if (previous != null) {
                assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
                var inputs = recipe.getAsJsonArray("ingredients");
                assertEquals(1, inputs.size());
                assertEquals(Dial.MOD + ":" + previous, inputs.get(0).getAsString());
            } else {
                var ingredients = recipe.getAsJsonObject("key");
                assertEquals("refinedstorage:improved_processor", ingredients.get("P").getAsString());
                for (var entry : ingredients.entrySet()) {
                    assertTrue(entry.getValue().isJsonPrimitive(), id);
                }
            }
            var pool = json(data + "loot_table/blocks/" + dial.path()).getAsJsonArray("pools").get(0);
            var drop = pool.getAsJsonObject().getAsJsonArray("entries").get(0);
            assertEquals(id, drop.getAsJsonObject().get("name").getAsString());
        }
    }

    private static JsonObject json(String name) throws IOException {
        try (var stream = ResourceTest.class.getResourceAsStream(name + ".json")) {
            assertNotNull(stream, name);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
