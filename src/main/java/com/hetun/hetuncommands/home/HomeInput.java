package com.hetun.hetuncommands.home;

/**
 * 解析 /home 的原始参数文本。
 * <p>
 * 指令侧统一用原版的 {@code greedyString} 接收（不引入自定义参数类型，原版客户端也能进服），
 * 名称与描述的切分在这里做：
 * <ul>
 *   <li>以引号开头时，引号内为名称（可以含空格），其后的内容为描述；</li>
 *   <li>否则以第一个空白为界，前面是名称，后面是描述。</li>
 * </ul>
 * 支持 ASCII 双引号、中文全角引号 {@code “……”} 与直角引号 {@code 「……」}。
 */
public final class HomeInput {
	/** set 解析结果：名称 + 描述（描述可能为空串）。 */
	public record Split(String name, String description) {
	}

	private HomeInput() {
	}

	/** 解析 {@code /home set <文本>} 的整段文本。 */
	public static Split splitForSet(String raw) {
		String text = raw == null ? "" : raw.trim();
		Quoted quoted = readQuoted(text);
		if (quoted != null) {
			return new Split(quoted.value(), text.substring(quoted.end()).trim());
		}

		int space = firstWhitespace(text);
		if (space < 0) {
			return new Split(text, "");
		}

		return new Split(text.substring(0, space), text.substring(space + 1).trim());
	}

	/**
	 * 解析 {@code /home del <文本>}、{@code /home tp <文本>} 的名称。
	 * 不加引号时整段文本都算名称，因此名称里有空格也能直接写。
	 */
	public static String nameOf(String raw) {
		String text = raw == null ? "" : raw.trim();
		Quoted quoted = readQuoted(text);
		return quoted != null ? quoted.value() : text;
	}

	/** 引号包裹的名称；没有闭合引号时返回 null，退回按普通文本处理。 */
	private static Quoted readQuoted(String text) {
		if (text.isEmpty()) {
			return null;
		}

		char open = text.charAt(0);
		char close = switch (open) {
			case '"' -> '"';
			case '\u201c' -> '\u201d';
			case '\u300c' -> '\u300d';
			default -> '\0';
		};

		if (close == '\0') {
			return null;
		}

		int end = text.indexOf(close, 1);
		if (end < 0) {
			return null;
		}

		return new Quoted(text.substring(1, end), end + 1);
	}

	private static int firstWhitespace(String text) {
		for (int i = 0; i < text.length(); i++) {
			if (Character.isWhitespace(text.charAt(i))) {
				return i;
			}
		}
		return -1;
	}

	private record Quoted(String value, int end) {
	}
}
