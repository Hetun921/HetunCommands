package com.hetun.hetuncommands.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;

import com.hetun.hetuncommands.config.Setting;
import com.hetun.hetuncommands.util.CommandTree;
import com.hetun.hetuncommands.util.Messages;

/**
 * /hetuncommands —— 在聊天框里查看、修改模组设置，等价于 ModMenu 界面那几项。
 * <pre>
 * /hetuncommands                    列出全部设置 + 当前状态，每行末尾带 [快捷更改]
 * /hetuncommands &lt;设置名&gt;           查看介绍、当前状态，可选值本身也可点击
 * /hetuncommands &lt;设置名&gt; &lt;值&gt;      修改并立即生效（写入 config/hetuncommands.json）
 * </pre>
 * 设置名就是文案键最后一个 {@code .} 之后的部分（{@code enable_back}、{@code warp_permission} …），
 * 清单与界面共用 {@link Setting}，两处永远不会写岔。
 * <p>
 * <b>为什么用 {@code SuggestCommand} 而不是 {@code RunCommand}：</b>用户要的是"点一下把指令填进输入框"，
 * 自己把 True 改成 False 再回车；直接执行就没有预览与反悔的机会了。填入的内容带前导 {@code /}，
 * 与手动输入的写法一致。
 * <p>
 * <b>为什么一个字符也不能用 {@code translatable}：</b>服务端模组不向原版客户端下发语言文件，
 * 所有文字都在发出前取自 {@code messages.json} 并包成 {@link Component#literal}（见交接文档 §6）。
 */
public final class SettingsCommand {
	/** 指令名。 */
	public static final String NAME = "hetuncommands";

	/** 改设置所需的权限等级，仅对专用服务器生效（与 /gamerule 同级）。 */
	private static final int CHANGE_PERMISSION_LEVEL = 2;

	private SettingsCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(
			Commands.literal(NAME)
				// 查看对所有人开放；"改"在下面执行时单独判权限，这样非 OP 也能先看到现状。
				.requires(Commands.hasPermission(Commands.LEVEL_ALL))
				.executes(context -> list(context.getSource()))
				.then(
					Commands.argument("setting", StringArgumentType.word())
						.suggests(SettingsCommand::suggestSettings)
						.executes(context -> describe(context.getSource(), context.getArgument("setting", String.class)))
						.then(
							// 值只有 True/False 或 0～4，都是 ASCII，所以可以用 word 而不是 greedyString。
							Commands.argument("value", StringArgumentType.word())
								.suggests(SettingsCommand::suggestValues)
								.executes(SettingsCommand::change)
						)
				)
		);
	}

	/** 无参数：逐行列出设置名与当前状态，行末挂一个可点击的 [快捷更改]。 */
	private static int list(CommandSourceStack source) {
		source.sendSuccess(
			() -> Component.literal(Messages.text("screen.title")).withStyle(ChatFormatting.BOLD),
			false
		);

		source.sendSuccess(
			() -> Component.literal(Messages.format("setting.header", Setting.values().length)),
			false
		);

		for (Setting setting : Setting.values()) {
			source.sendSuccess(() -> line(setting), false);
		}

		return Setting.values().length;
	}

	/** 快捷更改/选项按钮要填入的指令，带前导斜杠。 */
	private static String command(Setting setting, String value) {
		return "/" + NAME + " " + setting.id() + " " + value;
	}

	/** "快捷更改"只写到设置名 + 一个空格：具体值留给玩家自己填（或按 Tab 选）。 */
	private static String commandPrefix(Setting setting) {
		return "/" + NAME + " " + setting.id() + " ";
	}

	/** 一行设置：`- 设置名（名字）：当前状态 [快捷更改]`。 */
	private static MutableComponent line(Setting setting) {
		return Component.literal(Messages.format(
			"setting.line",
			setting.id(),
			setting.description(),
			setting.display()
		))
			.append(" ")
			.append(button("setting.button", commandPrefix(setting)));
	}

	/** 一个可点击的绿色按钮：点一下把指令填进输入框（不直接执行）。 */
	private static MutableComponent button(String textKey, String command) {
		return Component.literal(Messages.text(textKey))
			.withStyle(style -> style
				.withColor(ChatFormatting.GREEN)
				.withClickEvent(new ClickEvent.SuggestCommand(command))
				.withHoverEvent(new HoverEvent.ShowText(
					Component.literal(Messages.format("setting.button.hover", command))
				)));
	}

	/** 带一个设置名：打印介绍（就是它的名字）、当前状态与可点击的可选值。 */
	private static int describe(CommandSourceStack source, String rawId) throws CommandSyntaxException {
		Setting setting = Setting.byId(rawId);

		if (setting == null) {
			throw notFound(rawId);
		}

		source.sendSuccess(() -> detail(setting), false);
		return 1;
	}

	/** 详情一行：`设置名：介绍｜当前：状态｜可选：` 后面接每个可点击的可选值。 */
	private static MutableComponent detail(Setting setting) {
		MutableComponent line = Component.literal(Messages.format(
			"setting.detail",
			setting.id(),
			setting.description(),
			setting.display()
		));

		boolean first = true;

		for (String option : setting.options()) {
			line.append(first ? "" : "  ").append(button(option, command(setting, option)));
			first = false;
		}

		return line;
	}

	/** 带设置名和值：写配置 + 重发命令树，立即生效。 */
	private static int change(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		requireChangePermission(source);

		String rawId = context.getArgument("setting", String.class);
		Setting setting = Setting.byId(rawId);

		if (setting == null) {
			throw notFound(rawId);
		}

		String value = context.getArgument("value", String.class);

		if (!setting.apply(value)) {
			String key = setting.type() == Setting.Type.LEVEL
				? "setting.value.invalid_level"
				: "setting.value.invalid_boolean";

			throw new SimpleCommandExceptionType(
				Component.literal(Messages.format(key, setting.id()))
			).create();
		}

		// 开关与权限等级写在节点 requires 里，重发命令树客户端才会立刻看到 /home、/warp 的增减。
		CommandTree.resend(source.getServer());

		source.sendSuccess(
			() -> Component.literal(Messages.format("setting.changed", setting.id(), setting.display())),
			true
		);

		return 1;
	}

	/**
	 * 改设置的门槛：只在专用服务器上生效。
	 * <p>
	 * 与 /warp 的编辑权限同一套理由——配置是服务器级的，单人存档和局域网联机由玩家自己开房，
	 * 再套一层 OP 门槛只会让自己用不了；专用服务器上则不能让人随手把别人的功能关掉。
	 */
	private static void requireChangePermission(CommandSourceStack source) throws CommandSyntaxException {
		if (FabricLoader.getInstance().getEnvironmentType() != EnvType.SERVER) {
			return;
		}

		PermissionSet permissions = source.permissions();

		if (permissions != null
			&& permissions.hasPermission(new Permission.HasCommandLevel(PermissionLevel.byId(CHANGE_PERMISSION_LEVEL)))) {
			return;
		}

		throw new SimpleCommandExceptionType(
			Component.literal(Messages.format("setting.permission.required", CHANGE_PERMISSION_LEVEL))
		).create();
	}

	private static CompletableFuture<Suggestions> suggestSettings(
		CommandContext<CommandSourceStack> context,
		SuggestionsBuilder builder
	) {
		String typed = builder.getRemaining().toLowerCase(Locale.ROOT);

		for (Setting setting : Setting.values()) {
			if (setting.id().startsWith(typed)) {
				builder.suggest(setting.id());
			}
		}

		return builder.buildFuture();
	}

	/** 打完设置名 + 空格后按 Tab：布尔项给 True/False，等级项给 0～4。 */
	private static CompletableFuture<Suggestions> suggestValues(
		CommandContext<CommandSourceStack> context,
		SuggestionsBuilder builder
	) {
		Setting setting = Setting.byId(context.getArgument("setting", String.class));

		if (setting == null) {
			return builder.buildFuture();
		}

		String typed = builder.getRemaining().toLowerCase(Locale.ROOT);

		for (String option : setting.options()) {
			if (option.toLowerCase(Locale.ROOT).startsWith(typed)) {
				builder.suggest(option);
			}
		}

		return builder.buildFuture();
	}

	private static CommandSyntaxException notFound(String id) {
		return new SimpleCommandExceptionType(
			Component.literal(Messages.format("setting.not_found", id, Setting.ids()))
		).create();
	}

	/** 供启动日志使用：确认这条指令确实注册上了。 */
	public static String label() {
		return "/" + NAME;
	}
}
