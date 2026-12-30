package com.maniak.mod;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Command chain editor: "+" adds a line, "x" removes it, the small box is the delay in ticks. */
public class GuiMacro extends GuiScreen {
    private static final int ROWS = 7;
    private final BlockPos pos;
    private final List<String> commands = new ArrayList<String>();
    private final List<String> delays = new ArrayList<String>();
    private final List<GuiTextField> fields = new ArrayList<GuiTextField>();
    private int scroll;

    public GuiMacro(BlockPos pos, TileEntity te) {
        this.pos = pos;
        if (te instanceof TileMacro) {
            for (int i = 0; i < ((TileMacro) te).commands.size(); i++) {
                commands.add(((TileMacro) te).commands.get(i));
                delays.add(Integer.toString(((TileMacro) te).delays.get(i)));
            }
        }
        if (commands.isEmpty()) addLine();
    }

    private void addLine() {
        commands.add("");
        delays.add("0");
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        build();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    private void build() {
        buttonList.clear();
        fields.clear();
        int x = width / 2 - 170, y = height / 2 - 100;
        scroll = Math.max(0, Math.min(scroll, commands.size() - ROWS));
        for (int row = 0; row < ROWS && scroll + row < commands.size(); row++) {
            GuiTextField command = new GuiTextField(row * 2, fontRenderer, x + 24, y + 30 + row * 22, 250, 18);
            command.setMaxStringLength(256);
            command.setText(commands.get(scroll + row));
            GuiTextField delay = new GuiTextField(row * 2 + 1, fontRenderer, x + 280, y + 30 + row * 22, 36, 18);
            delay.setMaxStringLength(5);
            delay.setText(delays.get(scroll + row));
            fields.add(command);
            fields.add(delay);
            buttonList.add(new GuiButton(100 + row, x + 320, y + 29 + row * 22, 20, 20, "x"));
        }
        buttonList.add(new GuiButton(0, x, y + 190, 40, 20, "+"));
        buttonList.add(new GuiButton(1, x + 44, y + 190, 30, 20, "\u25b2"));
        buttonList.add(new GuiButton(2, x + 76, y + 190, 30, 20, "\u25bc"));
        buttonList.add(new GuiButton(3, x + 130, y + 190, 100, 20, I18n.format("maniak.macro.save")));
        buttonList.add(new GuiButton(4, x + 240, y + 190, 100, 20, I18n.format("maniak.macro.run")));
    }

    private void read() {
        for (int i = 0; i < fields.size() / 2; i++) {
            commands.set(scroll + i, fields.get(i * 2).getText());
            delays.set(scroll + i, fields.get(i * 2 + 1).getText());
        }
    }

    private void send(boolean run) {
        PacketMacro packet = new PacketMacro();
        packet.pos = pos;
        packet.run = run;
        for (int i = 0; i < commands.size(); i++) {
            packet.commands.add(commands.get(i));
            int delay = 0;
            try {
                delay = Integer.parseInt(delays.get(i).trim());
            } catch (NumberFormatException ignored) {
                // anything else counts as no delay
            }
            packet.delays.add(delay);
        }
        ManiakMod.net.sendToServer(packet);
    }

    @Override
    protected void actionPerformed(GuiButton b) throws IOException {
        read();
        if (b.id == 0 && commands.size() < TileMacro.MAX_LINES) {
            addLine();
            scroll = commands.size() - ROWS;
        }
        if (b.id == 1) scroll--;
        if (b.id == 2) scroll++;
        if (b.id == 3 || b.id == 4) {
            send(b.id == 4);
            mc.displayGuiScreen(null);
            return;
        }
        if (b.id >= 100) {
            commands.remove(scroll + b.id - 100);
            delays.remove(scroll + b.id - 100);
            if (commands.isEmpty()) addLine();
        }
        build();
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        super.keyTyped(c, key);
        for (GuiTextField f : fields) f.textboxKeyTyped(c, key);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        super.mouseClicked(x, y, button);
        for (GuiTextField f : new ArrayList<GuiTextField>(fields)) f.mouseClicked(x, y, button);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        drawDefaultBackground();
        int x = width / 2 - 170, y = height / 2 - 100;
        drawRect(x - 8, y - 4, x + 348, y + 216, 0xF0101014);
        drawRect(x - 8, y - 4, x + 348, y + 14, 0xFFB86A10);
        fontRenderer.drawStringWithShadow(I18n.format("maniak.macro.title", commands.size()), x, y + 1, 0xFFFFFF);
        fontRenderer.drawStringWithShadow(I18n.format("maniak.macro.command"), x + 24, y + 19, 0x999999);
        fontRenderer.drawStringWithShadow(I18n.format("maniak.macro.delay"), x + 280, y + 19, 0x999999);
        for (int row = 0; row < fields.size() / 2; row++) {
            fontRenderer.drawStringWithShadow(Integer.toString(scroll + row + 1), x, y + 35 + row * 22, 0xFFB040);
        }
        for (GuiTextField f : fields) f.drawTextBox();
        super.drawScreen(mouseX, mouseY, partial);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
