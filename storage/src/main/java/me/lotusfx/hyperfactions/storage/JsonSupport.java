package me.lotusfx.hyperfactions.storage;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.lotusfx.hyperfactions.api.model.ClaimFlag;
import me.lotusfx.hyperfactions.api.model.FactionChest;
import me.lotusfx.hyperfactions.api.model.FlagState;
import me.lotusfx.hyperfactions.api.model.StoredItem;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JSON serialization for the small value maps stored in text columns. No Java
 * serialization is used anywhere.
 */
final class JsonSupport {
    private static final Gson GSON = new Gson();

    private JsonSupport() {
    }

    static String writeStringMap(final Map<String, String> values) {
        final JsonObject object = new JsonObject();
        for (final Map.Entry<String, String> entry : values.entrySet()) {
            object.addProperty(entry.getKey(), entry.getValue());
        }
        return GSON.toJson(object);
    }

    static Map<String, String> readStringMap(final String json) throws SQLException {
        final Map<String, String> result = new LinkedHashMap<String, String>();
        final JsonObject object = parseObject(json);
        for (final Map.Entry<String, JsonElement> entry : object.entrySet()) {
            if (!entry.getValue().isJsonNull()) {
                result.put(entry.getKey(), entry.getValue().getAsString());
            }
        }
        return result;
    }

    static String writeClaimFlags(final Map<ClaimFlag, FlagState> flags) {
        final JsonObject object = new JsonObject();
        for (final Map.Entry<ClaimFlag, FlagState> entry : flags.entrySet()) {
            if (entry.getValue() != null && entry.getValue() != FlagState.DEFAULT) {
                object.addProperty(entry.getKey().name(), entry.getValue().name());
            }
        }
        return GSON.toJson(object);
    }

    static Map<ClaimFlag, FlagState> readClaimFlags(final String json) throws SQLException {
        final Map<ClaimFlag, FlagState> result = new LinkedHashMap<ClaimFlag, FlagState>();
        final JsonObject object = parseObject(json);
        for (final Map.Entry<String, JsonElement> entry : object.entrySet()) {
            final ClaimFlag flag = SqlSupport.enumValue(ClaimFlag.class, entry.getKey(), null);
            if (flag != null) {
                result.put(flag, FlagState.parse(entry.getValue().getAsString(), FlagState.DEFAULT));
            }
        }
        return result;
    }

    static String writeObjectives(final Map<Integer, Long> objectives) {
        final JsonObject object = new JsonObject();
        for (final Map.Entry<Integer, Long> entry : objectives.entrySet()) {
            object.addProperty(String.valueOf(entry.getKey()), entry.getValue());
        }
        return GSON.toJson(object);
    }

    static Map<Integer, Long> readObjectives(final String json) throws SQLException {
        final Map<Integer, Long> result = new LinkedHashMap<Integer, Long>();
        final JsonObject object = parseObject(json);
        for (final Map.Entry<String, JsonElement> entry : object.entrySet()) {
            try {
                result.put(Integer.valueOf(entry.getKey()), entry.getValue().getAsLong());
            } catch (final RuntimeException exception) {
                throw new SQLException("invalid quest objective entry: " + entry.getKey(), exception);
            }
        }
        return result;
    }

    static String writeChest(final FactionChest chest) {
        final JsonObject root = new JsonObject();
        root.addProperty("rows", chest.getRows());
        final JsonObject items = new JsonObject();
        for (final Map.Entry<Integer, StoredItem> entry : chest.getItems().entrySet()) {
            items.add(String.valueOf(entry.getKey()), writeItem(entry.getValue()));
        }
        root.add("items", items);
        return GSON.toJson(root);
    }

    static ChestData readChest(final String json, final int fallbackRows) throws SQLException {
        final JsonObject root = parseObject(json);
        int rows = fallbackRows;
        if (root.has("rows") && !root.get("rows").isJsonNull()) {
            rows = root.get("rows").getAsInt();
        }
        final Map<Integer, StoredItem> items = new LinkedHashMap<Integer, StoredItem>();
        if (root.has("items") && root.get("items").isJsonObject()) {
            for (final Map.Entry<String, JsonElement> entry : root.getAsJsonObject("items").entrySet()) {
                try {
                    items.put(Integer.valueOf(entry.getKey()), readItem(entry.getValue().getAsJsonObject()));
                } catch (final RuntimeException exception) {
                    throw new SQLException("invalid chest item at slot " + entry.getKey(), exception);
                }
            }
        }
        return new ChestData(rows, items);
    }

    private static JsonObject writeItem(final StoredItem item) {
        final JsonObject object = new JsonObject();
        object.addProperty("material", item.getMaterial());
        object.addProperty("amount", item.getAmount());
        object.addProperty("displayName", item.getDisplayName());
        final JsonArray lore = new JsonArray();
        for (final String line : item.getLore()) {
            lore.add(line);
        }
        object.add("lore", lore);
        final JsonObject enchantments = new JsonObject();
        for (final Map.Entry<String, Integer> entry : item.getEnchantments().entrySet()) {
            enchantments.addProperty(entry.getKey(), entry.getValue());
        }
        object.add("enchantments", enchantments);
        object.addProperty("damage", item.getDamage());
        if (item.getCustomModelData() == null) {
            object.add("customModelData", JsonNull.INSTANCE);
        } else {
            object.addProperty("customModelData", item.getCustomModelData());
        }
        if (item.getNbtBase64() == null) {
            object.add("nbtBase64", JsonNull.INSTANCE);
        } else {
            object.addProperty("nbtBase64", item.getNbtBase64());
        }
        return object;
    }

    private static StoredItem readItem(final JsonObject object) {
        final StoredItem.Builder builder = StoredItem.builder(requiredString(object, "material"));
        if (object.has("amount")) {
            builder.amount(object.get("amount").getAsInt());
        }
        if (object.has("displayName") && !object.get("displayName").isJsonNull()) {
            builder.displayName(object.get("displayName").getAsString());
        }
        if (object.has("lore") && object.get("lore").isJsonArray()) {
            final List<String> lore = new ArrayList<String>();
            for (final JsonElement line : object.getAsJsonArray("lore")) {
                lore.add(line.getAsString());
            }
            builder.lore(lore);
        }
        if (object.has("enchantments") && object.get("enchantments").isJsonObject()) {
            final Map<String, Integer> enchantments = new LinkedHashMap<String, Integer>();
            for (final Map.Entry<String, JsonElement> entry
                    : object.getAsJsonObject("enchantments").entrySet()) {
                enchantments.put(entry.getKey(), entry.getValue().getAsInt());
            }
            builder.enchantments(enchantments);
        }
        if (object.has("damage")) {
            builder.damage(object.get("damage").getAsInt());
        }
        if (object.has("customModelData") && !object.get("customModelData").isJsonNull()) {
            builder.customModelData(Integer.valueOf(object.get("customModelData").getAsInt()));
        }
        if (object.has("nbtBase64") && !object.get("nbtBase64").isJsonNull()) {
            builder.nbtBase64(object.get("nbtBase64").getAsString());
        }
        return builder.build();
    }

    private static String requiredString(final JsonObject object, final String field) {
        if (!object.has(field) || object.get(field).isJsonNull()) {
            throw new IllegalArgumentException("missing item field: " + field);
        }
        return object.get(field).getAsString();
    }

    private static JsonObject parseObject(final String json) throws SQLException {
        try {
            if (json == null || json.trim().isEmpty()) {
                return new JsonObject();
            }
            final JsonElement element = JsonParser.parseString(json);
            if (!element.isJsonObject()) {
                throw new IllegalArgumentException("expected a JSON object");
            }
            return element.getAsJsonObject();
        } catch (final RuntimeException exception) {
            throw new SQLException("invalid JSON value: " + exception.getMessage(), exception);
        }
    }

    /**
     * Parsed chest payload. Package-private so the JDBC repository can rebuild the model.
     */
    static final class ChestData {
        private final int rows;
        private final Map<Integer, StoredItem> items;

        ChestData(final int rows, final Map<Integer, StoredItem> items) {
            this.rows = rows;
            this.items = items;
        }

        int getRows() {
            return rows;
        }

        Map<Integer, StoredItem> getItems() {
            return items;
        }
    }
}
