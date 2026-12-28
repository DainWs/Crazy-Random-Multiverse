package com.dainws.games.crm.usecase.deck.format;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/** Makes the header of a WebP, which is all that the server reads of an image (FORMAT-3). */
public class WebpImages {
	public static final int WIDTH = 512;
	public static final int ILLUSTRATION_HEIGHT = 512;
	public static final int BORDER_HEIGHT = 768;
	static final int TRANSPARENCY_FLAG = 0x10;
	static final int ANIMATION_FLAG = 0x02;
	private static final int LENGTH = 40;

	private WebpImages() {
	}

	public static byte[] illustration() {
		return lossy(WIDTH, ILLUSTRATION_HEIGHT);
	}

	public static byte[] border() {
		return extended(WIDTH, BORDER_HEIGHT, TRANSPARENCY_FLAG);
	}

	static byte[] lossy(int width, int height) {
		ByteBuffer buffer = createContainer("VP8 ");
		buffer.position(23);
		buffer.put((byte) 0x9D).put((byte) 0x01).put((byte) 0x2A);
		buffer.putShort((short) width).putShort((short) height);
		return buffer.array();
	}

	static byte[] lossless(int width, int height, int transparencyBit) {
		ByteBuffer buffer = createContainer("VP8L");
		buffer.put((byte) 0x2F);
		buffer.putInt(width - 1 | height - 1 << 14 | transparencyBit << 28);
		return buffer.array();
	}

	static byte[] extended(int width, int height, int flags) {
		ByteBuffer buffer = createContainer("VP8X");
		buffer.putInt(flags);
		buffer.putInt(width - 1);
		buffer.position(27);
		buffer.putInt(height - 1);
		return buffer.array();
	}

	private static ByteBuffer createContainer(String kind) {
		ByteBuffer buffer = ByteBuffer.allocate(LENGTH).order(ByteOrder.LITTLE_ENDIAN);
		buffer.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(LENGTH - 8);
		buffer.put("WEBP".getBytes(StandardCharsets.US_ASCII));
		buffer.put(kind.getBytes(StandardCharsets.US_ASCII)).putInt(LENGTH - 20);
		return buffer;
	}
}
