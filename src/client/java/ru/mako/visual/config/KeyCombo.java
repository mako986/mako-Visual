package ru.mako.visual.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Keyboard combination used to open the mako Visual menu. It is independent of
 * vanilla controls so it can be rebound directly inside the menu with modifiers.
 *
 * <p>Display names are resolved in pure Java on purpose: config loading/saving
 * happens during client initialization before GLFW is ready, and asking
 * InputConstants/GLFW for a key name at that point raises GLFW_NOT_INITIALIZED.</p>
 */
public record KeyCombo(int key, int modifiers) {
	public static final int MODIFIER_SHIFT = 1;
	public static final int MODIFIER_CONTROL = 2;
	public static final int MODIFIER_ALT = 4;
	public static final int MODIFIER_SUPER = 8;
	private static final int MODIFIER_MASK = MODIFIER_SHIFT | MODIFIER_CONTROL | MODIFIER_ALT | MODIFIER_SUPER;

	public static final KeyCombo DEFAULT = new KeyCombo(GLFW.GLFW_KEY_RIGHT_SHIFT, 0);

	public KeyCombo {
		modifiers &= MODIFIER_MASK;
		modifiers &= ~selfModifierMask(key);
	}

	public static int normalizeModifiers(final int key, final int rawModifiers) {
		return rawModifiers & MODIFIER_MASK & ~selfModifierMask(key);
	}

	public static boolean isModifierKey(final int key) {
		return selfModifierMask(key) != 0;
	}

	private static int selfModifierMask(final int key) {
		return switch (key) {
			case GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT -> MODIFIER_SHIFT;
			case GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_RIGHT_CONTROL -> MODIFIER_CONTROL;
			case GLFW.GLFW_KEY_LEFT_ALT, GLFW.GLFW_KEY_RIGHT_ALT -> MODIFIER_ALT;
			case GLFW.GLFW_KEY_LEFT_SUPER, GLFW.GLFW_KEY_RIGHT_SUPER -> MODIFIER_SUPER;
			default -> 0;
		};
	}

	public boolean matches(final KeyEvent event) {
		return event.key() == this.key && normalizeModifiers(event.key(), event.modifiers()) == this.modifiers;
	}

	public boolean matches(final int key, final int rawModifiers) {
		return key == this.key && normalizeModifiers(key, rawModifiers) == this.modifiers;
	}

	public String displayName() {
		List<String> parts = new ArrayList<>(4);
		if ((this.modifiers & MODIFIER_CONTROL) != 0) {
			parts.add("Ctrl");
		}
		if ((this.modifiers & MODIFIER_SHIFT) != 0) {
			parts.add("Shift");
		}
		if ((this.modifiers & MODIFIER_ALT) != 0) {
			parts.add("Alt");
		}
		if ((this.modifiers & MODIFIER_SUPER) != 0) {
			parts.add("Super");
		}

		parts.add(keyName(this.key));
		return String.join(" + ", parts);
	}

	/** Pure-Java GLFW key name lookup (US layout names, no native GLFW call). */
	public static String keyName(final int key) {
		if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) {
			return Character.toString((char)('A' + key - GLFW.GLFW_KEY_A));
		}
		if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) {
			return Character.toString((char)('0' + key - GLFW.GLFW_KEY_0));
		}
		if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25) {
			return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
		}
		if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) {
			return "Num " + (key - GLFW.GLFW_KEY_KP_0);
		}

		return switch (key) {
			case GLFW.GLFW_KEY_SPACE -> "Space";
			case GLFW.GLFW_KEY_APOSTROPHE -> "'";
			case GLFW.GLFW_KEY_COMMA -> ",";
			case GLFW.GLFW_KEY_MINUS -> "-";
			case GLFW.GLFW_KEY_PERIOD -> ".";
			case GLFW.GLFW_KEY_SLASH -> "/";
			case GLFW.GLFW_KEY_SEMICOLON -> ";";
			case GLFW.GLFW_KEY_EQUAL -> "=";
			case GLFW.GLFW_KEY_LEFT_BRACKET -> "[";
			case GLFW.GLFW_KEY_BACKSLASH -> "\\";
			case GLFW.GLFW_KEY_RIGHT_BRACKET -> "]";
			case GLFW.GLFW_KEY_GRAVE_ACCENT -> "`";
			case GLFW.GLFW_KEY_ESCAPE -> "Escape";
			case GLFW.GLFW_KEY_ENTER -> "Enter";
			case GLFW.GLFW_KEY_TAB -> "Tab";
			case GLFW.GLFW_KEY_BACKSPACE -> "Backspace";
			case GLFW.GLFW_KEY_INSERT -> "Insert";
			case GLFW.GLFW_KEY_DELETE -> "Delete";
			case GLFW.GLFW_KEY_RIGHT -> "Right";
			case GLFW.GLFW_KEY_LEFT -> "Left";
			case GLFW.GLFW_KEY_DOWN -> "Down";
			case GLFW.GLFW_KEY_UP -> "Up";
			case GLFW.GLFW_KEY_PAGE_UP -> "Page Up";
			case GLFW.GLFW_KEY_PAGE_DOWN -> "Page Down";
			case GLFW.GLFW_KEY_HOME -> "Home";
			case GLFW.GLFW_KEY_END -> "End";
			case GLFW.GLFW_KEY_CAPS_LOCK -> "Caps Lock";
			case GLFW.GLFW_KEY_SCROLL_LOCK -> "Scroll Lock";
			case GLFW.GLFW_KEY_NUM_LOCK -> "Num Lock";
			case GLFW.GLFW_KEY_PRINT_SCREEN -> "Print Screen";
			case GLFW.GLFW_KEY_PAUSE -> "Pause";
			case GLFW.GLFW_KEY_KP_DECIMAL -> "Num .";
			case GLFW.GLFW_KEY_KP_DIVIDE -> "Num /";
			case GLFW.GLFW_KEY_KP_MULTIPLY -> "Num *";
			case GLFW.GLFW_KEY_KP_SUBTRACT -> "Num -";
			case GLFW.GLFW_KEY_KP_ADD -> "Num +";
			case GLFW.GLFW_KEY_KP_ENTER -> "Num Enter";
			case GLFW.GLFW_KEY_KP_EQUAL -> "Num =";
			case GLFW.GLFW_KEY_LEFT_SHIFT -> "Left Shift";
			case GLFW.GLFW_KEY_LEFT_CONTROL -> "Left Ctrl";
			case GLFW.GLFW_KEY_LEFT_ALT -> "Left Alt";
			case GLFW.GLFW_KEY_LEFT_SUPER -> "Left Super";
			case GLFW.GLFW_KEY_RIGHT_SHIFT -> "Right Shift";
			case GLFW.GLFW_KEY_RIGHT_CONTROL -> "Right Ctrl";
			case GLFW.GLFW_KEY_RIGHT_ALT -> "Right Alt";
			case GLFW.GLFW_KEY_RIGHT_SUPER -> "Right Super";
			case GLFW.GLFW_KEY_MENU -> "Menu";
			default -> "Key " + key;
		};
	}

	public JsonObject toJson() {
		JsonObject object = new JsonObject();
		object.addProperty("key", this.key);
		object.addProperty("modifiers", this.modifiers);
		object.addProperty("display", this.displayName());
		return object;
	}

	public static KeyCombo fromJson(final JsonElement element) {
		if (element == null || !element.isJsonObject()) {
			return DEFAULT;
		}

		JsonObject object = element.getAsJsonObject();
		if (!object.has("key") || !object.get("key").isJsonPrimitive() || !object.get("key").getAsJsonPrimitive().isNumber()) {
			return DEFAULT;
		}

		int key = object.get("key").getAsInt();
		if (key < 0) {
			return DEFAULT;
		}

		int modifiers = 0;
		if (object.has("modifiers") && object.get("modifiers").isJsonPrimitive() && object.get("modifiers").getAsJsonPrimitive().isNumber()) {
			modifiers = object.get("modifiers").getAsInt();
		}

		return new KeyCombo(key, normalizeModifiers(key, modifiers));
	}
}
