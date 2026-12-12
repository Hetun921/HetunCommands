package com.hetun.hetuncommands.util;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import net.minecraft.network.chat.Component;

import com.hetun.hetuncommands.config.HetunConfig;

/**
 * 配置开关的集中读取点，避免各处直接摸 {@link HetunConfig} 的字段。
 * <p>
 * 开关决定的是"指令是否注册"，注册发生在服务器启动时，所以改配置后需要重新进入世界
 * （单人）或重启服务器（专用服）才会生效。执行期再查一次只是防御性的兜底。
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
				Component.literal("指令 /" + commandName + " 已在配置文件 config/hetuncommands.json 中禁用")
			).create();
		}
	}
}
