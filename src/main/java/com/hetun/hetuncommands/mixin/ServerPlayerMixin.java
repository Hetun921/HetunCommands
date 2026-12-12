package com.hetun.hetuncommands.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

import com.hetun.hetuncommands.back.BackPoints;
import com.hetun.hetuncommands.config.HetunConfig;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 玩家死亡时把死亡地点写入返回点（只保留最后一次死亡）。
 * <p>
 * 配置项 {@code backRecordDeath} 为 false 时不记录：此时 /back 只会回到指令传送前的位置，
 * 不会把玩家送回死亡地点。
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
	@Inject(method = "die(Lnet/minecraft/world/damagesource/DamageSource;)V", at = @At("HEAD"))
	private void hetuncommands$rememberDeathPoint(DamageSource source, CallbackInfo info) {
		if (!HetunConfig.get().backRecordDeath) {
			return;
		}

		BackPoints.remember((ServerPlayer) (Object) this);
	}
}
