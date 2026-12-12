package com.hetun.hetuncommands.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import com.hetun.hetuncommands.back.BackPoints;
import com.hetun.hetuncommands.home.Home;
import com.hetun.hetuncommands.home.HomeInput;
import com.hetun.hetuncommands.home.Homes;
import com.hetun.hetuncommands.util.Features;
import com.hetun.hetuncommands.util.Messages;
import com.hetun.hetuncommands.util.Teleports;

/**
 * /home —— 玩家自定义传送点。
 * <pre>
 * /home set &lt;名称&gt; [描述]   创建（或覆盖）传送点
 * /home del &lt;名称&gt;          删除传送点
 * /home tp &lt;名称&gt;           传送到传送点（会被 /back 记录）
 * /home list                 列出全部传送点
 * </pre>
 * 所有参数都用原版的 {@code greedyString} 接收，再用 {@link HomeInput} 自行切分名称与描述。
 * 这样不引入任何自定义参数类型——命令树里全是原版类型，未装模组的原版客户端也能正常进服。
 * 名称不加引号即可写中文（含空格时用引号包住），描述直接写整句，中文与空格都会原样保留。
 * <p>
 * 提示文字存放在 {@code assets/hetuncommands/messages.json}，代码里只引用键名；
 * 发出时仍包成 {@link Component#literal}，因此原版客户端看到的是明文而不是翻译键名。
 */
public final class HomeCommand {
	private HomeCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(
			Commands.literal("home")
				// 开关写进 requires：关掉后客户端连这条指令都看不见，重发命令树即刻生效。
				.requires(source -> Features.visible(Features.homeEnabled(), source))
				.executes(context -> usage(context.getSource()))
				.then(
					Commands.literal("set")
						.then(
							// 这里不挂补全：/home set 是“新建一个传送点”，
							// 弹出一堆已有名称反而挡着输入新名字。
							Commands.argument("args", StringArgumentType.greedyString())
								.executes(HomeCommand::set)
						)
				)
				.then(
					Commands.literal("del")
						.then(
							Commands.argument("name", StringArgumentType.greedyString())
								.suggests(HomeCommand::suggestNames)
								.executes(HomeCommand::delete)
						)
				)
				.then(
					Commands.literal("tp")
						.then(
							Commands.argument("name", StringArgumentType.greedyString())
								.suggests(HomeCommand::suggestNames)
								.executes(HomeCommand::teleport)
						)
				)
				.then(
					Commands.literal("list")
						.executes(HomeCommand::list)
				)
		);
	}

	/**
	 * 补全：把当前玩家已有的传送点名称逐个列出来。
	 * 名称含空格时补全成带引号的形式，否则直接给出名称本身。
	 */
	private static CompletableFuture<Suggestions> suggestNames(
		CommandContext<CommandSourceStack> context,
		SuggestionsBuilder builder
	) {
		ServerPlayer player = context.getSource().getPlayer();
		if (player == null) {
			return builder.buildFuture();
		}

		String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
		if (typed.startsWith("\"")) {
			typed = typed.substring(1);
		}

		for (String name : sortedNames(Homes.all(player))) {
			String lowered = name.toLowerCase(Locale.ROOT);
			if (typed.isEmpty() || lowered.startsWith(typed) || lowered.contains(typed)) {
				builder.suggest(name.contains(" ") ? "\"" + name + "\"" : name);
			}
		}

		return builder.buildFuture();
	}

	/** 排序后的名称副本，避免直接暴露存储里的可变集合。 */
	private static List<String> sortedNames(Map<String, Home> homes) {
		List<String> names = new ArrayList<>(homes.keySet());
		names.sort(Comparator.naturalOrder());
		return names;
	}

	private static int usage(CommandSourceStack source) throws CommandSyntaxException {
		Features.requireEnabled(Features.homeEnabled(), "home");
		source.sendSuccess(() -> Component.literal(Messages.text("home.usage")), false);
		return 1;
	}

	private static int set(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		Features.requireEnabled(Features.homeEnabled(), "home");
		ServerPlayer player = source.getPlayerOrException();

		HomeInput.Split split = HomeInput.splitForSet(StringArgumentType.getString(context, "args"));
		String name = split.name();
		String description = split.description();

		if (name.isEmpty()) {
			throw expectedName();
		}

		boolean existed = Homes.exists(player, name);
		Homes.put(player, name, new Home(BackPoints.at(player), description));

		String text;

		if (description.isEmpty()) {
			text = Messages.format(existed ? "home.set.updated" : "home.set.created", name);
		} else {
			text = Messages.format(
				existed ? "home.set.updated_with_desc" : "home.set.created_with_desc",
				name,
				description
			);
		}

		source.sendSuccess(() -> Component.literal(text), false);
		return 1;
	}

	private static int delete(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		Features.requireEnabled(Features.homeEnabled(), "home");
		ServerPlayer player = source.getPlayerOrException();
		String name = HomeInput.nameOf(StringArgumentType.getString(context, "name"));

		if (name.isEmpty()) {
			throw expectedName();
		}

		if (!Homes.remove(player, name)) {
			throw notFound(name);
		}

		source.sendSuccess(() -> Component.literal(Messages.format("home.del.success", name)), false);
		return 1;
	}

	private static int teleport(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		Features.requireEnabled(Features.homeEnabled(), "home");
		ServerPlayer player = source.getPlayerOrException();
		String name = HomeInput.nameOf(StringArgumentType.getString(context, "name"));

		if (name.isEmpty()) {
			throw expectedName();
		}

		Home home = Homes.get(player, name);

		if (home == null) {
			throw notFound(name);
		}

		// 这里走统一的“带记录传送”，因此 /home tp 也会被 /back 记录。
		if (!Teleports.teleportAndRecord(player, home.point(), source.getServer())) {
			throw new SimpleCommandExceptionType(
				Component.literal(Messages.format("home.tp.dimension_missing", name))
			).create();
		}

		source.sendSuccess(() -> Component.literal(Messages.format("home.tp.success", name)), false);
		return 1;
	}

	private static int list(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		Features.requireEnabled(Features.homeEnabled(), "home");
		ServerPlayer player = source.getPlayerOrException();
		Map<String, Home> homes = Homes.all(player);

		if (homes.isEmpty()) {
			source.sendSuccess(() -> Component.literal(Messages.text("home.list.empty")), false);
			return 0;
		}

		List<String> names = sortedNames(homes);

		source.sendSuccess(
			() -> Component.literal(Messages.format("home.list.header", homes.size())),
			false
		);

		for (String name : names) {
			Home home = homes.get(name);
			String line = home.description().isEmpty()
				? Messages.format("list.line", name)
				: Messages.format("list.line_with_desc", name, home.description());

			source.sendSuccess(() -> Component.literal(line), false);
		}

		return names.size();
	}

	private static CommandSyntaxException expectedName() {
		return new SimpleCommandExceptionType(
			Component.literal(Messages.text("home.error.name_expected"))
		).create();
	}

	private static CommandSyntaxException notFound(String name) {
		return new SimpleCommandExceptionType(
			Component.literal(Messages.format("home.not_found", name))
		).create();
	}
}
