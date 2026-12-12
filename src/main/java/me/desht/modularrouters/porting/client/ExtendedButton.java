package me.desht.modularrouters.porting.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Small source-compatible facade for NeoForge's ExtendedButton constructor. */
public class ExtendedButton extends Button {
    public ExtendedButton(int x, int y, int width, int height, Component message, OnPress onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
    }
}
