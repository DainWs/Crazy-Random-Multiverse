package com.dainws.games.crm.usecase.deck.format;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

import com.dainws.games.crm.domain.core.card.Card;
import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Reads a .deck and rejects the whole file when something in it does not follow the format (FORMAT-1 to FORMAT-9). */
@Component
public class DeckReader {
	private final ObjectMapper mapper;

	@Value("${crm.deck.max-size}")
	private DataSize maxSize;

	public DeckReader() {
		this.mapper = this.createMapper();
	}

	/** FORMAT-9: what it does not admit cannot be read. */
	private ObjectMapper createMapper() {
		int maxLevels = 32;
		StreamReadConstraints constraints = StreamReadConstraints.builder() //
				.maxNestingDepth(maxLevels) //
				.build();
		// The table that shares the names of the fields between files fails with names chosen to collide
		JsonFactory factory = JsonFactory.builder() //
				.streamReadConstraints(constraints) //
				.enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION) //
				.disable(JsonFactory.Feature.CANONICALIZE_FIELD_NAMES) //
				.build();
		return new ObjectMapper(factory) //
				.enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS) //
				.enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
	}

	/** One deck at a time, because the data of a single one can take a lot of memory. */
	public synchronized DeckContent read(InputStream file) throws IOException {
		DeckUnpacker unpacker = new DeckUnpacker(this.maxSize.toBytes());
		DeckPackage deckPackage = unpacker.unpack(file);
		JsonNode deckJson = this.readJson(deckPackage);

		DeckProblems problems = new DeckChecker(deckPackage, deckJson).findProblems();
		if (!problems.isEmpty()) {
			throw new InvalidDeckException(problems);
		}

		return this.createContent(deckJson);
	}

	private JsonNode readJson(DeckPackage deckPackage) {
		byte[] content = deckPackage.getJson() //
				.orElseThrow(InvalidDeckException::unreadable);

		JsonNode deckJson = this.parse(content);
		if (!deckJson.isObject()) {
			throw InvalidDeckException.unreadable();
		}

		if (!JsonRules.whole(DeckFormat.VERSION, DeckFormat.VERSION).test(deckJson.path(DeckField.FORMAT_VERSION))) {
			throw InvalidDeckException.unknownVersion();
		}

		return deckJson;
	}

	private JsonNode parse(byte[] content) {
		try {
			// Given the bytes, Jackson would also admit UTF-16 and UTF-32
			String text = StandardCharsets.UTF_8.newDecoder() //
					.decode(ByteBuffer.wrap(content)) //
					.toString();
			return this.mapper.readTree(text);
		} catch (CharacterCodingException | JsonProcessingException exception) {
			throw InvalidDeckException.unreadable(exception);
		}
	}

	private DeckContent createContent(JsonNode deckJson) {
		List<Card> cards = new ArrayList<>();
		for (JsonNode cardJson : deckJson.get(DeckField.CARDS)) {
			DeckCard card = new DeckCard(cardJson);
			if (card.canBeDealt()) {
				cards.add(card.create());
			}
		}

		return new DeckContent(deckJson.get(DeckField.NAME).textValue(), cards);
	}

	public void setMaxSize(DataSize maxSize) {
		this.maxSize = maxSize;
	}
}
