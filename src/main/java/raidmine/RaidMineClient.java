package raidmine;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class RaidMineClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.raidmine.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.raidmine"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new RaidScreen());
            }
        });

        // Маленький HUD: что идёт прямо сейчас
        HudRenderCallback.EVENT.register((ctx, tickDelta) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.options.hudHidden || mc.currentScreen != null || mc.player == null) return;
            RaidData.refresh(false);
            long now = System.currentTimeMillis();
            int y = 4, shown = 0;
            ctx.drawTextWithShadow(mc.textRenderer, Text.literal("§6RaidMine §7(Right Shift)"), 4, y, 0xFFFFFF);
            y += 11;
            for (RaidData.Act a : RaidData.acts) {
                RaidData.State st = a.state(now);
                if (!st.live() || shown >= 5) continue;
                String srv = RaidData.servers.stream().filter(s -> s.id().equals(a.server()))
                        .map(RaidData.Srv::name).findFirst().orElse(a.server());
                ctx.drawTextWithShadow(mc.textRenderer,
                        Text.literal("§a● §f" + a.name() + " §7(" + srv + ") §a" + RaidData.fmt(st.left())), 4, y, 0xFFFFFF);
                y += 10;
                shown++;
            }
        });
    }
}
