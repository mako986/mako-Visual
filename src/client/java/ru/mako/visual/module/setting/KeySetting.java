package ru.mako.visual.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import ru.mako.visual.config.KeyCombo;

/**
 * Keyboard combination stored with the same JSON layout as the menu open key.
 * Used for module hotkeys such as Zoom.
 */
public final class KeySetting extends Setting<KeyCombo> {
	public KeySetting(final String id, final String name, final KeyCombo defaultValue) {
		super(id, name, defaultValue == null ? KeyCombo.DEFAULT : defaultValue);
	}

	public void setValue(final KeyCombo combo) {
		if (combo != null) {
			this.value = combo;
		}
	}

	public String displayValue() {
		return this.value.displayName();
	}

	@Override
	public JsonElement toJson() {
		return this.value.toJson();
	}

	@Override
	public void fromJson(final JsonElement json) {
		if (!json.isJsonObject()) {
			throw new IllegalArgumentException("expected key combo object for setting '" + this.id() + "'");
		}

		JsonObject object = json.getAsJsonObject();
		if (!object.has("key") || !object.get("key").isJsonPrimitive() || !object.get("key").getAsJsonPrimitive().isNumber()) {
			throw new IllegalArgumentException("expected numeric key for setting '" + this.id() + "'");
		}

		if (object.get("key").getAsInt() < 0) {
			throw new IllegalArgumentException("negative key for setting '" + this.id() + "'");
		}

		this.value = KeyCombo.fromJson(object);
	}
}
