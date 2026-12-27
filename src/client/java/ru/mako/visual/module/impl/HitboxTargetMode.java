package ru.mako.visual.module.impl;

/** Which entities receive a custom mako Visual hitbox. */
public enum HitboxTargetMode {
	ALL("Все"),
	PLAYERS("Только игроки"),
	ENEMIES("Только враги");

	private final String label;

	HitboxTargetMode(final String label) {
		this.label = label;
	}

	public String label() {
		return this.label;
	}
}
