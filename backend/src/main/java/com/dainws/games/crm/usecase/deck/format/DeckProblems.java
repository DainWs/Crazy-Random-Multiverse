package com.dainws.games.crm.usecase.deck.format;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Counts every problem of a deck and keeps the first ones, because a hostile file can have millions (CON-40). */
public class DeckProblems {
	public static final int MAX_LISTED = 20;

	private final List<DeckProblem> ofFile;
	private final List<DeckProblem> ofCards;
	private int count;

	public DeckProblems() {
		this.ofFile = new ArrayList<>();
		this.ofCards = new ArrayList<>();
	}

	public void addOfFile(DeckProblemReason reason) {
		this.add(this.ofFile, new DeckProblem(reason));
	}

	public void addOfCard(DeckProblem problem) {
		this.add(this.ofCards, problem);
	}

	private void add(List<DeckProblem> problems, DeckProblem problem) {
		this.count++;

		if (problems.size() < MAX_LISTED) {
			problems.add(problem);
		}
	}

	public boolean isEmpty() {
		return this.count == 0;
	}

	public int getCount() {
		return this.count;
	}

	/** The ones of the whole file go first. */
	public List<DeckProblem> getFirst() {
		return Stream.concat(this.ofFile.stream(), this.ofCards.stream()) //
				.limit(MAX_LISTED) //
				.toList();
	}

	public static DeckProblems ofOnly(DeckProblemReason reason) {
		DeckProblems problems = new DeckProblems();
		problems.addOfFile(reason);
		return problems;
	}
}
