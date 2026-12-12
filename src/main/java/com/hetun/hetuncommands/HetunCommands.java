package com.hetun.hetuncommands;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.resources.Identifier;

import com.hetun.hetuncommands.back.BackPoints;
import com.hetun.hetuncommands.command.BackCommand;
import com.hetun.hetuncommands.command.HomeCommand;
import com.hetun.hetuncommands.command.SettingsCommand;
import com.hetun.hetuncommands.command.WarpCommand;
import com.hetun.hetuncommands.config.HetunConfig;
import com.hetun.hetuncommands.home.Homes;
import com.hetun.hetuncommands.util.Features;
import com.hetun.hetuncommands.warp.Warps;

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
		// 先读配置：后面的指令注册与死亡记录都要看开关。
		HetunConfig.load();

		// 触发存档数据（AttachmentType）的注册，必须在玩家数据/世界数据加载前完成。
		BackPoints.init();
		Homes.init();
		Warps.init();

		// 注册指令：/back、/home、/warp、/hetuncommands
		// 注意：命令树里只用原版参数类型（见各指令里的 greedyString / word），
		// 不注册自定义参数类型——否则命令树下发时原版客户端无法解码，一进服就会被踢。
		//
		// 四条指令一律注册，功能开关写在节点的 requires 里（Features.visible）：
		// 这样用 /hetuncommands 或 ModMenu 改完设置、重发一次命令树就立刻生效，
		// 不必重进世界或重启服务器。直接手改配置文件仍需重启（那次不会触发重发）。
		CommandRegistrationCallback.EVENT.register(
			(dispatcher, registryAccess, environment) -> {
				BackCommand.register(dispatcher);
				HomeCommand.register(dispatcher);
				WarpCommand.register(dispatcher);
				SettingsCommand.register(dispatcher);
			}
		);

		LOGGER.info("HetunCommands loaded: {} are ready.", enabledCommands());
	}

	/** 启动日志里列出实际启用了哪些功能，部署后一眼就能确认配置是否按预期生效。 */
	private static String enabledCommands() {
		List<String> names = new ArrayList<>();

		if (Features.backEnabled()) {
			names.add("/back");
		}

		if (Features.homeEnabled()) {
			names.add("/home");
		}

		if (Features.warpEnabled()) {
			names.add("/warp");
		}

		names.add(SettingsCommand.label());

		return String.join("、", names);
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
