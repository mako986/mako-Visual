package ru.mako.visual.module;

public enum ModuleCategory {
	VISUALS("Визуалы");

	private final String displayName;

	ModuleCategory(final String displayName) {
		this.displayName = displayName;
	}

	public String displayName() {
		return this.displayName;
	}
}
