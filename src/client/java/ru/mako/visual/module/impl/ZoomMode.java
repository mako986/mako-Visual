package ru.mako.visual.module.impl;

public enum ZoomMode {
	HOLD("Удержание"),
	TOGGLE("Переключение");

	private final String label;

	ZoomMode(final String label) {
		this.label = label;
	}

	public String label() {
		return this.label;
	}
}
