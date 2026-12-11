package me.desht.modularrouters.porting.network.codec;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;

public final class NeoForgeStreamCodecs {
    private NeoForgeStreamCodecs() {
    }

    public static <B extends ByteBuf, E extends Enum<E>> StreamCodec<B, E> enumCodec(Class<E> enumClass) {
        E[] constants = enumClass.getEnumConstants();
        return new StreamCodec<>() {
            @Override
            public E decode(B buf) {
                int id = net.minecraft.network.VarInt.read(buf);
                if (id < 0 || id >= constants.length) {
                    throw new IllegalArgumentException("Invalid enum id " + id + " for " + enumClass.getName());
                }
                return constants[id];
            }

            @Override
            public void encode(B buf, E value) {
                net.minecraft.network.VarInt.write(buf, value.ordinal());
            }
        };
    }
}
