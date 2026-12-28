package com.dainws.games.crm.usecase.deck.format;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

// FORMAT-3
class WebpHeaderTest {

	private static final int WIDTH = 512;
	private static final int HEIGHT = 768;

	@ParameterizedTest
	@MethodSource("imagesOfTheThreeKinds")
	void testGivenWebpOfEachKind_whenFrom_thenItHasItsMeasures(byte[] image) {
		WebpHeader header = WebpHeader.from(image).orElseThrow();

		assertTrue(header.hasSize(WIDTH, HEIGHT));
	}

	@ParameterizedTest
	@MethodSource("transparencyOfEachImage")
	void testGivenWebp_whenIsTransparent_thenReturnWhatItsHeaderSays(byte[] image, boolean expected) {
		WebpHeader header = WebpHeader.from(image).orElseThrow();

		assertEquals(expected, header.isTransparent());
	}

	@ParameterizedTest
	@MethodSource("animationOfEachImage")
	void testGivenWebp_whenIsAnimated_thenReturnWhatItsHeaderSays(byte[] image, boolean expected) {
		WebpHeader header = WebpHeader.from(image).orElseThrow();

		assertEquals(expected, header.isAnimated());
	}

	@ParameterizedTest
	@MethodSource("contentsThatAreNotWebp")
	void testGivenContentThatIsNotWebp_whenFrom_thenThereIsNoHeader(byte[] content) {
		assertTrue(WebpHeader.from(content).isEmpty());
	}

	@Test
	void testGivenLossyWebpWithItsScale_whenFrom_thenTheScaleIsNotPartOfItsMeasures() {
		int scale = 1 << 14;

		WebpHeader header = WebpHeader.from(WebpImages.lossy(WIDTH + scale, HEIGHT + scale)).orElseThrow();

		assertTrue(header.hasSize(WIDTH, HEIGHT));
	}

	static Stream<byte[]> imagesOfTheThreeKinds() {
		return Stream.of( //
				WebpImages.lossy(WIDTH, HEIGHT), //
				WebpImages.lossless(WIDTH, HEIGHT, 1), //
				WebpImages.extended(WIDTH, HEIGHT, WebpImages.TRANSPARENCY_FLAG));
	}

	static Stream<Arguments> transparencyOfEachImage() {
		return Stream.of( //
				Arguments.of(WebpImages.lossy(WIDTH, HEIGHT), false), //
				Arguments.of(WebpImages.lossless(WIDTH, HEIGHT, 0), false), //
				Arguments.of(WebpImages.lossless(WIDTH, HEIGHT, 1), true), //
				Arguments.of(WebpImages.extended(WIDTH, HEIGHT, 0), false), //
				Arguments.of(WebpImages.extended(WIDTH, HEIGHT, WebpImages.TRANSPARENCY_FLAG), true));
	}

	static Stream<Arguments> animationOfEachImage() {
		return Stream.of( //
				Arguments.of(WebpImages.extended(WIDTH, HEIGHT, WebpImages.TRANSPARENCY_FLAG), false), //
				Arguments.of(WebpImages.extended(WIDTH, HEIGHT, WebpImages.ANIMATION_FLAG), true));
	}

	static Stream<byte[]> contentsThatAreNotWebp() {
		byte[] lossyWithoutStartCode = WebpImages.lossy(WIDTH, HEIGHT);
		lossyWithoutStartCode[23] = 0;
		byte[] losslessWithoutSignature = WebpImages.lossless(WIDTH, HEIGHT, 1);
		losslessWithoutSignature[20] = 0;

		return Stream.of( //
				new byte[0], //
				"RIFF".getBytes(StandardCharsets.US_ASCII), //
				"RIFF....WAVEfmt ....................".getBytes(StandardCharsets.US_ASCII), //
				"RIFF....WEBPABCD....................".getBytes(StandardCharsets.US_ASCII), //
				lossyWithoutStartCode, //
				losslessWithoutSignature);
	}
}
