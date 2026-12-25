package com.dainws.games.crm.usecase.communication;

import java.util.ArrayList;
import java.util.List;

/** Records each call as the id of the socket and its cookie, separated by a space. */
public class RecordingConnectionUsecase extends ConnectionUsecase {
	private List<String> connections;
	private List<String> disconnections;

	public RecordingConnectionUsecase() {
		super(null, null, null);
		this.connections = new ArrayList<>();
		this.disconnections = new ArrayList<>();
	}

	@Override
	public void connect(String socketId, String cookieHeader) {
		this.connections.add(socketId + " " + cookieHeader);
	}

	@Override
	public void disconnect(String socketId, String cookieHeader) {
		this.disconnections.add(socketId + " " + cookieHeader);
	}

	public List<String> getConnections() {
		return List.copyOf(this.connections);
	}

	public List<String> getDisconnections() {
		return List.copyOf(this.disconnections);
	}
}
