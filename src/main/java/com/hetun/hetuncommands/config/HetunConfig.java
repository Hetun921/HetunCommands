package com.hetun.hetuncommands.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.fabricmc.loader.api.FabricLoader;

import com.hetun.hetuncommands.HetunCommands;

/**
 * 模组配置：读写在 {@code config/hetuncommands.json}。
 * <p>
 * 解析刻意不用「Gson 直接反序列化成对象」的方式：Gson 通过 Unsafe 分配实例，不会执行字段初始化器，
 * 因此配置文件里缺字段时布尔值会变成 {@code false}、数字会变成 {@code 0}，把默认值悄悄改掉。
 * 这里改成逐字段读取 + 缺省回落，配置文件被手动删掉几行也不会把功能关掉。
 */
public final class HetunConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final String FILE_NAME = "hetuncommands.json";

	/** 权限等级取值范围：0（所有人）～ 4（服主）。 */
	public static final int MIN_PERMISSION_LEVEL = 0;
	public static final int MAX_PERMISSION_LEVEL = 4;

	private static HetunConfig instance = new HetunConfig();

	/** 是否启用 /back。 */
	public boolean enableBack = true;
	/** 是否在死亡时记录返回点（false 则只记录指令传送的地点）。 */
	public boolean backRecordDeath = true;
	/** 是否启用 /home。 */
	public boolean enableHome = true;
	/** 是否启用 /warp。 */
	public boolean enableWarp = true;
	/** /warp set 与 /warp del 所需的权限等级，仅对专用服务器生效。 */
	public int warpPermissionLevel = 1;

	private HetunConfig() {
	}

	public static HetunConfig get() {
		return instance;
	}

	public static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}

	/**
	 * 读取配置。文件不存在时写出一份默认配置，方便直接照着手改。
	 * 解析失败时保留默认值并记录警告，不覆盖用户文件。
	 */
	public static void load() {
		Path file = path();

		if (!Files.exists(file)) {
			instance = new HetunConfig();
			save();
			return;
		}

		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			JsonObject root = GSON.fromJson(reader, JsonObject.class);

			if (root == null) {
				throw new IllegalStateException("配置文件内容为空");
			}

			HetunConfig loaded = new HetunConfig();
			loaded.read(root);
			instance = loaded;
		} catch (Exception e) {
			HetunCommands.LOGGER.warn("读取配置文件 {} 失败，本次使用默认配置：{}", file, e.toString());
			instance = new HetunConfig();
		}
	}

	/** 把当前内存中的配置写回文件。 */
	public static void save() {
		Path file = path();

		JsonObject root = new JsonObject();
		root.addProperty("enableBack", instance.enableBack);
		root.addProperty("backRecordDeath", instance.backRecordDeath);
		root.addProperty("enableHome", instance.enableHome);
		root.addProperty("enableWarp", instance.enableWarp);
		root.addProperty("warpPermissionLevel", clampLevel(instance.warpPermissionLevel));

		try {
			Files.createDirectories(file.getParent());

			try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
				GSON.toJson(root, writer);
			}
		} catch (IOException e) {
			HetunCommands.LOGGER.warn("写入配置文件 {} 失败：{}", file, e.toString());
		}
	}

	/** 供界面读取：把等级夹到合法区间，避免手改出 99 之类的值。 */
	public static int clampLevel(int level) {
		return Math.max(MIN_PERMISSION_LEVEL, Math.min(MAX_PERMISSION_LEVEL, level));
	}

	private void read(JsonObject root) {
		enableBack = readBoolean(root, "enableBack", enableBack);
		backRecordDeath = readBoolean(root, "backRecordDeath", backRecordDeath);
		enableHome = readBoolean(root, "enableHome", enableHome);
		enableWarp = readBoolean(root, "enableWarp", enableWarp);
		warpPermissionLevel = clampLevel(readInt(root, "warpPermissionLevel", warpPermissionLevel));
	}

	/** 只有确实是布尔值才采用，否则保留默认值（不静默当成 false）。 */
	private static boolean readBoolean(JsonObject root, String key, boolean fallback) {
		JsonElement element = root.get(key);

		if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isBoolean()) {
			return fallback;
		}

		return element.getAsBoolean();
	}

	/** 同样只接受整数值；写成字符串或小数一律回落默认值。 */
	private static int readInt(JsonObject root, String key, int fallback) {
		JsonElement element = root.get(key);

		if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
			return fallback;
		}

		try {
			return element.getAsInt();
		} catch (NumberFormatException e) {
			return fallback;
		}
	}
}
