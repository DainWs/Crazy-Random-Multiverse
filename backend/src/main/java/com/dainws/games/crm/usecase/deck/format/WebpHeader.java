package com.dainws.games.crm.usecase.deck.format;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/** What the header of a WebP says of the image, which is never decoded (FORMAT-3). */
class WebpHeader {
	/** The longest header of the three kinds. A shorter file is read as if zeros followed. */
	private static final int LENGTH = 30;
	private static final int NAME_LENGTH = 4;
	private static final int CONTAINER_POSITION = 0;
	private static final int FORMAT_POSITION = 8;
	private static final int KIND_POSITION = 12;
	private static final int CONTENT_POSITION = 20;
	/** The measures of 14 bits of the simple formats. */
	private static final int MEASURE_MASK = 0x3FFF;

	private static final Map<String, Function<ByteBuffer, Optional<WebpHeader>>> READERS = Map.of( //
			"VP8 ", WebpHeader::readLossy, //
			"VP8L", WebpHeader::readLossless, //
			"VP8X", WebpHeader::readExtended);

	private final int width;
	private final int height;
	private boolean isTransparent;
	private boolean isAnimated;

	private WebpHeader(int width, int height) {
		this.width = width;
		this.height = height;
	}

	boolean hasSize(int width, int height) {
		return this.width == width && this.height == height;
	}

	boolean isTransparent() {
		return this.isTransparent;
	}

	boolean isAnimated() {
		return this.isAnimated;
	}

	static Optional<WebpHeader> from(byte[] content) {
		String container = "RIFF";
		String format = "WEBP";
		byte[] header = Arrays.copyOf(content, LENGTH);
		ByteBuffer buffer = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);

		boolean isWebp = container.equals(readName(buffer, CONTAINER_POSITION)) //
				&& format.equals(readName(buffer, FORMAT_POSITION));
		String kind = readName(buffer, KIND_POSITION);
		if (!isWebp || !READERS.containsKey(kind)) {
			return Optional.empty();
		}

		return READERS.get(kind).apply(buffer);
	}

	private static String readName(ByteBuffer buffer, int position) {
		return new String(buffer.array(), position, NAME_LENGTH, StandardCharsets.ISO_8859_1);
	}

	private static Optional<WebpHeader> readLossy(ByteBuffer buffer) {
		int startCode = 0x2A019D;
		int startCodeMask = 0xFFFFFF;
		int startCodePosition = CONTENT_POSITION + 3;
		if ((buffer.getInt(startCodePosition) & startCodeMask) != startCode) {
			return Optional.empty();
		}

		int widthPosition = CONTENT_POSITION + 6;
		int heightPosition = CONTENT_POSITION + 8;
		int width = buffer.getShort(widthPosition) & MEASURE_MASK;
		int height = buffer.getShort(heightPosition) & MEASURE_MASK;
		return Optional.of(new WebpHeader(width, height));
	}

	private static Optional<WebpHeader> readLossless(ByteBuffer buffer) {
		int signature = 0x2F;
		if (buffer.get(CONTENT_POSITION) != signature) {
			return Optional.empty();
		}

		int heightShift = 14;
		int transparencyMask = 1 << 28;
		int bitsPosition = CONTENT_POSITION + 1;
		int bits = buffer.getInt(bitsPosition);
		int width = (bits & MEASURE_MASK) + 1;
		int height = (bits >> heightShift & MEASURE_MASK) + 1;

		WebpHeader header = new WebpHeader(width, height);
		header.isTransparent = (bits & transparencyMask) != 0;
		return Optional.of(header);
	}

	private static Optional<WebpHeader> readExtended(ByteBuffer buffer) {
		int animationMask = 0x02;
		int transparencyMask = 0x10;
		int measureMask = 0xFFFFFF;
		int widthPosition = CONTENT_POSITION + 4;
		int heightPosition = CONTENT_POSITION + 6;
		int unusedByte = 8;
		int flags = buffer.get(CONTENT_POSITION);
		int width = (buffer.getInt(widthPosition) & measureMask) + 1;
		int height = (buffer.getInt(heightPosition) >>> unusedByte) + 1;

		WebpHeader header = new WebpHeader(width, height);
		header.isAnimated = (flags & animationMask) != 0;
		header.isTransparent = (flags & transparencyMask) != 0;
		return Optional.of(header);
	}
}
