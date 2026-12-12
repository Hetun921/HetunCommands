package com.hetun.hetuncommands.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import com.hetun.hetuncommands.back.BackPoint;
import com.hetun.hetuncommands.back.BackPoints;
import com.hetun.hetuncommands.util.Features;
import com.hetun.hetuncommands.util.Teleports;

/**
 * /back —— 返回上一次指令传送之前的位置，或者上一次死亡的位置。
 */
public final class BackCommand {
	// 文本直接写在代码里：服务端模组不向原版客户端下发语言文件，
	// 用 translatable 的话客户端只会显示翻译键名，所以这里统一用 literal。
	private static final Component BACK_SUCCESS = Component.literal("已返回上一次的位置");
	private static final Component NO_BACK_POINT_TEXT = Component.literal("没有可以返回的位置");
	private static final Component DIMENSION_MISSING_TEXT = Component.literal("目标维度未被加载，无法返回");

	private static final SimpleCommandExceptionType NO_BACK_POINT = new SimpleCommandExceptionType(NO_BACK_POINT_TEXT);
	private static final SimpleCommandExceptionType DIMENSION_MISSING = new SimpleCommandExceptionType(DIMENSION_MISSING_TEXT);

	private BackCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(
			Commands.literal("back")
				.requires(Commands.hasPermission(Commands.LEVEL_ALL))
				.executes(context -> back(context.getSource()))
		);
	}

	private static int back(CommandSourceStack source) throws CommandSyntaxException {
		// 防御性检查：指令通常在注册阶段就按开关被剔除了，这里兜住"改了配置但没重进世界"的情况。
		Features.requireEnabled(Features.backEnabled(), "back");

		ServerPlayer player = source.getPlayerOrException();
		BackPoint point = BackPoints.get(player);

		if (point == null) {
			throw NO_BACK_POINT.create();
		}

		// 统一走“带记录传送”：/back 自身也是一次传送，
		// 所以传送前的位置会被记下来，下一次 /back 就能回到这里。
		if (!Teleports.teleportAndRecord(player, point, source.getServer())) {
			throw DIMENSION_MISSING.create();
		}

		source.sendSuccess(() -> BACK_SUCCESS, false);
		return 1;
	}
}
