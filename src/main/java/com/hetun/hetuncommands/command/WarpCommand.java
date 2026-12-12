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

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;

import com.hetun.hetuncommands.back.BackPoints;
import com.hetun.hetuncommands.config.HetunConfig;
import com.hetun.hetuncommands.home.Home;
import com.hetun.hetuncommands.home.HomeInput;
import com.hetun.hetuncommands.util.Features;
import com.hetun.hetuncommands.util.Messages;
import com.hetun.hetuncommands.util.Teleports;
import com.hetun.hetuncommands.warp.Warps;

/**
 * /warp —— 服务器级公共传送点。
 * <pre>
 * /warp set &lt;名称&gt; [描述]   创建（或覆盖）公共传送点，需要权限
 * /warp del &lt;名称&gt;          删除公共传送点，需要权限
 * /warp tp &lt;名称&gt;           传送（所有人可用，会被 /back 记录）
 * /warp list                 列出全部公共传送点（所有人可用）
 * </pre>
 * 与 /home 的区别只有两点：数据是服务器共用的，且 set / del 受权限限制。
 * 参数同样只用原版 {@code greedyString}，不引入自定义参数类型（见交接文档 §6）。
 * <p>
 * 提示文字存放在 {@code assets/hetuncommands/messages.json}，发出时包成 {@link Component#literal}。
 */
public final class WarpCommand {
	private WarpCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(
			Commands.literal("warp")
				// 开关写进 requires：关掉后客户端连这条指令都看不见，重发命令树即刻生效。
				.requires(source -> Features.visible(Features.warpEnabled(), source))
				.executes(context -> usage(context.getSource()))
				.then(
					Commands.literal("set")
						.requires(WarpCommand::canEdit)
						.then(
							// 与 /home set 一致：新建时不弹已有名称，免得挡住输入。
							Commands.argument("args", StringArgumentType.greedyString())
								.executes(WarpCommand::set)
						)
				)
				.then(
					Commands.literal("del")
						.requires(WarpCommand::canEdit)
						.then(
							Commands.argument("name", StringArgumentType.greedyString())
								.suggests(WarpCommand::suggestNames)
								.executes(WarpCommand::delete)
						)
				)
				.then(
					Commands.literal("tp")
						.then(
							Commands.argument("name", StringArgumentType.greedyString())
								.suggests(WarpCommand::suggestNames)
								.executes(WarpCommand::teleport)
						)
				)
				.then(
					Commands.literal("list")
						.executes(WarpCommand::list)
				)
		);
	}

	/**
	 * 能否创建/删除公共传送点。
	 * <p>
	 * 权限等级只对<b>专用服务器</b>生效：单人存档与局域网联机由玩家自己开房，
	 * 再套一层 OP 门槛只会让人没法用自己的功能，所以这两种环境直接放行。
	 */
	private static boolean canEdit(CommandSourceStack source) {
		if (FabricLoader.getInstance().getEnvironmentType() != EnvType.SERVER) {
			return true;
		}

		PermissionSet permissions = source.permissions();

		if (permissions == null) {
			return false;
		}

		PermissionLevel required = PermissionLevel.byId(HetunConfig.clampLevel(HetunConfig.get().warpPermissionLevel));
		return permissions.hasPermission(new Permission.HasCommandLevel(required));
	}

	/** 执行期兜底：权限判定同样在这里再做一次，避免只靠命令树可见性。 */
	private static void requireEditPermission(CommandSourceStack source) throws CommandSyntaxException {
		if (canEdit(source)) {
			return;
		}

		int level = HetunConfig.clampLevel(HetunConfig.get().warpPermissionLevel);
		throw new SimpleCommandExceptionType(
			Component.literal(Messages.format("warp.permission.required", level))
		).create();
	}

	/** 补全：公共传送点人人可见，所以任何人按 Tab 都能看到完整名称列表。 */
	private static CompletableFuture<Suggestions> suggestNames(
		CommandContext<CommandSourceStack> context,
		SuggestionsBuilder builder
	) {
		String typed = builder.getRemaining().toLowerCase(Locale.ROOT);

		if (typed.startsWith("\"")) {
			typed = typed.substring(1);
		}

		Map<String, Home> warps = Warps.all(context.getSource().getServer());

		for (String name : sortedNames(warps)) {
			String lowered = name.toLowerCase(Locale.ROOT);
			if (typed.isEmpty() || lowered.startsWith(typed) || lowered.contains(typed)) {
				builder.suggest(name.contains(" ") ? "\"" + name + "\"" : name);
			}
		}

		return builder.buildFuture();
	}

	private static List<String> sortedNames(Map<String, Home> warps) {
		List<String> names = new ArrayList<>(warps.keySet());
		names.sort(Comparator.naturalOrder());
		return names;
	}

	private static int usage(CommandSourceStack source) {
		source.sendSuccess(() -> Component.literal(Messages.text("warp.usage")), false);
		return 1;
	}

	private static int set(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		Features.requireEnabled(Features.warpEnabled(), "warp");
		requireEditPermission(source);

		// 必须由玩家执行：传送点要记录玩家脚下的坐标。
		ServerPlayer player = source.getPlayerOrException();

		HomeInput.Split split = HomeInput.splitForSet(StringArgumentType.getString(context, "args"));
		String name = split.name();
		String description = split.description();

		if (name.isEmpty()) {
			throw expectedName();
		}

		boolean existed = Warps.exists(source.getServer(), name);
		Warps.put(source.getServer(), name, new Home(BackPoints.at(player), description));

		String text;

		if (description.isEmpty()) {
			text = Messages.format(existed ? "warp.set.updated" : "warp.set.created", name);
		} else {
			text = Messages.format(
				existed ? "warp.set.updated_with_desc" : "warp.set.created_with_desc",
				name,
				description
			);
		}

		source.sendSuccess(() -> Component.literal(text), false);
		return 1;
	}

	private static int delete(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		Features.requireEnabled(Features.warpEnabled(), "warp");
		requireEditPermission(source);

		String name = HomeInput.nameOf(StringArgumentType.getString(context, "name"));

		if (name.isEmpty()) {
			throw expectedName();
		}

		if (!Warps.remove(source.getServer(), name)) {
			throw notFound(name);
		}

		source.sendSuccess(() -> Component.literal(Messages.format("warp.del.success", name)), false);
		return 1;
	}

	private static int teleport(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		Features.requireEnabled(Features.warpEnabled(), "warp");

		ServerPlayer player = source.getPlayerOrException();
		String name = HomeInput.nameOf(StringArgumentType.getString(context, "name"));

		if (name.isEmpty()) {
			throw expectedName();
		}

		Home warp = Warps.get(source.getServer(), name);

		if (warp == null) {
			throw notFound(name);
		}

		// 与 /home tp 一致：走统一的"带记录传送"，因此 /warp tp 也能被 /back 退回。
		if (!Teleports.teleportAndRecord(player, warp.point(), source.getServer())) {
			throw new SimpleCommandExceptionType(
				Component.literal(Messages.format("warp.tp.dimension_missing", name))
			).create();
		}

		source.sendSuccess(() -> Component.literal(Messages.format("warp.tp.success", name)), false);
		return 1;
	}

	private static int list(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		Map<String, Home> warps = Warps.all(source.getServer());

		if (warps.isEmpty()) {
			source.sendSuccess(() -> Component.literal(Messages.text("warp.list.empty")), false);
			return 0;
		}

		List<String> names = sortedNames(warps);

		source.sendSuccess(
			() -> Component.literal(Messages.format("warp.list.header", warps.size())),
			false
		);

		for (String name : names) {
			Home warp = warps.get(name);
			String line = warp.description().isEmpty()
				? Messages.format("list.line", name)
				: Messages.format("list.line_with_desc", name, warp.description());

			source.sendSuccess(() -> Component.literal(line), false);
		}

		return names.size();
	}

	private static CommandSyntaxException expectedName() {
		return new SimpleCommandExceptionType(
			Component.literal(Messages.text("warp.error.name_expected"))
		).create();
	}

	private static CommandSyntaxException notFound(String name) {
		return new SimpleCommandExceptionType(
			Component.literal(Messages.format("warp.not_found", name))
		).create();
	}
}
