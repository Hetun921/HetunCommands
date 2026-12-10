package com.hetun.hetuncommands.home;

import java.util.HashMap;
import java.util.Map;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import com.hetun.hetuncommands.HetunCommands;

/**
 * 每个玩家的传送点表：名称 -> 传送点。
 * 随玩家存档持久化，死亡重生后保留（同一玩家的传送点不会因死亡丢失）。
 */
public final class Homes {
	private static final Codec<Map<String, Home>> CODEC = Codec.unboundedMap(Codec.STRING, Home.CODEC);

	public static final AttachmentType<Map<String, Home>> HOMES = AttachmentRegistry.create(
		Identifier.fromNamespaceAndPath(HetunCommands.MOD_ID, "homes"),
		builder -> builder.persistent(CODEC).copyOnDeath()
	);

	private Homes() {
	}

	/** 触发本类静态初始化，从而完成 AttachmentType 的注册。 */
	public static void init() {
	}

	public static Map<String, Home> all(ServerPlayer player) {
		Map<String, Home> homes = player.getAttached(HOMES);
		return homes == null ? Map.of() : homes;
	}

	public static Home get(ServerPlayer player, String name) {
		return all(player).get(name);
	}

	public static boolean exists(ServerPlayer player, String name) {
		return all(player).containsKey(name);
	}

	/** 写入（不存在则新建，已存在则覆盖）。始终写入不可变副本，避免共享可变状态。 */
	public static void put(ServerPlayer player, String name, Home home) {
		Map<String, Home> next = new HashMap<>(all(player));
		next.put(name, home);
		player.setAttached(HOMES, Map.copyOf(next));
	}

	/** 删除，返回是否真的删掉了。 */
	public static boolean remove(ServerPlayer player, String name) {
		Map<String, Home> current = all(player);

		if (!current.containsKey(name)) {
			return false;
		}

		Map<String, Home> next = new HashMap<>(current);
		next.remove(name);
		player.setAttached(HOMES, Map.copyOf(next));
		return true;
	}
}
