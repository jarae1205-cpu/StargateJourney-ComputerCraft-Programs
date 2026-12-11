package net.stargatenox.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.stargatenox.StargateBlockEntity;
import net.stargatenox.StargateNox;
import net.stargatenox.net.GateActionMsg;
import net.stargatenox.net.Network;
import net.stargatenox.net.OpenDialScreenMsg;

public class DialScreen extends Screen {
    static final ResourceLocation GLYPHS = StargateNox.id("textures/entity/gate_glyphs.png");
    private static final int PER_PAGE = 5;
    private static final int PANEL_W = 320;
    private static final int PANEL_H = 232;
    private final OpenDialScreenMsg msg;
    private int page;

    public DialScreen(OpenDialScreenMsg msg) {
        super(Component.literal("Stargate"));
        this.msg = msg;
    }

    private int left() {
        return (this.width - 320) / 2;
    }

    private int top() {
        return (this.height - 232) / 2;
    }

    protected void init() {
        this.clearWidgets();
        int x = this.left();
        int y = this.top();
        boolean idle = this.msg.state() == StargateBlockEntity.State.IDLE.ordinal();
        List<OpenDialScreenMsg.Dest> dests = this.msg.destinations();
        int pages = Math.max(1, (dests.size() + 5 - 1) / 5);
        this.page = Math.min(this.page, pages - 1);

        for (int i = 0; i < 5; i++) {
            int idx = this.page * 5 + i;
            if (idx >= dests.size()) {
                break;
            }

            OpenDialScreenMsg.Dest d = dests.get(idx);
            String where = d.distance() >= 0 ? d.distance() + " blocks away" : d.dimension();
            Button b = Button.builder(Component.literal(d.name() + "  (" + where + ")"), btn -> this.dial(d)).bounds(x + 12, y + 82 + i * 24, 196, 20).build();
            b.active = idle;
            this.addRenderableWidget(b);
        }

        if (pages > 1) {
            this.addRenderableWidget(Button.builder(Component.literal("<"), bx -> {
                this.page = (this.page + pages - 1) % pages;
                this.init();
            }).bounds(x + 12, y + 204, 20, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal(">"), bx -> {
                this.page = (this.page + 1) % pages;
                this.init();
            }).bounds(x + 36, y + 204, 20, 20).build());
        }

        Button close = Button.builder(Component.literal("Close wormhole"), bx -> {
            Network.CHANNEL.sendToServer(new GateActionMsg(this.msg.pos(), 1, ""));
            this.onClose();
        }).bounds(x + 120, y + 204, 110, 20).build();
        close.active = !idle;
        this.addRenderableWidget(close);
        this.addRenderableWidget(Button.builder(Component.literal("Done"), bx -> this.onClose()).bounds(x + 236, y + 204, 72, 20).build());
        if (this.msg.iris() != 0) {
            boolean shut = this.msg.iris() == 2;
            String label = this.msg.shield() ? (shut ? "Lower shield" : "Raise shield") : (shut ? "Open iris" : "Close iris");
            this.addRenderableWidget(
                Button.builder(Component.literal(label), bx -> Network.CHANNEL.sendToServer(new GateActionMsg(this.msg.pos(), 2, "")))
                    .bounds(x + 320 - 12 - 84, y + 40, 84, 20)
                    .build()
            );
        }
    }

    private void dial(OpenDialScreenMsg.Dest d) {
        Network.CHANNEL.sendToServer(new GateActionMsg(this.msg.pos(), 0, d.key()));
        this.onClose();
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int x = this.left();
        int y = this.top();
        g.fill(x, y, x + 320, y + 232, -535290844);
        g.fill(x, y, x + 320, y + 1, -9799015);
        g.fill(x, y + 232 - 1, x + 320, y + 232, -9799015);
        g.drawCenteredString(this.font, Component.literal("STARGATE  -  " + this.msg.name()), x + 160, y + 8, -1527744);
        g.drawString(this.font, "This gate's address:", x + 12, y + 24, -4668200);
        drawAddress(g, this.msg.address(), x + 120, y + 20, 16);
        g.drawString(this.font, this.msg.typeName(), x + 320 - 12 - this.font.width(this.msg.typeName()), y + 24, -8351576);
        g.drawString(this.font, this.msg.status(), x + 12, y + 46, this.msg.state() == 0 ? -7348081 : -12192);
        if (this.msg.iris() == 2) {
            g.drawString(this.font, this.msg.shield() ? "Shield is up" : "Iris is closed", x + 12, y + 56, -32656);
        }

        if (this.msg.destinations().isEmpty()) {
            g.drawString(this.font, "No other Stargates yet.", x + 12, y + 86, -3092272);
            g.drawString(this.font, "Build a second Stargate to dial it!", x + 12, y + 100, -3092272);
        } else {
            g.drawString(this.font, this.msg.state() == 0 ? "Pick a Stargate to dial:" : "Close the wormhole to dial somewhere else.", x + 12, y + 66, -4668200);

            for (int i = 0; i < 5; i++) {
                int idx = this.page * 5 + i;
                if (idx >= this.msg.destinations().size()) {
                    break;
                }

                drawAddress(g, this.msg.destinations().get(idx).address(), x + 214, y + 84 + i * 24, 15);
            }
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private static void drawAddress(GuiGraphics g, int[] address, int x, int y, int size) {
        for (int i = 0; i < address.length; i++) {
            int glyph = address[i];
            int u = glyph % 8 * 32;
            int v = glyph / 8 * 32;
            g.blit(GLYPHS, x + i * (size + 1), y, size, size, (float)u, (float)v, 32, 32, 256, 256);
        }
    }

    public boolean isPauseScreen() {
        return false;
    }
}
