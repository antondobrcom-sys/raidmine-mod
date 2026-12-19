package raidmine;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Меню ивентов и шахт. Открывается и закрывается по Right Shift. */
public class RaidScreen extends Screen {
    private int scroll = 0;
    private int contentH = 0;

    public RaidScreen() {
        super(Text.literal("RaidMine"));
    }

    @Override
    protected void init() {
        RaidData.refresh(true);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double amount) {
        int view = height - 70;
        int max = Math.max(0, contentH - view);
        scroll = (int) Math.max(0, Math.min(max, scroll - amount * 14));
        return true;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta); // фон
        RaidData.refresh(false);
        long now = System.currentTimeMillis();

        int w = Math.min(width - 30, 440);
        int x = (width - w) / 2;
        int top = 30, bottom = height - 30;
        ctx.fill(x - 8, 10, x + w + 8, height - 10, 0xCC10141B);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("§6RAID§cMINE §f· ивенты и шахты"), width / 2, 16, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("§7Right Shift — закрыть · колесо — прокрутка"), width / 2, height - 22, 0xFFFFFF);

        if (RaidData.error != null && RaidData.servers.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("§c" + RaidData.error), width / 2, top + 20, 0xFFFFFF);
            return;
        }

        ctx.enableScissor(x, top, x + w, bottom);
        int y = top - scroll;
        int start = y;
        for (RaidData.Srv s : RaidData.servers) {
            ctx.drawTextWithShadow(textRenderer, Text.literal("§e" + s.name() + " §7" + s.online() + "/" + s.max()), x, y, 0xFFFFFF);
            y += 13;
            List<RaidData.Act> list = new ArrayList<>();
            for (RaidData.Act a : RaidData.acts) if (a.server().equals(s.id())) list.add(a);
            list.sort((p, q) -> {
                RaidData.State a = p.state(now), b = q.state(now);
                if (a.live() != b.live()) return a.live() ? -1 : 1;
                return Long.compare(a.left(), b.left());
            });
            if (list.isEmpty()) {
                ctx.drawTextWithShadow(textRenderer, Text.literal("§8нет ивентов"), x + 6, y, 0xFFFFFF);
                y += 12;
            }
            for (RaidData.Act a : list) {
                RaidData.State st = a.state(now);
                ctx.fill(x, y - 2, x + w, y + 20, 0x66222B38);
                String tag = a.type().equals("event") ? "§d[ИВЕНТ]" : "§b[ШАХТА]";
                ctx.drawTextWithShadow(textRenderer, Text.literal(tag + " §f" + a.name()), x + 5, y, 0xFFFFFF);
                String t = st.live() ? "§a● идёт " + RaidData.fmt(st.left()) : "§7через §f" + RaidData.fmt(st.left());
                ctx.drawTextWithShadow(textRenderer, Text.literal(t), x + w - 5 - textRenderer.getWidth(t.replaceAll("§.", "")), y, 0xFFFFFF);
                if (st.live()) {
                    ctx.fill(x + 5, y + 12, x + w - 5, y + 15, 0xFF2A3140);
                    ctx.fill(x + 5, y + 12, x + 5 + (int) ((w - 10) * st.frac()), y + 15, 0xFF3DDC84);
                }
                y += 25;
            }
            y += 6;
        }
        contentH = y - start;
        ctx.disableScissor();
    }
}
