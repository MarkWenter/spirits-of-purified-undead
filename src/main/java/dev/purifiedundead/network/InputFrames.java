package dev.purifiedundead.network;

import io.netty.buffer.ByteBuf;

/** Bounded client intents. Each decoder receives one loader-framed message body. */
final class InputFrames {
    private InputFrames() {}

    static boolean empty(ByteBuf in) {
        if (!in.isReadable()) return true;
        in.skipBytes(in.readableBytes());
        return false;
    }

    // All current actions have a one-byte VarInt ordinal. Unknown actions have no effect.
    static int action(ByteBuf in, int choices) {
        if (in.readableBytes() != 1) {
            empty(in);
            return -1;
        }
        int ordinal = in.readUnsignedByte();
        return ordinal < choices ? ordinal : -1;
    }

    // Only non-negative prediction IDs are valid. Bound the read before touching the buffer.
    static int shot(ByteBuf in) {
        int length = in.readableBytes();
        if (length < 1 || length > 5) {
            empty(in);
            return -1;
        }
        int value = 0;
        for (int i = 0; i < length; i++) {
            int b = in.readUnsignedByte();
            if (i == 4 && b > 7) return -1;
            value |= (b & 127) << (7 * i);
            if (b < 128) return empty(in) && (i == 0 || b != 0) ? value : -1;
        }
        return -1;
    }
}
