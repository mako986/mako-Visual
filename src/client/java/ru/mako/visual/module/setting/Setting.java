package ru.mako.visual.module.setting;

import com.google.gson.JsonElement;

/**
 * Base class for every module option. New option types only need to implement JSON
 * (de)serialization and can then be rendered by the generic ClickGUI.
 */
public abstract class Setting<T> {
	private final String id;
	private final String name;
	private final T defaultValue;
	protected T value;

	protected Setting(final String id, final String name, final T defaultValue) {
		this.id = id;
		this.name = name;
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	public String id() {
		return this.id;
	}

	public String name() {
		return this.name;
	}

	public T value() {
		return this.value;
	}

	public T defaultValue() {
		return this.defaultValue;
	}

	public void reset() {
		this.value = this.defaultValue;
	}

	public abstract JsonElement toJson();

	public abstract void fromJson(JsonElement json);
}
