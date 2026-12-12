package com.hetun.hetuncommands.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

import com.hetun.hetuncommands.config.Setting;
import com.hetun.hetuncommands.util.CommandTree;
import com.hetun.hetuncommands.util.Messages;

/**
 * ModMenu 里的设置界面。
 * <p>
 * 直接继承原版的 {@link OptionsSubScreen}：标题栏、可滚动内容区、底部"完成"按钮都由原版处理，
 * 省掉自己对着 26.3 新的 render-state 模型画背景和布局。选项本身用普通按钮自定义文案，
 * 不引入 Cloth Config 之类的额外模组依赖。
 * <p>
 * 选项清单不在这里另写一遍，而是遍历 {@link Setting}：与 {@code /hetuncommands} 用的是同一份定义，
 * 所以以后加设置项只要动那个枚举 + 文案，界面和指令同时跟上，不会一边有、一边没有。
 * <p>
 * 每次改动都立即写回 {@code config/hetuncommands.json}，并重发一次命令树（单机时客户端与内置服务器
 * 共用一个 JVM，改的就是服务器正在用的那份配置），因此不需要"保存"按钮，也不用重进世界。
 * <p>
 * 界面文字与指令提示共用同一份 {@code assets/hetuncommands/messages.json}，
 * 这里只引用键名。本界面只在装了模组的客户端里出现，但同样走 {@code literal}，
 * 与其余文本保持同一条渲染路径。
 */
public class HetunConfigScreen extends OptionsSubScreen {
	private static final int OPTION_WIDTH = 310;

	public HetunConfigScreen(Screen parent) {
		super(parent, Minecraft.getInstance().options, Component.literal(Messages.text("screen.title")));
	}

	@Override
	protected void addOptions() {
		for (Setting setting : Setting.values()) {
			this.list.addBig(optionButton(setting));
		}

		this.list.addHeader(Component.literal(Messages.text("screen.header.permission_scope")));
	}

	/** 一个设置一个按钮：布尔项点一下翻转，等级项点一下 +1（到顶回到 0）。 */
	private static Button optionButton(Setting setting) {
		return Button.builder(Component.literal(setting.optionLabel()), button -> {
			setting.advance();
			button.setMessage(Component.literal(setting.optionLabel()));
			resendCommandTree();
		}).width(OPTION_WIDTH).build();
	}

	/**
	 * 让开关立即反映到 Tab 补全与指令可用性上。
	 * <p>
	 * 只有单机存档拿得到内置服务器；连别人服务器时这里是 null，改的只是本机配置
	 * （客户端设置影响不到服务器，这一点与之前一致）。投递到服务器线程执行，避免跨线程改命令树。
	 */
	private static void resendCommandTree() {
		MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();

		if (server != null) {
			server.execute(() -> CommandTree.resend(server));
		}
	}
}
