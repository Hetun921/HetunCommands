package com.hetun.hetuncommands.config;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ObjIntConsumer;
import java.util.function.ToIntFunction;

import com.hetun.hetuncommands.util.Messages;

/**
 * 可在线修改的配置项清单，{@code /hetuncommands} 与 ModMenu 界面共用这一份定义。
 * <p>
 * <b>设置名怎么来的：</b>每个设置都有一个「界面文案键」（如 {@code screen.option.enable_back}），
 * 取该键最后一个 {@code .} 之后的部分就是设置名（{@code enable_back}）。这样设置名与文案键天然同步，
 * 不会出现"界面里改了键名、指令里还是老的"。
 * <p>
 * <b>为什么用 0/1 统一存布尔值：</b>布尔项与权限等级项只有"取值集合"不同，读写方式可以统一成 int，
 * 于是一个枚举就能同时驱动列表输出、补全、写配置和界面按钮，不必为两种类型各写一套分支。
 * <p>
 * 文案全部取自 {@code assets/hetuncommands/messages.json}：设置的名字（也就是它的介绍）就是
 * 文案键本身的值；只有带占位符的 {@code screen.option.warp_permission} 例外，
 * 用 {@code setting.<设置名>.name} 提供一份纯名字。
 */
public enum Setting {
	ENABLE_BACK("screen.option.enable_back", Type.BOOLEAN,
		config -> config.enableBack ? 1 : 0,
		(config, value) -> config.enableBack = value != 0),
	BACK_RECORD_DEATH("screen.option.back_record_death", Type.BOOLEAN,
		config -> config.backRecordDeath ? 1 : 0,
		(config, value) -> config.backRecordDeath = value != 0),
	ENABLE_HOME("screen.option.enable_home", Type.BOOLEAN,
		config -> config.enableHome ? 1 : 0,
		(config, value) -> config.enableHome = value != 0),
	ENABLE_WARP("screen.option.enable_warp", Type.BOOLEAN,
		config -> config.enableWarp ? 1 : 0,
		(config, value) -> config.enableWarp = value != 0),
	WARP_PERMISSION("screen.option.warp_permission", Type.LEVEL,
		config -> config.warpPermissionLevel,
		(config, value) -> config.warpPermissionLevel = value);

	/** 布尔项在聊天框里的写法（用户要求固定为 True / False）。 */
	public static final String TRUE = "True";
	public static final String FALSE = "False";

	/** 取值集合的种类，决定补全候选与解析方式。 */
	public enum Type {
		/** 只有 True / False 两种取值。 */
		BOOLEAN,
		/** 权限等级，取值 0～4，显示时翻译成 {@code level.<n>} 的名字。 */
		LEVEL
	}

	private final String key;
	private final Type type;
	private final ToIntFunction<HetunConfig> getter;
	private final ObjIntConsumer<HetunConfig> setter;
	private final String id;

	Setting(String key, Type type, ToIntFunction<HetunConfig> getter, ObjIntConsumer<HetunConfig> setter) {
		this.key = key;
		this.type = type;
		this.getter = getter;
		this.setter = setter;
		this.id = key.substring(key.lastIndexOf('.') + 1);
	}

	/** 设置名：文案键最后一个 {@code .} 之后的部分，也是指令里要输入的内容。 */
	public String id() {
		return id;
	}

	public Type type() {
		return type;
	}

	/** 界面上显示的名字。{@code warp_permission} 的文案带占位符，单独用 {@code setting.*.name} 覆盖。 */
	public String label() {
		String override = "setting." + id + ".name";
		return Messages.has(override) ? Messages.text(override) : Messages.text(key);
	}

	/** 本设置的"介绍"，就是界面上的名字本身（如 {@code 启用 /back}），不再单独维护说明文案。 */
	public String description() {
		return label();
	}

	/** 当前值（布尔项 0/1，等级项 0～4）。 */
	public int current() {
		return getter.applyAsInt(HetunConfig.get());
	}

	/** 当前状态的可读文本：布尔项 True / False，等级项是 {@code level.<n>} 的名字。 */
	public String display() {
		if (type == Type.BOOLEAN) {
			return current() != 0 ? TRUE : FALSE;
		}

		return Messages.text("level." + HetunConfig.clampLevel(current()));
	}

	/** Tab 补全候选。 */
	public List<String> options() {
		if (type == Type.BOOLEAN) {
			return List.of(TRUE, FALSE);
		}

		List<String> levels = new ArrayList<>();
		for (int level = HetunConfig.MIN_PERMISSION_LEVEL; level <= HetunConfig.MAX_PERMISSION_LEVEL; level++) {
			levels.add(Integer.toString(level));
		}

		return levels;
	}

	/** 界面上按钮的完整文字（布尔项带：开/关，等级项带当前等级名）。 */
	public String optionLabel() {
		if (type == Type.BOOLEAN) {
			return label() + Messages.text(current() != 0 ? "format.toggle_on" : "format.toggle_off");
		}

		int level = HetunConfig.clampLevel(current());
		return Messages.format(key, level, Messages.text("level." + level));
	}

	/** 界面按钮点击：布尔项翻转，等级项 +1 并在到顶后回到 0。 */
	public void advance() {
		if (type == Type.BOOLEAN) {
			write(current() != 0 ? 0 : 1);
		} else {
			write((HetunConfig.clampLevel(current()) + 1) % (HetunConfig.MAX_PERMISSION_LEVEL + 1));
		}

		HetunConfig.save();
	}

	/**
	 * 按文本写入设置。文本不合法时**什么都不改**并返回 {@code false}，
	 * 由调用方给出对应的提示（布尔项 / 等级项的提示文案不同）。
	 */
	public boolean apply(String raw) {
		if (type == Type.BOOLEAN) {
			Boolean parsed = parseBoolean(raw);

			if (parsed == null) {
				return false;
			}

			write(parsed ? 1 : 0);
		} else {
			Integer parsed = parseLevel(raw);

			if (parsed == null) {
				return false;
			}

			write(parsed);
		}

		HetunConfig.save();
		return true;
	}

	private void write(int value) {
		setter.accept(HetunConfig.get(), value);
	}

	private static Boolean parseBoolean(String raw) {
		String text = raw.trim();

		if (text.equalsIgnoreCase("true")) {
			return Boolean.TRUE;
		}

		if (text.equalsIgnoreCase("false")) {
			return Boolean.FALSE;
		}

		return null;
	}

	/** 只接受区间内的整数：写成 0.5、5、-1 一律判为非法，不像读取配置那样静默夹取。 */
	private static Integer parseLevel(String raw) {
		try {
			int value = Integer.parseInt(raw.trim());

			if (value < HetunConfig.MIN_PERMISSION_LEVEL || value > HetunConfig.MAX_PERMISSION_LEVEL) {
				return null;
			}

			return value;
		} catch (NumberFormatException e) {
			return null;
		}
	}

	public static Setting byId(String id) {
		if (id == null) {
			return null;
		}

		String trimmed = id.trim();

		for (Setting setting : values()) {
			if (setting.id.equalsIgnoreCase(trimmed)) {
				return setting;
			}
		}

		return null;
	}

	/** 全部设置名，用顿号连接，供"找不到设置"的提示里直接列出可用项。 */
	public static String ids() {
		List<String> names = new ArrayList<>();

		for (Setting setting : values()) {
			names.add(setting.id);
		}

		return String.join("、", names);
	}
}
