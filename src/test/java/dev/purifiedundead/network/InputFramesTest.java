package dev.purifiedundead.network;

import static org.junit.jupiter.api.Assertions.*;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import org.junit.jupiter.api.Test;

class InputFramesTest {
    @Test
    void movementOnlyAcceptsKnownCompleteActions() {
        ByteBuf buffer = Unpooled.buffer();
        try {
            int count = GuardianActionPacket.Action.values().length;
            for (int id = 0; id < 256; id++) {
                assertEquals(
                        id < count ? id : -1,
                        InputFrames.action(buffer.clear().writeByte(id), count));
            }
            assertEquals(-1, InputFrames.action(buffer.clear(), count));
            assertEquals(-1, InputFrames.action(buffer.clear().writeShort(0), count));
            assertFalse(buffer.isReadable());
            assertFalse(InputFrames.empty(buffer.clear().writeByte(0)));
            assertTrue(InputFrames.empty(buffer));
        } finally {
            buffer.release();
        }
    }

    @Test
    void predictionPreservesOnlyCompleteNonnegativeIds() {
        ByteBuf buf = Unpooled.buffer();
        try {
            for (int value :
                    new int[] {0, 1, 127, 128, 16383, 16384, 1 << 21, 1 << 28, Integer.MAX_VALUE}) {
                buf.clear();
                int remaining = value;
                while (remaining >= 128) {
                    buf.writeByte(128 | (remaining & 127));
                    remaining >>>= 7;
                }
                buf.writeByte(remaining);
                assertEquals(value, InputFrames.shot(buf));
            }
            for (int[] invalid :
                    new int[][] {
                        {},
                        {128},
                        {128, 0},
                        {1, 1},
                        {128, 128, 128, 128, 8},
                        {255, 255, 255, 255, 255},
                        {0, 0, 0, 0, 0, 0}
                    }) {
                buf.clear();
                for (int n : invalid) buf.writeByte(n);
                assertEquals(-1, InputFrames.shot(buf));
                assertFalse(buf.isReadable());
            }
        } finally {
            buf.release();
        }
    }
}
