package ru.mako.visual.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class BooleanSetting extends Setting<Boolean> {
	public BooleanSetting(final String id, final String name, final boolean defaultValue) {
		super(id, name, defaultValue);
	}

	public void toggle() {
		this.value = !this.value;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(this.value);
	}

	@Override
	public void fromJson(final JsonElement json) {
		if (!json.isJsonPrimitive() || !json.getAsJsonPrimitive().isBoolean()) {
			throw new IllegalArgumentException("expected boolean for setting '" + this.id() + "'");
		}

		this.value = json.getAsBoolean();
	}
}
