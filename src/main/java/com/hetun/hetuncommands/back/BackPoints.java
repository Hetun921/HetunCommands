package com.hetun.hetuncommands.back;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import com.hetun.hetuncommands.HetunCommands;

/**
 * 每个玩家身上只保存一个"返回点"。
 * 被指令传送前、执行 /back 前、死亡时都会覆盖它，所以永远是"最后一次"的那个位置。
 * 数据会随玩家存档持久化，死亡重生后也会被复制到新玩家实体上。
 */
public final class BackPoints {
	public static final AttachmentType<BackPoint> BACK_POINT = AttachmentRegistry.create(
		Identifier.fromNamespaceAndPath(HetunCommands.MOD_ID, "back_point"),
		builder -> builder.persistent(BackPoint.CODEC).copyOnDeath()
	);

	private BackPoints() {
	}

	/** 触发本类静态初始化，从而完成 AttachmentType 的注册。 */
	public static void init() {
	}

	/** 以实体当前的位置/朝向构造一个返回点。 */
	public static BackPoint at(Entity entity) {
		return new BackPoint(
			entity.level().dimension(),
			entity.getX(),
			entity.getY(),
			entity.getZ(),
			entity.getYRot(),
			entity.getXRot()
		);
	}

	public static BackPoint get(ServerPlayer player) {
		return player.getAttached(BACK_POINT);
	}

	/** 覆盖返回点，最后一次写入的生效。 */
	public static void set(ServerPlayer player, BackPoint point) {
		player.setAttached(BACK_POINT, point);
	}

	/** 记录玩家此刻的位置。 */
	public static void remember(ServerPlayer player) {
		set(player, at(player));
	}
}
