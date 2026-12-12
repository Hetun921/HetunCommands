package com.hetun.hetuncommands.util;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;

import com.hetun.hetuncommands.config.HetunConfig;

/**
 * 配置开关的集中读取点，避免各处直接摸 {@link HetunConfig} 的字段。
 * <p>
 * 开关不再决定"指令是否注册"：四条指令始终注册，开关写在节点的 {@code requires} 里，
 * 因此改完设置只要重发一次命令树（{@link CommandTree#resend}）就能立刻生效。
 * 代价是执行路径上还要再查一次（{@link #requireEnabled}）——客户端可能还拿着旧树，
 * 那时给出"已在配置文件中禁用"比"未知的指令"更说得清。
 * <p>
 * 直接手改 {@code config/hetuncommands.json} 不经过这里，仍需重进世界（单人）或重启服务器（专用服）。
 */
public final class Features {
	private Features() {
	}

	public static boolean backEnabled() {
		return HetunConfig.get().enableBack;
	}

	public static boolean homeEnabled() {
		return HetunConfig.get().enableHome;
	}

	public static boolean warpEnabled() {
		return HetunConfig.get().enableWarp;
	}

	/** 死亡时是否记录返回点。 */
	public static boolean deathRecordEnabled() {
		return HetunConfig.get().backRecordDeath;
	}

	/** 执行期兜底：功能被关掉时给出明确提示，而不是让指令凭空消失。 */
	public static void requireEnabled(boolean enabled, String commandName) throws CommandSyntaxException {
		if (!enabled) {
			throw new SimpleCommandExceptionType(
				Component.literal(Messages.format("command.disabled", commandName))
			).create();
		}
	}

	/**
	 * 命令树可见性：开关 + 原版"人人可用"判定。
	 * <p>
	 * 这个谓词写在节点的 {@code requires} 上，既决定客户端能不能看见这条指令，
	 * 也决定服务端解析时认不认它——因此改成 {@code /hetuncommands} 或 ModMenu 改完设置后，
	 * 只要重发一次命令树（{@link CommandTree#resend}），关闭的指令立刻从 Tab 里消失，
	 * 重新打开的指令立刻出现，不需要重进世界或重启服务器。
	 */
	public static boolean visible(boolean enabled, CommandSourceStack source) {
		if (!enabled) {
			return false;
		}

		PermissionSet permissions = source.permissions();

		return permissions != null
			&& permissions.hasPermission(new Permission.HasCommandLevel(PermissionLevel.byId(0)));
	}
}
