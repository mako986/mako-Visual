package ru.mako.visual.module.impl;

public enum CrosshairStyle {
	CROSS("Крест"),
	DOT("Точка"),
	CROSS_DOT("Крест + точка"),
	DIAGONAL("Косой крест");

	private final String label;

	CrosshairStyle(final String label) {
		this.label = label;
	}

	public String label() {
		return this.label;
	}
}
