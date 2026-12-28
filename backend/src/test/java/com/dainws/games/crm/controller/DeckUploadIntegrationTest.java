package com.dainws.games.crm.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.builder.PartyBuilder;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.repositories.PartyRepository;
import com.dainws.games.crm.usecase.deck.format.DeckFileBuilder;

/** The upload of a deck through the real web server, on a free local port and with the real settings but smaller limits. */
@Timeout(60)
@SpringBootTest(classes = DeckUploadTestConfiguration.class, webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
		"crm.deck.max-size=1MB", "spring.servlet.multipart.max-request-size=2MB" })
class DeckUploadIntegrationTest {

	private static final String BOUNDARY = "deck-boundary";
	private static final int MEGABYTE = 1024 * 1024;

	@TempDir
	static Path folder;

	@Autowired
	PartyRepository partyRepository;

	@Autowired
	User owner;

	@Value("${local.server.port}")
	int port;

	HttpClient client;
	Party party;

	@DynamicPropertySource
	static void useTemporaryFolders(DynamicPropertyRegistry registry) throws IOException {
		Path receivedFiles = Files.createDirectory(folder.resolve("received"));
		registry.add("spring.servlet.multipart.location", receivedFiles::toString);
		registry.add("crm.deck.folder", folder.resolve("decks")::toString);
	}

	@BeforeEach
	void beforeEach() {
		this.client = HttpClient.newHttpClient();
		this.party = new PartyBuilder().withOwner(this.owner).build();
		this.partyRepository.save(this.party);
	}

	// UPLOAD-1
	@Test
	void testGivenRightDeck_whenUpload_thenThePartyPlaysWithIt() throws Exception {
		this.upload(new DeckFileBuilder().build());

		assertEquals("Test deck", this.party.getUploadedDeck().orElseThrow().getName());
	}

	// UPLOAD-8
	@Test
	void testGivenRightDeck_whenUpload_thenTheReceivedFileIsDeleted() throws Exception {
		this.upload(new DeckFileBuilder().build());

		assertEquals(0, this.countReceivedFiles());
	}

	// FORMAT-2: over the maximum of the file, but not of the request
	@Test
	void testGivenDeckOverTheMaximum_whenUpload_thenTheClientReadsThatItIsTooLarge() throws Exception {
		HttpResponse<String> response = this.upload(new byte[MEGABYTE + 1]);

		assertEquals("{\"key\":\"exception.deck.too_large\"}", response.body());
	}

	// FORMAT-2: over the maximum of the request, and over what the server discards by default
	@Test
	void testGivenDeckFarOverTheMaximum_whenUpload_thenTheClientReadsThatItIsTooLarge() throws Exception {
		HttpResponse<String> response = this.upload(new byte[20 * MEGABYTE]);

		assertEquals("{\"key\":\"exception.deck.too_large\"}", response.body());
	}

	// UPLOAD-1
	@Test
	void testGivenLockedPartyAndDeckOverTheMaximum_whenUpload_thenItIsRejectedBeforeReceivingTheDeck() throws Exception {
		this.party.setCurrentGame(new GameCode());

		HttpResponse<String> response = this.upload(new byte[20 * MEGABYTE]);

		assertEquals("{\"key\":\"exception.party.locked\"}", response.body());
	}

	// CON-37
	@Test
	void testGivenBodyThatIsNotMultipart_whenUpload_thenTheRequestIsMalformed() throws Exception {
		HttpResponse<String> response = this.send(BodyPublishers.ofString("This has no parts"));

		assertEquals("{\"key\":\"exception.request.malformed\"}", response.body());
	}

	// CON-35
	@Test
	void testGivenRejectedDeck_whenUpload_thenTheStatusIsBadRequest() throws Exception {
		HttpResponse<String> response = this.upload(new byte[1]);

		assertEquals(400, response.statusCode());
	}

	private HttpResponse<String> upload(byte[] deck) throws IOException, InterruptedException {
		String start = "--%s\r\nContent-Disposition: form-data; name=\"deck\"; filename=\"my.deck\"\r\n\r\n".formatted(BOUNDARY);
		String end = "\r\n--%s--\r\n".formatted(BOUNDARY);

		BodyPublisher body = BodyPublishers.concat( //
				BodyPublishers.ofString(start), //
				BodyPublishers.ofByteArray(deck), //
				BodyPublishers.ofString(end));
		return this.send(body);
	}

	private HttpResponse<String> send(BodyPublisher body) throws IOException, InterruptedException {
		byte[] partyCode = this.party.getCode().text().getBytes(StandardCharsets.UTF_8);
		String partyCodeInBase64 = Base64.getUrlEncoder().encodeToString(partyCode);
		URI uri = URI.create("http://localhost:%d/party/%s/deck".formatted(this.port, partyCodeInBase64));

		HttpRequest request = HttpRequest.newBuilder(uri) //
				.header("Content-Type", "multipart/form-data; boundary=" + BOUNDARY) //
				.POST(body) //
				.build();
		return this.client.send(request, BodyHandlers.ofString());
	}

	private long countReceivedFiles() throws IOException {
		try (Stream<Path> files = Files.list(folder.resolve("received"))) {
			return files.count();
		}
	}
}
