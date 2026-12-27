package ru.mako.visual.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.function.Function;

public final class EnumSetting<E extends Enum<E>> extends Setting<E> {
	private final E[] constants;
	private final Function<E, String> labeler;

	public EnumSetting(final String id, final String name, final E defaultValue, final Class<E> type, final Function<E, String> labeler) {
		super(id, name, defaultValue);
		this.constants = type.getEnumConstants();
		this.labeler = labeler;
	}

	public String displayValue() {
		return this.labeler.apply(this.value);
	}

	public void cycle(final int direction) {
		int index = this.value.ordinal();
		int next = Math.floorMod(index + direction, this.constants.length);
		this.value = this.constants[next];
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(this.value.name());
	}

	@Override
	public void fromJson(final JsonElement json) {
		if (!json.isJsonPrimitive() || !json.getAsJsonPrimitive().isString()) {
			throw new IllegalArgumentException("expected enum name for setting '" + this.id() + "'");
		}

		String raw = json.getAsString();
		for (E constant : this.constants) {
			if (constant.name().equalsIgnoreCase(raw)) {
				this.value = constant;
				return;
			}
		}

		throw new IllegalArgumentException("unknown value '" + raw + "' for setting '" + this.id() + "'");
	}
}
