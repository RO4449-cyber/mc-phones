package com.isacc.phone.paper;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import org.jetbrains.annotations.Nullable;

/**
 * Exact wire-compatible reader/writer matching Minecraft's FriendlyByteBuf.
 */
public final class PacketBuf {
    private final ByteArrayOutputStream outBytes;
    private final DataOutputStream out;
    private final DataInputStream in;

    public PacketBuf() {
        this.outBytes = new ByteArrayOutputStream(256);
        this.out = new DataOutputStream(this.outBytes);
        this.in = null;
    }

    public PacketBuf(byte[] data) {
        this.outBytes = null;
        this.out = null;
        this.in = new DataInputStream(new ByteArrayInputStream(data));
    }

    public byte[] toByteArray() {
        return this.outBytes.toByteArray();
    }

    public void writeBoolean(boolean v) {
        try {
            this.out.writeBoolean(v);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean readBoolean() {
        try {
            return this.in.readBoolean();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public void writeByte(int v) {
        try {
            this.out.writeByte(v);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public byte readByte() {
        try {
            return this.in.readByte();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public void writeInt(int v) {
        try {
            this.out.writeInt(v);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public int readInt() {
        try {
            return this.in.readInt();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public void writeLong(long v) {
        try {
            this.out.writeLong(v);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public long readLong() {
        try {
            return this.in.readLong();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public void writeVarInt(int value) {
        try {
            while ((value & ~0x7F) != 0) {
                this.out.writeByte((value & 0x7F) | 0x80);
                value >>>= 7;
            }
            this.out.writeByte(value);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public int readVarInt() {
        try {
            int result = 0;
            int shift = 0;
            byte b;
            do {
                b = this.in.readByte();
                result |= (b & 0x7F) << shift;
                shift += 7;
                if (shift > 35) {
                    throw new IllegalArgumentException("VarInt too big");
                }
            } while ((b & 0x80) != 0);
            return result;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public void writeVarLong(long value) {
        try {
            while ((value & ~0x7FL) != 0L) {
                this.out.writeByte((int)((value & 0x7FL) | 0x80L));
                value >>>= 7;
            }
            this.out.writeByte((int)value);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public void writeUtf(String s, int maxLen) {
        String safe = s == null ? "" : s;
        if (safe.length() > maxLen) {
            safe = safe.substring(0, maxLen);
        }
        byte[] bytes = safe.getBytes(StandardCharsets.UTF_8);
        writeVarInt(bytes.length);
        try {
            this.out.write(bytes);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public String readUtf(int maxLen) {
        int byteLen = readVarInt();
        if (byteLen < 0 || byteLen > maxLen * 4) {
            throw new IllegalArgumentException("UTF string too long: " + byteLen);
        }
        byte[] bytes = new byte[byteLen];
        try {
            this.in.readFully(bytes);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        String s = new String(bytes, StandardCharsets.UTF_8);
        return s.length() > maxLen ? s.substring(0, maxLen) : s;
    }

    public void writeOptUtf(@Nullable String s, int maxLen) {
        writeBoolean(s != null);
        if (s != null) {
            writeUtf(s, maxLen);
        }
    }

    public void writeUUID(UUID id) {
        writeLong(id.getMostSignificantBits());
        writeLong(id.getLeastSignificantBits());
    }

    public UUID readUUID() {
        return new UUID(readLong(), readLong());
    }

    public void writeOptUuid(@Nullable UUID id) {
        writeBoolean(id != null);
        if (id != null) {
            writeUUID(id);
        }
    }

    public void writeByteArray(byte[] data) {
        writeVarInt(data.length);
        try {
            this.out.write(data);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public byte[] readByteArray(int maxLen) {
        int len = readVarInt();
        if (len < 0 || len > maxLen) {
            throw new IllegalArgumentException("Byte array length out of bounds: " + len);
        }
        byte[] data = new byte[len];
        try {
            this.in.readFully(data);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return data;
    }

    public void writeVarIntArray(int[] arr) {
        writeVarInt(arr.length);
        for (int v : arr) {
            writeVarInt(v);
        }
    }

    public void writeBlockPos(int x, int y, int z) {
        long packed = (((long)x & 0x3FFFFFFL) << 38) | (((long)z & 0x3FFFFFFL) << 12) | ((long)y & 0xFFFL);
        writeLong(packed);
    }

    public void writeEnum(Enum<?> e) {
        writeVarInt(e.ordinal());
    }

    public <E extends Enum<E>> E readEnum(Class<E> cls) {
        int ord = readVarInt();
        E[] values = cls.getEnumConstants();
        if (ord < 0 || ord >= values.length) {
            throw new IllegalArgumentException("Invalid enum ordinal " + ord + " for " + cls.getSimpleName());
        }
        return values[ord];
    }

    public <T> void writeCollection(Collection<T> col, BiConsumer<PacketBuf, T> writer) {
        writeVarInt(col.size());
        for (T item : col) {
            writer.accept(this, item);
        }
    }

    public <T> List<T> readList(Function<PacketBuf, T> reader, int maxSize) {
        int size = readVarInt();
        if (size < 0 || size > maxSize) {
            throw new IllegalArgumentException("List too large: " + size);
        }
        List<T> outList = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            outList.add(reader.apply(this));
        }
        return outList;
    }
}
