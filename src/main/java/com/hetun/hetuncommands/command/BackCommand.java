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
import com.hetun.hetuncommands.util.Messages;
import com.hetun.hetuncommands.util.Teleports;

/**
 * /back —— 返回上一次指令传送之前的位置，或者上一次死亡的位置。
 * <p>
 * 提示文字存放在 {@code assets/hetuncommands/messages.json}，代码里只引用键名。
 * 发出时仍然包成 {@link Component#literal}（即服务端已解析的明文），
 * 这样未装模组的原版客户端也能看到正常中文，而不是翻译键名。
 */
public final class BackCommand {
	private BackCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(
			Commands.literal("back")
				// 开关写进 requires：关掉后客户端连这条指令都看不见，重发命令树即刻生效。
				.requires(source -> Features.visible(Features.backEnabled(), source))
				.executes(context -> back(context.getSource()))
		);
	}

	private static int back(CommandSourceStack source) throws CommandSyntaxException {
		// 防御性检查：指令通常在注册阶段就按开关被剔除了，这里兜住"改了配置但没重进世界"的情况。
		Features.requireEnabled(Features.backEnabled(), "back");

		ServerPlayer player = source.getPlayerOrException();
		BackPoint point = BackPoints.get(player);

		if (point == null) {
			throw noBackPoint();
		}

		// 统一走“带记录传送”：/back 自身也是一次传送，
		// 所以传送前的位置会被记下来，下一次 /back 就能回到这里。
		if (!Teleports.teleportAndRecord(player, point, source.getServer())) {
			throw dimensionMissing();
		}

		source.sendSuccess(() -> Component.literal(Messages.text("back.success")), false);
		return 1;
	}

	private static CommandSyntaxException noBackPoint() {
		return new SimpleCommandExceptionType(Component.literal(Messages.text("back.no_point"))).create();
	}

	private static CommandSyntaxException dimensionMissing() {
		return new SimpleCommandExceptionType(Component.literal(Messages.text("back.dimension_missing"))).create();
	}
}
