package dev.eternal.visuals;

import java.util.ArrayList;
import java.util.List;

import dev.eternal.visuals.Module.Category;

public final class Modules {
	public static final List<Module> ALL = new ArrayList<>();

	public static final Module WATERMARK = hud("watermark", "Watermark", true, "Logo oben links").at(0f, 0f);
	public static final Module FPS = hud("fps", "FPS", true, "FPS und Frametime").at(0f, 0.06f);
	public static final Module COORDS = hud("coords", "Koordinaten", true, "Position und Blickrichtung").at(0f, 0.11f);
	public static final Module PING = hud("ping", "Ping", false, "Latenz zum Server").at(0f, 0.16f);
	public static final Module CPS = hud("cps", "CPS", true, "Klicks pro Sekunde (links | rechts)").at(0f, 0.21f);
	public static final Module SPEED = hud("speed", "Speed", false, "Blöcke pro Sekunde").at(0f, 0.26f);
	public static final Module CLOCK = hud("clock", "Uhrzeit", false, "Echte Uhrzeit").at(0f, 0.31f);
	public static final Module KEYS = hud("keystrokes", "Keystrokes", true, "WASD, Leertaste, Maus").at(0.01f, 0.72f);
	public static final Module ARMOR = hud("armor", "Armor HUD", true, "Rüstung mit Haltbarkeit").at(0.72f, 0.93f);
	public static final Module POTIONS = hud("potions", "Potion HUD", true, "Aktive Effekte").at(1f, 0.55f);
	public static final Module LIST = hud("modulelist", "Modulliste", true, "Aktive Visuals oben rechts").at(1f, 0f);

	public static final Module ZOOM = add("zoom", "Zoom", true, "Taste C halten, Mausrad ändert die Stärke", "3x", "4x", "6x");
	public static final Module FULLBRIGHT = add("fullbright", "Fullbright", false, "Alles hell");
	public static final Module NOHURTCAM = add("nohurtcam", "No Hurt Cam", true, "Kein Wackeln bei Schaden");
	public static final Module LOWFIRE = add("lowfire", "Low Fire", true, "Feuer tiefer im Bild", "Mittel", "Tief");
	public static final Module CROSSHAIR = add("crosshair", "Crosshair", false, "Eigenes Fadenkreuz", "Plus", "Punkt", "Kreuz+Punkt");
	public static final Module TIME = add("time", "Time Changer", false, "Tageszeit nur für dich", "Mittag", "Abend", "Nacht", "Morgen");

	public static final Module LOWSHIELD = add("lowshield", "Low Shield", true, "Schild tiefer im Bild", "Mittel", "Tief");
	public static final Module SMALLITEMS = add("smallitems", "Small Items", true, "Kleinere Items in der Hand", "Klein", "Winzig");
	public static final Module SKY = effect("skylightning", "Himmelsblitze", "Blitze am Himmel in deiner Menüfarbe", "Normal", "Oft", "Selten");

	public static final Module HAT = effect("chinahat", "China Hat", "Sichtbar in der Aussenansicht (F5)", "Klein", "Gross");
	public static final Module JUMP = effect("jumpwave", "Jump Shockwave", "Ring beim Abspringen");
	public static final Module LIGHTNING = effect("lightning", "Blitze", "Blitz am Gegner, nur für dich sichtbar", "Kill", "Treffer");
	public static final Module SPARKS = effect("sparks", "Funken", "Funken in der Luft", "Wenig", "Mittel", "Viel");

	public static final Module THEME = client("theme", "Farbe", "Rechtsklick wechselt die Farbe", "Violett", "Cyan", "Rot", "Grün", "Rainbow", "Weiß", "Schwarz", "Pink", "Orange", "Gelb", "Blau");

	public static final Module CRYSTAL = register(new Module("crystal", "Crystal Optimizer", Category.PVP, false,
			"Geschlagene Crystals verschwinden sofort. Serverregeln prüfen!"));

	public static final Module ANCHOR = register(new Module("anchor", "Anchor Optimizer", Category.PVP, false,
			"Gezündete Anchor verschwinden sofort. Serverregeln prüfen!"));

	public static final Module COUNTER = widget("counter", "PvP Counter", "Totems, Crystals, Perlen und mehr", 0.22f, 0.93f);
	public static final Module TARGET = widget("targethud", "Target HUD", "Leben und Abstand, grün in Spear-Reichweite", 0.5f, 0.68f);
	public static final Module MACE = widget("mace", "Mace Helper", "Smash-Bonus beim Fallen (ohne Verzauberungen)", 0.5f, 0.6f);
	public static final Module COOLDOWN = register(new Module("cooldown", "Cooldown-Balken", Category.PVP, true,
			"Angriffs-Cooldown unter dem Fadenkreuz"));

	public static final Module BLOCKHL = add("blockhighlight", "Block Highlight", true, "Anvisierter Block in deiner Farbe");
	public static final Module HITPARTICLES = effect("hitparticles", "Hit Partikel", "Funken beim Treffer");
	public static final Module TARGETRING = effect("targetring", "Target Ring", "Ring um den zuletzt geschlagenen Gegner");
	public static final Module TRAIL = effect("trail", "Trail", "Spur hinter dir, sichtbar mit F5");

	public static final Module AUTOMINE = register(new Module("automine", "Auto-Abbauer", Category.SMP, false,
			"K: an/aus, N: Fläche. Im Einzelspieler läuft er mit Fläche allein",
			"Einzelspieler", "Auch Server"));
	public static final Module MYSKIN = cosmetic("myskin", "Skin", "Eigener Skin, nur für dich sichtbar. Rechtsklick wechselt",
			"Glow Weiß", "Glow Risse", "Glow Nebel", "Glow Farbe", "Void", "Frost", "Schatten", "Dämon", "Galaxie", "Gentleman");
	public static final Module MYCAPE = cosmetic("mycape", "Cape", "Eigenes Cape, nur für dich sichtbar. Rechtsklick wechselt",
			"Nebula", "Flamme", "Eis", "Eternal", "Mond");
	public static final Module EMOTES = cosmetic("emotes", "Emotes", "Emote-Auswahl öffnen (Taste J)");
	public static final Module HEADLESS = cosmetic("headless", "Headless", "Kein Kopf, wie bei Roblox. Nur für dich sichtbar",
			"Leer", "Flamme");
	public static final Module BONELEG = cosmetic("boneleg", "Knochenbein", "Ein Bein wird zum Block-Gerippe (3. Person)",
			"Rechts", "Links");
	public static final Module HELM = cosmetic("winghelm", "Flügelhelm", "Stirnreif mit Flügeln am Kopf (3. Person)",
			"Gold", "Silber", "Schwarz");
	public static final Module BODYGLOW = cosmetic("bodyglow", "Leuchtkörper", "Dein Körper leuchtet (nur 3. Person)");
	public static final Module HORNS = cosmetic("horns", "Dornenhörner", "Gebogene Hörner mit leuchtenden Spitzen (nur 3. Person)",
			"Menüfarbe", "Weiß", "Rot");
	public static final Module SPIRAL = cosmetic("spiraltrail", "Spiral-Trail", "Doppelte Lichtspirale hinter dir beim Laufen");
	public static final Module COMETS = cosmetic("comets", "Kometen", "Drei Kometen kreisen um deinen Kopf (nur 3. Person)");

	public static final Module SKYCOLOR = register(new Module("customsky", "Custom Sky", Category.VISUAL, false,
			"Eigene Himmelsfarbe mit Sternen", "Lila", "Pink", "Nacht", "Blutrot", "Menüfarbe",
			"Galaxie", "Nebula", "Sonnenuntergang", "Aurora Nacht", "Deep Space", "Schleier"));
	public static final Module FOG = register(new Module("customfog", "Nebel", Category.VISUAL, false,
			"Echter Nebel in deiner Menüfarbe", "Leicht", "Mittel", "Dicht", "Sehr dicht", "Extrem"));
	public static final Module BLIND = register(new Module("blindfog", "Blindheits-Nebel", Category.VISUAL, false,
			"Wie Blindheit, aber weich und in deiner Farbe", "Mittel", "Weit", "Eng"));
	public static final Module FOGHIGH = register(new Module("foghigh", "Nebel Oben", Category.VISUAL, false,
			"An: Nebel hängt oben in der Luft. Aus: Nebel liegt am Boden"));
	public static final Module FOGSKY = register(new Module("fogsky", "Himmel im Nebel", Category.VISUAL, true,
			"Der Himmel bleibt über dem Nebel sichtbar"));
	public static final Module KILLFX = effect("killfx", "Kill Effekt", "Wenn dein Gegner stirbt", "Mega-Blitz", "Lichtturm", "Spirale", "Ringe", "Zufall");

	public static final Module OFFGUARD = register(new Module("offhandguard", "Offhand Guard", Category.PVP, false,
			"Nur erlaubte Items in die Offhand. Rechtsklick: auswählen"));
	public static final Module POPS = widget("totempops", "Totem Pops", "Zählt Totem Pops der Gegner", 1f, 0.75f);
	public static final Module COMBO = widget("combo", "Combo", "Deine Treffer in Folge und der Abstand", 0.5f, 0.8f);
	public static final Module ARMORWARN = register(new Module("armorwarn", "Armor Warnung", Category.PVP, true,
			"Warnt, wenn ein Rüstungsteil fast kaputt ist"));
	public static final Module LOWHP = register(new Module("lowhp", "Low HP Warnung", Category.PVP, true,
			"Roter Rand bei 4 Herzen oder weniger"));
	public static final Module HITMARKER = register(new Module("hitmarker", "Hit Marker", Category.PVP, true,
			"Kurzes X am Fadenkreuz beim Schlag"));

	public static final Module HALO = effect("halo", "Heiligenschein", "Sichtbar mit F5");
	public static final Module WINGS = effect("wings", "Flügel", "Federflügel, sichtbar mit F5", "Engel", "Dämon", "Neon");
	public static final Module AURA = effect("aura", "Aura", "Leuchtender Kreis unter dir");
	public static final Module AURORA = effect("aurora", "Polarlicht", "Lichtbänder am Himmel in deiner Farbe");
	public static final Module STARS = effect("shootingstars", "Sternschnuppen", "Sternschnuppen am Himmel");
	public static final Module TOTEMWARN = register(new Module("totemwarn", "Totem Warnung", Category.PVP, true,
			"Warnt, wenn du ein Totem hast, aber keins in der Offhand"));

	public static final Module DEATH = smp("deathpoint", "Todespunkt", "Zeigt, wo du gestorben bist", 0.5f, 0.02f);
	public static final Module WAYPOINT = smp("waypoint", "Wegpunkt", "Taste B setzt oder löscht deinen Wegpunkt", 0.5f, 0.08f);
	public static final Module NETHER = smp("netherrechner", "Nether Rechner", "Passende Koordinaten in der anderen Welt", 0f, 0.36f);
	public static final Module TOOLWARN = register(new Module("toolwarn", "Werkzeug Warnung", Category.SMP, true,
			"Warnt, wenn dein Werkzeug fast kaputt ist"));

	public static final Module SHIELDINFO = register(new Module("shieldinfo", "Schild Anzeige", Category.PVP, true,
			"Zeigt, wenn dein Gegner gerade blockt"));
	public static final Module ENEMYGEAR = widget("enemygear", "Gegner Items", "Was dein Gegner trägt und in den Händen hält", 0.5f, 0.55f);
	public static final Module ITEMCD = widget("itemcooldowns", "Item Cooldowns", "Restzeit für Perle, Wind Charge und Schild", 0.66f, 0.8f);
	public static final Module ELYTRA = widget("elytra", "Elytra Anzeige", "Haltbarkeit deiner Elytra", 0f, 0.42f);

	public static final Module HEARTS = register(new Module("hearts", "Herzen Anzeige", Category.PVP, true,
			"Herzen über den Köpfen, nur bei Sichtkontakt. Serverregeln prüfen!", "Spieler", "Alle"));
	public static final Module ATMOSPHERE = effect("atmosphere", "Atmosphäre", "Partikel in der Welt", "Schnee", "Blüten", "Glühwürmchen",
			"Herbstlaub", "Glut", "Seifenblasen");
	public static final Module SKYRING = effect("skyring", "Himmelsring", "Drehender Ring am Himmel in deiner Farbe");
	public static final Module ORBIT = effect("orbit", "Splitter", "Kreisende Kristallsplitter, sichtbar mit F5");

	public static final Module POPSOUND = sound("popsound", "Pop Sound", "Wenn ein anderer Spieler ein Totem verbraucht");
	public static final Module OWNPOPSOUND = sound("ownpopsound", "Eigener Pop", "Wenn du selbst ein Totem verbrauchst");
	public static final Module KILLSOUND = sound("killsound", "Kill Sound", "Wenn dein Gegner stirbt");
	public static final Module HITSOUND = sound("hitsound", "Hit Sound", "Bei jedem Schlag");
	public static final Module[] SOUND_MODULES = {POPSOUND, OWNPOPSOUND, KILLSOUND, HITSOUND};
	public static final Module VOLUME = register(new Module("soundvolume", "Lautstärke", Category.SOUNDS, true,
			"Lautstärke der eigenen Sounds", "100%", "75%", "50%", "25%"));
	public static final Module OPENSOUNDS = register(new Module("opensounds", "Sound Ordner", Category.SOUNDS, true,
			"Öffnet den Ordner für deine WAV- und OGG-Dateien"));
	public static final Module BLUR = client("blur", "Menü Blur", "Milchglas hinter dem Menü", "An", "Aus");

	public static final Module CRIT = register(new Module("crit", "Crit Anzeige", Category.PVP, true,
			"Zeigt, wenn dein nächster Schlag ein Crit wäre"));
	public static final Module KD = widget("kd", "K/D Zähler", "Kills und Tode seit dem Beitreten", 0f, 0.48f);

	public static final Module HUDSTYLE = client("hudstyle", "HUD Stil", "Hintergrund der HUD-Elemente", "Glas", "Dunkel", "Kräftig", "Ohne", "Neon", "Galaxie", "Verlauf", "Rahmen");
	public static final Module HUDCORNERS = client("hudcorners", "HUD Ecken", "Form der HUD-Elemente", "Rund", "Eckig");
	public static final Module HUDEDGE = client("hudedge", "HUD Rand", "Farbiger Strich links", "Farbe", "Weiß", "Ohne", "Oben", "Unten");
	public static final Module TITLE = client("titlescreen", "Startbildschirm", "Eigenes Hauptmenü", "An", "Aus");
	public static final Module HUDTEXT = client("hudtext", "HUD Schrift", "Schriftfarbe im HUD", "Weiß", "Farbe", "Regenbogen");
	public static final Module RAINBOW = client("rainbowspeed", "Rainbow Tempo", "Wie schnell Rainbow wechselt", "Normal", "Schnell", "Langsam");
	public static final Module ANIMATIONS = client("animations", "Animationen", "Bewegungen im Menü", "An", "Aus");
	public static final Module DIM = client("menudim", "Abdunkeln", "Wie dunkel das Spiel hinter dem Menü wird", "Leicht", "Stark", "Aus");
	public static final Module FPSMODE = client("fpsmode", "FPS Modus", "Schaltet alle aufwendigen Effekte aus");

	public static final Module VIGNETTE = add("vignette", "Vignette", false, "Farbiger Bildrand", "Leicht", "Mittel", "Stark");
	public static final Module BARS = add("cinebars", "Kinobalken", false, "Schwarze Balken oben und unten", "Schmal", "Breit");
	public static final Module SPEEDLINES = add("speedlines", "Speed Lines", true, "Streifen am Rand bei hohem Tempo");
	public static final Module HANDPOS = add("handpos", "Hand Position", false, "Wo die Items im Bild liegen", "Tiefer", "Weiter weg", "Zur Mitte");
	public static final Module FOOTSTEPS = effect("footsteps", "Fußspuren", "Leuchtende Spuren hinter dir");
	public static final Module LANDRING = effect("landring", "Landering", "Ring, wenn du nach einem Sprung landest");

	public static final Module BLADES = add("blades", "Messer Skins", false, "Messer statt Schwert, lädt nach dem Schließen kurz neu",
			"Butterfly Galaxie", "Butterfly Fade", "Butterfly Chrom", "Karambit Galaxie", "Karambit Tiger", "Bajonett Gold");
	public static final Module TRICKS = add("knifetricks", "Messer Tricks", true, "Zieh-Animation und Taste V, nur mit Messer Skins",
			"Zufall", "Drehen", "Werfen", "Ansehen");
	public static final Module FREELOOK = add("freelook", "Free Look", true, "Linke Alt-Taste halten. Serverregeln prüfen");
	public static final Module FREECAM = add("freecam", "Free Cam", true, "Taste F6, fliegt nur im Freien, nur im Einzelspieler");
	public static final Module SHIELDOPT = register(new Module("shieldoptimizer", "Shield Optimizer", Category.PVP, true,
			"Zeigt, ab wann dein Schild wirklich blockt und wann er aus ist"));
	public static final Module SPRINT = register(new Module("sprintmarker", "Sprint Marker", Category.PVP, false,
			"Zeichen am Fadenkreuz, solange du sprintest"));
	public static final Module SKYDETAIL = client("skydetail", "Himmel Details", "Weniger Details bringen mehr FPS", "Mittel", "Hoch", "Niedrig");
	public static final Module MENUSTARS = client("menustars", "Menü Sterne", "Sternenhimmel hinter dem Menü", "An", "Aus");
	public static final Module ZOOMSMOOTH = client("zoomsmooth", "Zoom Weich", "Weiche Kamera beim Zoomen", "An", "Aus");

	public static int hudBackground() {
		return switch (HUDSTYLE.option) {
			case 1 -> 0x90101018;
			case 2 -> 0xD0080810;
			case 3 -> 0;
			case 4 -> 0xB0050510;
			case 5 -> 0xD0140A30;
			case 6 -> 0xA0101018;
			case 7 -> 0x40000000;
			default -> 0x60202436;
		};
	}

	public static int hudText() {
		if (HUDTEXT.option == 2) {
			return 0xFF000000 | java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 5000) / 5000f, 0.45f, 1f);
		}
		return HUDTEXT.option == 0 ? 0xFFFFFFFF : uiAccent();
	}

	/** FPS Modus: alles Aufwendige auf einen Klick aus. */
	static void applyFpsMode() {
		for (Module m : new Module[] {SPARKS, ATMOSPHERE, SKYRING, AURORA, STARS, TRAIL, SKY, AURA, ORBIT, WINGS,
				FOOTSTEPS, SPEEDLINES, VIGNETTE, SKELETON, SHADOW, GHOSTS, BLOOM}) {
			m.enabled = false;
		}
		BLUR.option = 1;
		SKYDETAIL.option = 2;
		MENUSTARS.option = 1;
	}

	public static final Module SKELETON = effect("skeleton", "Leuchtskelett", "Strichmännchen über dem Skin, nur bei Sichtkontakt", "Alle Spieler", "Nur ich");
	public static final Module SHADOW = effect("sunshadow", "Sonnenschatten", "Schatten in Menschenform, auf ebenem Boden");
	public static final Module GHOSTS = effect("targetghosts", "Ziel Geister", "Lichtgeister um deinen Gegner");
	public static final Module BLOOM = effect("bloom", "Glühen", "Leuchtschein um Funken, Blitze und Ringe");
	public static final Module NOSHADE = add("noshade", "No Shading", false, "Alle Blockseiten gleich hell");

	public static final Module SWING = add("swingspeed", "Swing Speed", false, "Tempo deiner Schlag-Animation", "Langsam", "Sehr langsam", "Schnell");

	public static final Module MOUSE = hud("mouse", "Maus Anzeige", true, "Mausbewegung und Maustasten").at(0.14f, 0.74f);
	public static final Module COMPASSBAR = hud("compassbar", "Kompass", true, "Himmelsrichtungen oben im Bild").at(0.5f, 0.15f);
	public static final Module HELD = hud("helditem", "Item Anzeige", true, "Anzahl oder Haltbarkeit in der Hand").at(0.66f, 0.93f);
	public static final Module BIOME = hud("biome", "Biom", false, "Aktuelles Biom").at(0f, 0.54f);
	public static final Module DAY = hud("day", "Tag und Zeit", false, "Minecraft-Tag und Uhrzeit").at(0f, 0.59f);
	public static final Module RAM = hud("ram", "RAM", false, "Belegter Arbeitsspeicher").at(0f, 0.64f);
	public static final Module SERVER = hud("server", "Server", false, "Adresse des Servers").at(0.75f, 0f);
	public static final Module PLAYTIME = hud("playtime", "Spielzeit", false, "Zeit seit dem Start").at(0.75f, 0.06f);
	public static final Module SATURATION = hud("saturation", "Sättigung", false, "Versteckter Sättigungswert").at(0f, 0.69f);

	private static Module sound(String id, String name, String info) {
		return register(new Module(id, name, Category.SOUNDS, false, info, "Huhn", "Alarm", "Glocke", "Laser", "Retro", "Bass"));
	}

	private static Module smp(String id, String name, String info, float x, float y) {
		Module m = register(new Module(id, name, Category.SMP, true, info)).at(x, y);
		m.draggable = true;
		return m;
	}

	private static Module widget(String id, String name, String info, float x, float y) {
		Module m = register(new Module(id, name, Category.PVP, true, info)).at(x, y);
		m.draggable = true;
		return m;
	}

	private static Module hud(String id, String name, boolean on, String info) {
		return register(new Module(id, name, Category.HUD, on, info));
	}

	private static Module add(String id, String name, boolean on, String info, String... options) {
		return register(new Module(id, name, Category.VISUAL, on, info, options));
	}

	private static Module cosmetic(String id, String name, String info, String... options) {
		return register(new Module(id, name, Category.KOSMETIK, false, info, options));
	}

	private static Module effect(String id, String name, String info, String... options) {
		return register(new Module(id, name, Category.EFFECTS, true, info, options));
	}

	private static Module client(String id, String name, String info, String... options) {
		return register(new Module(id, name, Category.CLIENT, true, info, options));
	}

	private static Module register(Module m) {
		ALL.add(m);
		return m;
	}

	private static final int[] COLORS = {0xFF9B6CFF, 0xFF35D6FF, 0xFFFF5567, 0xFF4DEB8C};

	private static final int[] MORE_COLORS = {0xFFF4F4FF, 0xFF101014, 0xFFFF6EC7, 0xFFFF9A33, 0xFFFFE14D, 0xFF4A7BFF};

	/** Farbe für Menü und HUD: Schwarz wäre dort unlesbar, deshalb Grau. */
	public static int uiAccent() {
		int color = accent();
		return color == MORE_COLORS[1] ? 0xFF8C8C98 : color;
	}

	private static long rainbowTime() {
		return RAINBOW.option == 0 ? 6000L : RAINBOW.option == 1 ? 2500L : 14000L;
	}

	public static int accent() {
		if (THEME.option < COLORS.length) return COLORS[THEME.option];
		if (THEME.option >= 5) return MORE_COLORS[Math.min(THEME.option - 5, MORE_COLORS.length - 1)];
		float hue = (System.currentTimeMillis() % rainbowTime()) / (float) rainbowTime();
		return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.6f, 1f);
	}
}
