package com.dainws.games.crm.domain.core.board;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.card.Combatant;
import com.dainws.games.crm.domain.core.card.statistics.Health;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.core.player.PlayerCode;

public abstract class Zone {
	protected static final Combatant NONE = null;

	private Combatant[][] combatants;
	private int capacity;
	private PlayerCode ownerCode;

	protected Zone(int horizontalDimension, int verticalDimension) {
		this.combatants = this.createCombatantsMatrix(horizontalDimension, verticalDimension);
		this.capacity = 0;

		for (int rowIndex = 0; rowIndex < this.combatants.length; rowIndex++) {
			this.capacity += this.combatants[rowIndex].length;
		}
	}

	protected Combatant[][] createCombatantsMatrix(int horizontalDimension, int verticalDimension) {
		return new Combatant[verticalDimension][horizontalDimension];
	}

	public abstract boolean isAlive();

	public abstract Health getZoneHealth();

	public boolean isFilled() {
		boolean hasCombatants = true;
		for (int rowIndex = 0; rowIndex < this.combatants.length; rowIndex++) {
			if (!this.isFilledAt(rowIndex)) {
				hasCombatants = false;
			}
		}

		return hasCombatants;
	}

	public boolean isFilledAt(int rowIndex) {
		if (!this.validate(rowIndex)) {
			return false;
		}

		boolean hasCombatants = true;
		for (int columnIndex = 0; columnIndex < this.combatants[rowIndex].length; columnIndex++) {
			if (this.combatants[rowIndex][columnIndex] == NONE) {
				hasCombatants = false;
			}
		}

		return hasCombatants;
	}

	public boolean hasCombatants() {
		return this.hasCombatants(combatant -> true);
	}
	
	public boolean hasCombatants(Predicate<Combatant> filter) {
		boolean hasCombatants = false;
		for (int rowIndex = 0; rowIndex < this.combatants.length; rowIndex++) {
			if (this.hasCombatantAt(rowIndex)) {
				hasCombatants = true;
			}
		}

		return hasCombatants;
	}

	public boolean hasCombatantAt(int rowIndex) {
		return this.hasCombatantAt(rowIndex, combatant -> true);
	}
	
	public boolean hasCombatantAt(int rowIndex, Predicate<Combatant> filter) {
		if (!this.validate(rowIndex)) {
			return false;
		}

		boolean hasCombatants = false;
		for (int columnIndex = 0; columnIndex < this.combatants[rowIndex].length; columnIndex++) {
			Combatant combatant = this.combatants[rowIndex][columnIndex];
			if (combatant != NONE && filter.test(combatant)) {
				hasCombatants = true;
			}
		}

		return hasCombatants;
	}

	public boolean hasCombatant(Coordinate coordinate) {
		return this.hasCombatant(coordinate.getRow(), coordinate.getColumn());
	}

	private boolean hasCombatant(int rowIndex, int columnIndex) {
		if (!this.validate(rowIndex, columnIndex)) {
			return false;
		}

		return this.combatants[rowIndex][columnIndex] != NONE;
	}

	public boolean isProtectedAt(Coordinate coordinate) {
		boolean isProtected = false;

		int firstRowIndex = coordinate.getRow() + 1;
		for (int rowIndex = firstRowIndex; rowIndex < this.combatants.length; rowIndex++) {
			if (this.hasCombatantAt(rowIndex)) {
				isProtected = true;
			}
		}

		return isProtected;
	}

	public boolean isProtectedLeaderAt(Coordinate coordinate) {
		return this.isLeaderSlot(coordinate) && this.isProtectedAt(coordinate);
	}

	public boolean canAttackFrom(Coordinate coordinate) {
		return this.hasCombatant(coordinate)
				&& this.getCombatant(coordinate).canAttack()
				&& !this.isProtectedLeaderAt(coordinate);
	}

	public boolean canBeTargeted(Coordinate coordinate) {
		return this.hasCombatant(coordinate) && !this.isProtectedAt(coordinate);
	}

	public abstract boolean isLeaderSlot(Coordinate coordinate);

	public abstract ZoneType getType();

	public boolean canSwapCombatants(Coordinate first, Coordinate second) {
		return !first.equals(second) && this.hasCombatant(first)
				&& this.hasCombatant(second);
	}

	public void swapCombatants(Coordinate first, Coordinate second) {
		if (!this.canSwapCombatants(first, second)) {
			throw new IllegalStateException("Cannot swap the combatants at %s and %s".formatted(first, second));
		}

		Combatant firstCombatant = this.getCombatant(first);
		this.combatants[first.getRow()][first.getColumn()] = this.getCombatant(second);
		this.combatants[second.getRow()][second.getColumn()] = firstCombatant;
	}

	public boolean canPutCombatant(Coordinate coordinate, Combatant combatant) {
		if (!this.validate(coordinate)) return false;
		if (this.hasCombatant(coordinate)) return false;
		return this.isPreviousRowFilled(coordinate.getRow());
	}

	public void restoreAttacks() {
		for (Coordinate coordinate : this.getOccupiedCoordinates()) {
			this.getCombatant(coordinate).restoreAttacks();
		}
	}

	public List<Coordinate> getOccupiedCoordinates() {
		List<Coordinate> coordinates = this.getCoordinates();
		return coordinates.stream().filter(this::hasCombatant).toList();
	}

	public List<Coordinate> getCoordinatesToPut(Combatant combatant) {
		List<Coordinate> coordinates = this.getCoordinates();
		return coordinates.stream().filter(coordinate -> this.canPutCombatant(coordinate, combatant)).toList();
	}

	public List<Coordinate> getCoordinatesToMoveFrom(Coordinate from) {
		List<Coordinate> destinations = new ArrayList<>();
		Combatant combatant = this.getCombatant(from);
		if (combatant != NONE && !combatant.isType(CardType.LEADER)) {
			List<Coordinate> coordinates = this.getCoordinates();
			destinations.addAll(coordinates.stream().filter(to -> this.canMoveTo(from, combatant, to)).toList());
		}

		return destinations;
	}

	private boolean canMoveTo(Coordinate from, Combatant combatant, Coordinate to) {
		if (this.hasCombatant(to)) {
			return this.canSwapCombatants(from, to);
		}

		return this.canPutCombatant(to, combatant);
	}

	public List<Coordinate> getCoordinatesToAttackFrom() {
		List<Coordinate> coordinates = this.getCoordinates();
		return coordinates.stream().filter(this::canAttackFrom).toList();
	}

	public List<Coordinate> getTargetableCoordinates() {
		List<Coordinate> coordinates = this.getCoordinates();
		return coordinates.stream().filter(this::canBeTargeted).toList();
	}

	private List<Coordinate> getCoordinates() {
		List<Coordinate> coordinates = new ArrayList<>();
		for (int rowIndex = 0; rowIndex < this.combatants.length; rowIndex++) {
			for (int columnIndex = 0; columnIndex < this.combatants[rowIndex].length; columnIndex++) {
				coordinates.add(new Coordinate(rowIndex, columnIndex));
			}
		}

		return coordinates;
	}

	public Combatant[] getVisibleCombatants() {
		int currentRowIndex = this.combatants.length - 1;
		while (!this.hasCombatantAt(currentRowIndex) && currentRowIndex > 0) {
			currentRowIndex--;
		}
		
		return this.getCombatantAt(currentRowIndex);
	}

	public Combatant[][] getCombatants() {
		return this.combatants.clone();
	}

	public Combatant[] getCombatantAt(int rowIndex) {
		if (!this.validate(rowIndex)) {
			return new Combatant[0];
		}

		return this.combatants[rowIndex].clone();
	}

	public Combatant getCombatant(Coordinate coordinate) {
		if (!this.validate(coordinate)) {
			return null;
		}

		int row = coordinate.getRow();
		int column = coordinate.getColumn();
		return this.combatants[row][column];
	}


	public void putCombatant(Coordinate coordinate, Combatant combatant) {
		if (!this.validate(coordinate)) {
			throw new IllegalArgumentException("Coordinate %s is outside the zone".formatted(coordinate));
		}

		if (this.hasCombatant(coordinate)) {
			throw new IllegalStateException("Coordinate %s already has a combatant".formatted(coordinate));
		}

		if (!this.isPreviousRowFilled(coordinate.getRow())) {
			throw new IllegalStateException("The row before %s is not filled".formatted(coordinate));
		}

		this.combatants[coordinate.getRow()][coordinate.getColumn()] = combatant;
	}

	public void removeAllCombatants() {
		for (int rowIndex = 0; rowIndex < this.combatants.length; rowIndex++) {
			this.removeCombatantsAt(rowIndex);
		}
	}

	public void removeCombatantsAt(int rowIndex) {
		if (this.validate(rowIndex)) {
			this.removeCombatantsSafetlyAt(rowIndex);
		}
	}
	
	private void removeCombatantsSafetlyAt(int rowIndex) {
		for (int columnIndex = 0; columnIndex < this.combatants[rowIndex].length; columnIndex++) {
			this.combatants[rowIndex][columnIndex] = NONE;
		}
	}

	public void removeCombatant(Coordinate coordinate) {
		if (this.validate(coordinate)) {
			this.removeCombatantSafetly(coordinate);
		}
	}
	
	private void removeCombatantSafetly(Coordinate coordinate) {
		int row = coordinate.getRow();
		int column = coordinate.getColumn();
		this.combatants[row][column] = NONE;
	}

	public int countCombatants() {
		int count = 0;
		for (int rowIndex = 0; rowIndex < this.combatants.length; rowIndex++) {
			count += this.countCombatantsAt(rowIndex);
		}

		return count;
	}

	public int countCombatantsAt(int rowIndex) {
		if (!this.validate(rowIndex)) {
			return 0;
		}

		int count = 0;
		for (Combatant combatant : this.combatants[rowIndex]) {
			if (combatant != NONE) {
				count++;
			}
		}

		return count;
	}

	public boolean isPreviousRowFilled(int currentRow) {
		if (currentRow == 0) {
			return true;
		}

		int prevRowIndex = currentRow - 1;
		return this.isFilledAt(prevRowIndex);
	}

	public boolean isInside(Coordinate coordinate) {
		return this.validate(coordinate);
	}

	protected boolean validate(Coordinate coordinate) {
		return this.validate(coordinate.getRow(), coordinate.getColumn());
	}

	protected boolean validate(int rowIndex, int columnIndex) {
		if (!this.validate(rowIndex)) {
			return false;
		}

		return (0 <= columnIndex && columnIndex < this.combatants[rowIndex].length);
	}

	protected boolean validate(int rowIndex) {
		return (0 <= rowIndex && rowIndex < this.combatants.length);
	}

	public int getCapacity() {
		return this.capacity;
	}

	public int getHorizontalDimension(int rowIndex) {
		if (!this.validate(rowIndex)) {
			return 0;
		}

		return this.combatants[rowIndex].length;
	}

	public int getMaxHorizontalDimension() {
		int maxHorizontalDimension = 0;
		for (int rowIndex = 0; rowIndex < this.combatants.length; rowIndex++) {
			int rowHorizontalDimension = this.combatants[rowIndex].length;
			if (rowHorizontalDimension > maxHorizontalDimension) {
				maxHorizontalDimension = rowHorizontalDimension;
			}
		}

		return maxHorizontalDimension;
	}

	public int getVerticalDimension() {
		return this.combatants.length;
	}

	public boolean isEnemy(Player player) {
		return !player.isCode(this.ownerCode);
	}

	public void setOwner(Player owner) {
		this.ownerCode = owner.getPlayerCode();
	}
}
