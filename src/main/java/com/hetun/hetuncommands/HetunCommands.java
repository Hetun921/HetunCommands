package com.hetun.hetuncommands;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.resources.Identifier;

import com.hetun.hetuncommands.back.BackPoints;
import com.hetun.hetuncommands.command.BackCommand;
import com.hetun.hetuncommands.command.HomeCommand;
import com.hetun.hetuncommands.home.Homes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HetunCommands implements ModInitializer {
	public static final String MOD_ID = "hetuncommands";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// 触发存档数据（AttachmentType）的注册，必须在玩家数据加载前完成。
		BackPoints.init();
		Homes.init();

		// 注册指令：/back、/home
		// 注意：命令树里只用原版参数类型（见 HomeCommand 里的 greedyString），
		// 不注册自定义参数类型——否则命令树下发时原版客户端无法解码，一进服就会被踢。
		// 注册指令：/back、/home
		CommandRegistrationCallback.EVENT.register(
			(dispatcher, registryAccess, environment) -> {
				BackCommand.register(dispatcher);
				HomeCommand.register(dispatcher);
			}
		);

		LOGGER.info("HetunCommands loaded: /back and /home are ready.");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
