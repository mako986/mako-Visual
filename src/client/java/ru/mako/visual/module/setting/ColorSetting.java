package ru.mako.visual.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import net.minecraft.util.ARGB;

/**
 * RGB colour stored as 0xRRGGBB. Transparency is configured separately where needed.
 */
public final class ColorSetting extends Setting<Integer> {
	public ColorSetting(final String id, final String name, final int defaultRgb) {
		super(id, name, defaultRgb & 0xFFFFFF);
	}

	public int red() {
		return ARGB.red(this.value);
	}

	public int green() {
		return ARGB.green(this.value);
	}

	public int blue() {
		return ARGB.blue(this.value);
	}

	public void setChannel(final int channel, final int channelValue) {
		int clamped = Math.clamp(channelValue, 0, 255);
		int r = this.red();
		int g = this.green();
		int b = this.blue();
		switch (channel) {
			case 0 -> r = clamped;
			case 1 -> g = clamped;
			case 2 -> b = clamped;
			default -> throw new IllegalArgumentException("Unknown colour channel: " + channel);
		}
		this.value = ARGB.color(r, g, b);
	}

	public int channel(final int channel) {
		return switch (channel) {
			case 0 -> this.red();
			case 1 -> this.green();
			case 2 -> this.blue();
			default -> throw new IllegalArgumentException("Unknown colour channel: " + channel);
		};
	}

	public String hex() {
		return String.format(java.util.Locale.ROOT, "#%06X", this.value);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(this.hex());
	}

	@Override
	public void fromJson(final JsonElement json) {
		if (!json.isJsonPrimitive()) {
			throw new IllegalArgumentException("expected colour for setting '" + this.id() + "'");
		}

		JsonPrimitive primitive = json.getAsJsonPrimitive();
		if (primitive.isNumber()) {
			this.value = primitive.getAsInt() & 0xFFFFFF;
			return;
		}

		String raw = primitive.getAsString().trim();
		if (raw.startsWith("#")) {
			raw = raw.substring(1);
		} else if (raw.startsWith("0x") || raw.startsWith("0X")) {
			raw = raw.substring(2);
		}

		if (raw.length() != 6) {
			throw new IllegalArgumentException("invalid colour '" + primitive.getAsString() + "' for setting '" + this.id() + "'");
		}

		this.value = Integer.parseInt(raw, 16) & 0xFFFFFF;
	}
}
