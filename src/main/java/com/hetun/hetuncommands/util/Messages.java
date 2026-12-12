package com.hetun.hetuncommands.util;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import com.hetun.hetuncommands.HetunCommands;

/**
 * 指令提示与设置界面的文本集中读取点，内容全部来自
 * {@code assets/hetuncommands/messages.json}（随 jar 一起分发，UTF-8）。
 * <p>
 * <b>为什么要外置成 JSON 却仍然只用 {@code literal} 发出：</b>
 * 服务端模组不会向原版客户端下发语言文件，若改用 {@code Component.translatable}，
 * 未装模组的客户端只能显示翻译键名（见交接文档 §6）。所以这里的 JSON 只是一张
 * <b>文案表</b>，服务端在发出前就把它取成字符串、包进 {@code Component.literal}，
 * 网络上传输的是已经确定的明文，原版客户端无需任何资源即可正常显示中文。
 * <p>
 * {@code %s} 按参数顺序逐个替换（不是 {@code String.format}）：这样文本里出现单独的
 * {@code %} 也不会抛异常，改文案的人不必遵守格式化语法。
 */
public final class Messages {
	/** 随 jar 分发的文本文件路径。 */
	public static final String RESOURCE = "/assets/hetuncommands/messages.json";

	private static volatile Map<String, String> table;

	private Messages() {
	}

	/** 取一条原样文本。键名不存在时记录警告并返回键名本身，不抛异常。 */
	public static String text(String key) {
		String value = table().get(key);

		if (value == null) {
			HetunCommands.LOGGER.warn("文本缺失：{}（消息将显示为键名）", key);
			return key;
		}

		return value;
	}

	/** 这条文本是否存在。用于"有就优先用、没有就回落"的可选文案（不打印缺失警告）。 */
	public static boolean has(String key) {
		return table().containsKey(key);
	}

	/** 取一条带占位符的文本，按顺序替换其中的 {@code %s}。 */
	public static String format(String key, Object... args) {
		String template = text(key);

		if (args.length == 0) {
			return template;
		}

		StringBuilder out = new StringBuilder(template.length() + 32);
		int next = 0;

		for (int i = 0; i < template.length(); i++) {
			char c = template.charAt(i);

			if (c == '%' && next < args.length && i + 1 < template.length() && template.charAt(i + 1) == 's') {
				out.append(args[next++]);
				i++;
			} else {
				out.append(c);
			}
		}

		return out.toString();
	}

	private static Map<String, String> table() {
		Map<String, String> snapshot = table;

		if (snapshot != null) {
			return snapshot;
		}

		synchronized (Messages.class) {
			if (table == null) {
				table = load();
			}

			return table;
		}
	}

	private static Map<String, String> load() {
		try (InputStream in = Messages.class.getResourceAsStream(RESOURCE)) {
			if (in == null) {
				HetunCommands.LOGGER.error("找不到文本文件 {}，指令提示将显示为键名", RESOURCE);
				return Collections.emptyMap();
			}

			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				Map<String, String> parsed = new Gson().fromJson(
					reader,
					new TypeToken<LinkedHashMap<String, String>>() {}.getType()
				);

				if (parsed == null) {
					return Collections.emptyMap();
				}

				return Collections.unmodifiableMap(parsed);
			}
		} catch (Exception e) {
			HetunCommands.LOGGER.error("读取文本文件 {} 失败：{}", RESOURCE, e.toString());
			return Collections.emptyMap();
		}
	}
}
