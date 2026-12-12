package com.hetun.hetuncommands.util;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * 重发命令树。
 * <p>
 * 开关类配置（{@code enableBack} / {@code enableHome} / {@code enableWarp}）不是"执行时拦截"，
 * 而是写在节点 {@code requires} 里——{@code requires} 同时决定客户端<b>看不看得见</b>这条指令
 * （原版 {@code Commands.sendCommands} 会按玩家权限过滤整棵树）。
 * <p>
 * 所以改完开关必须把新树重新发一遍，否则客户端还拿着旧树，Tab 补全里照旧有已关闭的指令。
 * 这与原版 {@code /reload} 的做法一致：改完 dispatcher 后逐玩家 {@code sendCommands}。
 */
public final class CommandTree {
	private CommandTree() {
	}

	/** 把当前命令树重发给所有在线玩家。服务端可能为 null（客户端还没进世界），直接跳过。 */
	public static void resend(MinecraftServer server) {
		if (server == null) {
			return;
		}

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			server.getCommands().sendCommands(player);
		}
	}
}
