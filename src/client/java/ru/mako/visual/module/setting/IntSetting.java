package ru.mako.visual.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class IntSetting extends Setting<Integer> {
	private final int min;
	private final int max;
	private final int step;

	public IntSetting(final String id, final String name, final int defaultValue, final int min, final int max, final int step) {
		super(id, name, quantize(defaultValue, min, max, step));
		if (min >= max || step <= 0) {
			throw new IllegalArgumentException("invalid range for setting '" + id + "'");
		}

		this.min = min;
		this.max = max;
		this.step = step;
	}

	public int min() {
		return this.min;
	}

	public int max() {
		return this.max;
	}

	public double normalized() {
		return (double)(this.value - this.min) / (double)(this.max - this.min);
	}

	public void setNormalized(final double normalized) {
		double clamped = Math.clamp(normalized, 0.0, 1.0);
		int raw = (int)Math.round(this.min + clamped * (this.max - this.min));
		this.value = quantize(raw, this.min, this.max, this.step);
	}

	public void setValue(final int raw) {
		this.value = quantize(raw, this.min, this.max, this.step);
	}

	public String displayValue() {
		return Integer.toString(this.value);
	}

	private static int quantize(final int raw, final int min, final int max, final int step) {
		int clamped = Math.clamp(raw, min, max);
		int steps = Math.round((float)(clamped - min) / step);
		return Math.clamp(min + steps * step, min, max);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(this.value);
	}

	@Override
	public void fromJson(final JsonElement json) {
		if (!json.isJsonPrimitive() || !json.getAsJsonPrimitive().isNumber()) {
			throw new IllegalArgumentException("expected integer for setting '" + this.id() + "'");
		}

		this.setValue(json.getAsInt());
	}
}
