package dev.eternal.visuals;

public final class Module {
	public enum Category { HUD, VISUAL, EFFECTS, KOSMETIK, PVP, SMP, SOUNDS, CLIENT }

	public final String id, name, info;
	public final Category category;
	public String[] options;
	public boolean enabled;
	/** HUD-Element ausserhalb der HUD-Kategorie, das man verschieben kann. */
	boolean draggable;
	public int option;
	/** Position als Anteil des freien Platzes (0..1), damit sie bei jeder Auflösung passt. */
	public float x, y;
	/** Zuletzt gezeichnete Grösse, fürs Verschieben im Menü. */
	public int w, h;

	Module(String id, String name, Category category, boolean enabled, String info, String... options) {
		this.id = id;
		this.name = name;
		this.category = category;
		this.enabled = enabled;
		this.info = info;
		this.options = options;
	}

	Module at(float x, float y) {
		this.x = x;
		this.y = y;
		return this;
	}

	public boolean movable() {
		return category == Category.HUD || draggable;
	}

	/** Reine Einstellung ohne An/Aus-Schalter. */
	boolean setting() {
		return category == Category.CLIENT || this == Modules.VOLUME || this == Modules.OPENSOUNDS || this == Modules.EMOTES;
	}

	public String optionName() {
		return options.length == 0 ? "" : options[option];
	}

	public void nextOption(int step) {
		if (options.length > 0) option = Math.floorMod(option + step, options.length);
	}
}
