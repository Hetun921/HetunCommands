package com.hetun.hetuncommands.warp;

import java.util.HashMap;
import java.util.Map;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import com.hetun.hetuncommands.HetunCommands;
import com.hetun.hetuncommands.home.Home;

/**
 * 公共传送点：整个服务器共用一份，任何玩家都能传过去。
 * <p>
 * 与 {@code Homes}（挂在玩家实体上、按玩家隔离）不同，这里的数据挂在<b>主世界</b>这一层的
 * {@link ServerLevel} 上：它属于世界，不属于某个玩家，因此天然是服务器级的公共数据，
 * 且随世界存档一起保存（Fabric 用 {@code AttachmentSavedData} 托管关卡上的持久化 Attachment）。
 * <p>
 * 元素类型直接复用 {@link Home}——「命名点 + 可选描述」的结构和 home 完全一致，
 * 再造一个同构的 record 只会多出一份 Codec，没有收益。
 */
public final class Warps {
	private static final Codec<Map<String, Home>> CODEC = Codec.unboundedMap(Codec.STRING, Home.CODEC);

	public static final AttachmentType<Map<String, Home>> WARPS = AttachmentRegistry.create(
		HetunCommands.id("warps"),
		builder -> builder.persistent(CODEC)
	);

	private Warps() {
	}

	/** 触发本类静态初始化，从而完成 AttachmentType 的注册。 */
	public static void init() {
	}

	/**
	 * 数据宿主：固定放在主世界。
	 * 传送点自己记录维度，所以存在主世界也能跨维度传送，不必按维度分散存放。
	 */
	private static ServerLevel host(MinecraftServer server) {
		return server.overworld();
	}

	public static Map<String, Home> all(MinecraftServer server) {
		if (server == null) {
			return Map.of();
		}

		Map<String, Home> warps = host(server).getAttached(WARPS);
		return warps == null ? Map.of() : warps;
	}

	public static Home get(MinecraftServer server, String name) {
		return all(server).get(name);
	}

	public static boolean exists(MinecraftServer server, String name) {
		return all(server).containsKey(name);
	}

	/** 写入（不存在则新建，已存在则覆盖）。整体替换为不可变副本，理由同 {@code Homes}。 */
	public static void put(MinecraftServer server, String name, Home warp) {
		Map<String, Home> next = new HashMap<>(all(server));
		next.put(name, warp);
		host(server).setAttached(WARPS, Map.copyOf(next));
	}

	/** 删除，返回是否真的删掉了。 */
	public static boolean remove(MinecraftServer server, String name) {
		Map<String, Home> current = all(server);

		if (!current.containsKey(name)) {
			return false;
		}

		Map<String, Home> next = new HashMap<>(current);
		next.remove(name);
		host(server).setAttached(WARPS, Map.copyOf(next));
		return true;
	}
}
