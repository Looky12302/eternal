package dev.eternal.visuals;

import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("eternalvisuals.json");
	/** Helligkeit vor Fullbright, damit sie auch nach einem Neustart zurückgesetzt werden kann. */
	public static double originalGamma = 0.5;

	public static void load() {
		if (!Files.exists(FILE)) return;
		try {
			JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
			if (root.has("gamma")) originalGamma = root.get("gamma").getAsDouble();
			if (root.has("offhand")) {
				OffhandGuard.ALLOWED.clear();
				root.getAsJsonArray("offhand").forEach(e -> OffhandGuard.ALLOWED.add(e.getAsString()));
			}
			for (Module m : Modules.ALL) {
				if (!root.has(m.id)) continue;
				JsonObject o = root.getAsJsonObject(m.id);
				m.enabled = o.get("on").getAsBoolean();
				m.option = m.options.length == 0 ? 0 : Math.floorMod(o.get("option").getAsInt(), m.options.length);
				if (o.has("name")) {
					int index = java.util.Arrays.asList(m.options).indexOf(o.get("name").getAsString());
					if (index >= 0) m.option = index;
				}
				m.x = o.get("x").getAsFloat();
				m.y = o.get("y").getAsFloat();
			}
		} catch (Exception e) {
			System.err.println("[EternalVisuals] Config nicht lesbar: " + e);
		}
	}

	public static void save() {
		JsonObject root = new JsonObject();
		root.addProperty("gamma", originalGamma);
		JsonArray offhand = new JsonArray();
		OffhandGuard.ALLOWED.forEach(offhand::add);
		root.add("offhand", offhand);
		for (Module m : Modules.ALL) {
			JsonObject o = new JsonObject();
			o.addProperty("on", m.enabled);
			o.addProperty("option", m.option);
			o.addProperty("name", m.optionName());
			o.addProperty("x", m.x);
			o.addProperty("y", m.y);
			root.add(m.id, o);
		}
		try {
			Files.writeString(FILE, new GsonBuilder().setPrettyPrinting().create().toJson(root));
		} catch (Exception e) {
			System.err.println("[EternalVisuals] Config nicht speicherbar: " + e);
		}
	}
}
