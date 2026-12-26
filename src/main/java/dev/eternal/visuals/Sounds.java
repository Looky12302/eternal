package dev.eternal.visuals;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundCategory;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.libc.LibCStdlib;

/** Spielt selbst erzeugte Sounds und eigene WAV/OGG-Dateien ab. Nur du hörst sie. */
public final class Sounds {
	public static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("eternalvisuals_sounds");
	private static final String[] BUILT_IN = {"Huhn", "Alarm", "Glocke", "Laser", "Retro", "Bass"};
	private static final int RATE = 44100;

	private record Pcm(AudioFormat format, byte[] data) {
	}

	private static final Map<String, Pcm> cache = new ConcurrentHashMap<>();
	// Eigener Thread, damit beim Abspielen kein Frame hängt
	private static final ExecutorService PLAYER = Executors.newSingleThreadExecutor(task -> {
		Thread thread = new Thread(task, "EternalVisuals-Sound");
		thread.setDaemon(true);
		return thread;
	});

	/** Liest den Sound-Ordner neu ein und aktualisiert die Auswahl in den Sound-Modulen. */
	static void rescan() {
		List<String> names = new ArrayList<>(List.of(BUILT_IN));
		try {
			Files.createDirectories(FOLDER);
			try (Stream<Path> files = Files.list(FOLDER)) {
				files.map(p -> p.getFileName().toString())
						.filter(n -> n.toLowerCase(Locale.ROOT).endsWith(".wav") || n.toLowerCase(Locale.ROOT).endsWith(".ogg"))
						.sorted().forEach(names::add);
			}
		} catch (Exception e) {
			System.err.println("[EternalVisuals] Sound-Ordner nicht lesbar: " + e);
		}
		cache.clear();
		String[] options = names.toArray(new String[0]);
		for (Module m : Modules.SOUND_MODULES) {
			String selected = m.optionName();
			m.options = options;
			m.option = Math.max(0, names.indexOf(selected));
		}
	}

	static void play(Module m) {
		if (m.enabled) preview(m);
	}

	static void preview(Module m) {
		String name = m.optionName();
		float master = MinecraftClient.getInstance().options.getSoundVolume(SoundCategory.MASTER);
		float volume = master * (1f - 0.25f * Modules.VOLUME.option);
		if (volume <= 0.01f) return;
		PLAYER.execute(() -> start(name, volume));
	}

	private static void start(String name, float volume) {
		try {
			Pcm pcm = cache.get(name);
			if (pcm == null) {
				pcm = load(name);
				cache.put(name, pcm);
			}
			Clip clip = AudioSystem.getClip();
			long frames = pcm.data().length / pcm.format().getFrameSize();
			clip.open(new AudioInputStream(new ByteArrayInputStream(pcm.data()), pcm.format(), frames));
			if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
				FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
				gain.setValue(Math.max(gain.getMinimum(), (float) (20 * Math.log10(volume))));
			}
			clip.addLineListener(event -> {
				if (event.getType() == LineEvent.Type.STOP) PLAYER.execute(clip::close);
			});
			clip.start();
		} catch (Exception e) {
			System.err.println("[EternalVisuals] Sound '" + name + "' nicht abspielbar: " + e);
		}
	}

	private static Pcm load(String name) throws Exception {
		String lower = name.toLowerCase(Locale.ROOT);
		if (lower.endsWith(".ogg")) return ogg(FOLDER.resolve(name).toFile());
		if (lower.endsWith(".wav")) {
			File file = FOLDER.resolve(name).toFile();
			if (file.length() > 5_000_000) throw new IllegalArgumentException("Datei ist grösser als 5 MB");
			try (AudioInputStream in = AudioSystem.getAudioInputStream(file)) {
				return new Pcm(in.getFormat(), in.readAllBytes());
			}
		}
		return synth(name);
	}

	private static Pcm ogg(File file) throws Exception {
		if (file.length() > 2_000_000) throw new IllegalArgumentException("Datei ist grösser als 2 MB");
		try (MemoryStack stack = MemoryStack.stackPush()) {
			IntBuffer channels = stack.mallocInt(1), rate = stack.mallocInt(1);
			ShortBuffer samples = STBVorbis.stb_vorbis_decode_filename(file.getAbsolutePath(), channels, rate);
			if (samples == null) throw new IllegalArgumentException("Keine gültige OGG-Vorbis-Datei");
			try {
				ByteBuffer bytes = ByteBuffer.allocate(samples.remaining() * 2).order(ByteOrder.LITTLE_ENDIAN);
				while (samples.hasRemaining()) bytes.putShort(samples.get());
				return new Pcm(new AudioFormat(rate.get(0), 16, channels.get(0), true, false), bytes.array());
			} finally {
				LibCStdlib.free(samples);
			}
		}
	}

	private static Pcm synth(String name) {
		double length = switch (name) {
			case "Alarm", "Bass" -> 0.8;
			case "Glocke" -> 1.2;
			case "Laser" -> 0.35;
			default -> 0.6;
		};
		int count = (int) (RATE * length);
		ByteBuffer out = ByteBuffer.allocate(count * 2).order(ByteOrder.LITTLE_ENDIAN);
		Random noise = new Random(7);
		double phase = 0;
		for (int i = 0; i < count; i++) {
			double t = i / (double) RATE, part = i / (double) count, value;
			switch (name) {
				case "Huhn" -> { // schrilles Gackern mit Zittern
					double freq = 700 + 600 * Math.sin(Math.PI * part) + 90 * Math.sin(t * 190);
					phase += freq / RATE;
					value = (2 * (phase % 1) - 1) * 0.7 + Math.sin(phase * 6 * Math.PI) * 0.25 + (noise.nextDouble() - 0.5) * 0.25;
				}
				case "Alarm" -> {
					phase += ((int) (t * 8) % 2 == 0 ? 880 : 620) / (double) RATE;
					value = phase % 1 < 0.5 ? 0.5 : -0.5;
				}
				case "Glocke" -> value = (Math.sin(t * 2 * Math.PI * 660) + 0.6 * Math.sin(t * 2 * Math.PI * 1782)
						+ 0.4 * Math.sin(t * 2 * Math.PI * 3564)) * Math.exp(-4 * t) * 0.5;
				case "Laser" -> {
					phase += (2400 - 2100 * part) / RATE;
					value = Math.sin(phase * 2 * Math.PI);
				}
				case "Retro" -> { // drei Töne nach oben
					phase += new double[] {523, 659, 1047}[Math.min(2, (int) (part * 3))] / RATE;
					value = phase % 1 < 0.25 ? 0.45 : -0.45;
				}
				default -> { // Bass
					phase += (130 - 90 * part) / RATE;
					value = Math.sin(phase * 2 * Math.PI);
				}
			}
			double fade = Math.min(1, Math.min(t * 200, (length - t) * 30));
			out.putShort((short) (Math.max(-1, Math.min(1, value)) * fade * 24000));
		}
		return new Pcm(new AudioFormat(RATE, 16, 1, true, false), out.array());
	}
}
