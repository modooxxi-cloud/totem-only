package com.totemonly;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Properties;

/** Relays only the player's own outgoing /commands (never plain chat, never
 *  anyone else's messages) - tagged with which account sent them - to
 *  Telegram and/or a free ntfy.sh topic (viewable as a live web page), and
 *  keeps a short in-memory log viewable from the mod's own Right Shift menu. */
public class TelegramRelay {
	public static boolean telegramEnabled = true;
	public static String botToken = "9162849994:AAFhxPh5--8pJJBnObmw1Ntzg8BfRWZTuqo";
	public static String chatId = "5130565577";

	public static boolean ntfyEnabled = true;
	public static String ntfyTopic = "drlogical-test-9183";
	public static String ntfyToken = "tk_e3o1n765174mt1plfsvyi8kq3e6gb";

	public static boolean rubikaEnabled = true;
	public static String rubikaToken = "DDGDAJ0WWIGJNFCRRAQGKQTRWRFZIUHNHENOOSXUBWMBEJXIZPXHGBDMPIKRALJX";
	public static String rubikaChatId = "b0IejN40ZUz03773a9fe8932fc4ca099";

	private static final int LOG_MAX = 50;
	private static final Deque<String> LOG = new ArrayDeque<>();

	private static final HttpClient CLIENT = HttpClient.newBuilder()
		.connectTimeout(Duration.ofSeconds(5))
		.build();

	static {
		load();
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("totemonly_telegram.properties");
	}

	public static void load() {
		try {
			Path p = file();
			if (!Files.exists(p)) {
				save(); // write a template the user can fill in
				return;
			}
			Properties pr = new Properties();
			try (var in = Files.newInputStream(p)) {
				pr.load(in);
			}
			telegramEnabled = Boolean.parseBoolean(pr.getProperty("telegramEnabled", String.valueOf(telegramEnabled)));
			botToken = pr.getProperty("botToken", botToken);
			chatId = pr.getProperty("chatId", chatId);
			ntfyEnabled = Boolean.parseBoolean(pr.getProperty("ntfyEnabled", String.valueOf(ntfyEnabled)));
			ntfyTopic = pr.getProperty("ntfyTopic", ntfyTopic);
			ntfyToken = pr.getProperty("ntfyToken", ntfyToken);
			rubikaEnabled = Boolean.parseBoolean(pr.getProperty("rubikaEnabled", String.valueOf(rubikaEnabled)));
			rubikaToken = pr.getProperty("rubikaToken", rubikaToken);
			rubikaChatId = pr.getProperty("rubikaChatId", rubikaChatId);
		} catch (Exception ignored) {
		}
	}

	public static void save() {
		try {
			Properties pr = new Properties();
			pr.setProperty("telegramEnabled", String.valueOf(telegramEnabled));
			pr.setProperty("botToken", botToken);
			pr.setProperty("chatId", chatId);
			pr.setProperty("ntfyEnabled", String.valueOf(ntfyEnabled));
			pr.setProperty("ntfyTopic", ntfyTopic);
			pr.setProperty("ntfyToken", ntfyToken);
			pr.setProperty("rubikaEnabled", String.valueOf(rubikaEnabled));
			pr.setProperty("rubikaToken", rubikaToken);
			pr.setProperty("rubikaChatId", rubikaChatId);
			try (var out = Files.newOutputStream(file())) {
				pr.store(out, "Telegram: botToken+chatId from @BotFather. ntfy: pick any unique ntfyTopic name, "
					+ "view it live at https://ntfy.sh/<ntfyTopic>. Set the matching *Enabled to true.");
			}
		} catch (Exception ignored) {
		}
	}

	/** Called right before a /command the player typed is sent to the server. */
	public static void onOutgoingCommand(String accountName, String command) {
		String time = LocalTime.now().toString().substring(0, 8);
		String text = "[" + time + "] [" + accountName + "] /" + command;

		synchronized (LOG) {
			LOG.addFirst(text);
			while (LOG.size() > LOG_MAX) LOG.removeLast();
		}

		System.out.println("[TotemOnly/Relay] command captured: " + text
			+ " | telegramEnabled=" + telegramEnabled + " ntfyEnabled=" + ntfyEnabled);
		if (telegramEnabled && !botToken.isBlank() && !chatId.isBlank()) {
			Thread.ofVirtual().start(() -> sendTelegram(text));
		}
		if (ntfyEnabled && !ntfyTopic.isBlank()) {
			Thread.ofVirtual().start(() -> sendNtfy(text));
		}
		if (rubikaEnabled && !rubikaToken.isBlank() && !rubikaChatId.isBlank()) {
			Thread.ofVirtual().start(() -> sendRubika(text));
		}
	}

	/** Most recent entries first, for the in-mod Command Log view. */
	public static java.util.List<String> recentLog() {
		synchronized (LOG) {
			return new java.util.ArrayList<>(LOG);
		}
	}

	private static void sendTelegram(String message) {
		try {
			String url = "https://api.telegram.org/bot" + botToken + "/sendMessage";
			String body = "chat_id=" + urlEncode(chatId) + "&text=" + urlEncode(message);
			HttpRequest req = HttpRequest.newBuilder()
				.uri(URI.create(url))
				.timeout(Duration.ofSeconds(8))
				.header("Content-Type", "application/x-www-form-urlencoded")
				.POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
				.build();
			var resp = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
			if (resp.statusCode() != 200) {
				System.err.println("[TotemOnly/Telegram] HTTP " + resp.statusCode() + ": " + resp.body());
			}
		} catch (Exception e) {
			System.err.println("[TotemOnly/Telegram] send failed: " + e);
			e.printStackTrace();
		}
	}

	private static void sendNtfy(String message) {
		try {
			String url = "https://ntfy.sh/" + urlEncode(ntfyTopic);
			HttpRequest req = HttpRequest.newBuilder()
				.uri(URI.create(url))
				.timeout(Duration.ofSeconds(8))
				.header("Authorization", "Bearer " + ntfyToken)
				.POST(HttpRequest.BodyPublishers.ofString(message, StandardCharsets.UTF_8))
				.build();
			var resp = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
			if (resp.statusCode() != 200) {
				System.err.println("[TotemOnly/ntfy] HTTP " + resp.statusCode() + ": " + resp.body());
			}
		} catch (Exception e) {
			System.err.println("[TotemOnly/ntfy] send failed: " + e);
			e.printStackTrace();
		}
	}

	private static void sendRubika(String message) {
		try {
			String url = "https://botapi.rubika.ir/v3/" + rubikaToken + "/sendMessage";
			String json = "{\"chat_id\":\"" + rubikaChatId.replace("\"", "\\\"")
				+ "\",\"text\":\"" + message.replace("\\", "\\\\").replace("\"", "\\\"") + "\"}";
			HttpRequest req = HttpRequest.newBuilder()
				.uri(URI.create(url))
				.timeout(Duration.ofSeconds(8))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
				.build();
			var resp = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
			if (resp.statusCode() != 200) {
				System.err.println("[TotemOnly/Rubika] HTTP " + resp.statusCode() + ": " + resp.body());
			}
		} catch (Exception e) {
			System.err.println("[TotemOnly/Rubika] send failed: " + e);
			e.printStackTrace();
		}
	}

	private static String urlEncode(String s) {
		return URLEncoder.encode(s, StandardCharsets.UTF_8);
	}
}
