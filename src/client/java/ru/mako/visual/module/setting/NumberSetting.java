package ru.mako.visual.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class NumberSetting extends Setting<Double> {
	private final double min;
	private final double max;
	private final double step;
	private final int decimals;

	public NumberSetting(final String id, final String name, final double defaultValue, final double min, final double max, final double step) {
		super(id, name, quantize(defaultValue, min, max, step));
		if (!(min < max) || !(step > 0.0)) {
			throw new IllegalArgumentException("invalid range for setting '" + id + "'");
		}

		this.min = min;
		this.max = max;
		this.step = step;
		this.decimals = decimalsFor(step);
	}

	public double min() {
		return this.min;
	}

	public double max() {
		return this.max;
	}

	public double step() {
		return this.step;
	}

	public double normalized() {
		return (this.value - this.min) / (this.max - this.min);
	}

	public void setNormalized(final double normalized) {
		double clamped = Math.clamp(normalized, 0.0, 1.0);
		this.value = quantize(this.min + clamped * (this.max - this.min), this.min, this.max, this.step);
	}

	public void setValue(final double raw) {
		this.value = quantize(raw, this.min, this.max, this.step);
	}

	public String displayValue() {
		return String.format(java.util.Locale.ROOT, "%." + this.decimals + "f", this.value);
	}

	private static double quantize(final double raw, final double min, final double max, final double step) {
		double clamped = Math.clamp(raw, min, max);
		double steps = Math.round((clamped - min) / step);
		double result = min + steps * step;
		// Remove floating point noise such as 0.30000000000000004.
		result = Math.round(result * 1_000_000.0) / 1_000_000.0;
		return Math.clamp(result, min, max);
	}

	private static int decimalsFor(final double step) {
		if (step >= 1.0) {
			return 0;
		}

		for (int decimals = 1; decimals <= 4; decimals++) {
			double scaled = step * Math.pow(10.0, decimals);
			if (Math.abs(scaled - Math.rint(scaled)) < 1.0e-7) {
				return decimals;
			}
		}

		return 4;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(this.value);
	}

	@Override
	public void fromJson(final JsonElement json) {
		if (!json.isJsonPrimitive() || !json.getAsJsonPrimitive().isNumber()) {
			throw new IllegalArgumentException("expected number for setting '" + this.id() + "'");
		}

		this.setValue(json.getAsDouble());
	}
}
