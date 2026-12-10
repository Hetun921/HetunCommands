package com.hetun.hetuncommands.util;

import java.util.Set;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.Vec3;

import com.hetun.hetuncommands.back.BackPoint;
import com.hetun.hetuncommands.back.BackPoints;

/**
 * 统一的“带记录传送”：先记住玩家当前位置（供 /back 使用），再传送到目标点。
 * /back 与 /home tp 都走这里，保证两者都会被 /back 记录。
 */
public final class Teleports {
	private Teleports() {
	}

	/**
	 * @return 目标维度未加载时返回 false，此时不会发生任何传送、也不会改动返回点。
	 */
	public static boolean teleportAndRecord(ServerPlayer player, BackPoint point, MinecraftServer server) {
		ServerLevel level = server.getLevel(point.dimension());

		if (level == null) {
			return false;
		}

		BackPoints.remember(player);
		player.teleportTo(level, point.x(), point.y(), point.z(), Set.of(), point.yRot(), point.xRot(), true);

		if (!player.isFallFlying()) {
			player.setDeltaMovement(Vec3.ZERO);
			player.setOnGround(true);
		}

		player.resetFallDistance();
		return true;
	}
}
