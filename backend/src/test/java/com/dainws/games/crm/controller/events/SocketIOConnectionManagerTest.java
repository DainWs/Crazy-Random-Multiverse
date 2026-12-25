package com.dainws.games.crm.controller.events;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.corundumstudio.socketio.HandshakeData;
import com.dainws.games.crm.usecase.communication.RecordingConnectionUsecase;
import com.dainws.games.crm.usecase.communication.RecordingSocketIOClient;
import com.dainws.games.crm.usecase.communication.StubSocketIOServer;

import io.netty.handler.codec.http.DefaultHttpHeaders;
import io.netty.handler.codec.http.HttpHeaderNames;

class SocketIOConnectionManagerTest {

	private static final UUID SOCKET_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
	private static final String COOKIE_HEADER = "SESSION=session-1";

	RecordingConnectionUsecase connectionUsecase;
	SocketIOConnectionManager connectionManager;
	RecordingSocketIOClient client;

	@BeforeEach
	void beforeEach() {
		this.connectionUsecase = new RecordingConnectionUsecase();
		this.connectionManager = new SocketIOConnectionManager(new StubSocketIOServer(), this.connectionUsecase);
		this.client = this.createClient();
	}

	@Test
	void testGivenSocket_whenConnect_thenItsIdAndItsCookieArePassed() {
		this.connectionManager.onConnected(this.client.asClient());

		assertEquals(List.of(SOCKET_ID + " " + COOKIE_HEADER), this.connectionUsecase.getConnections());
	}

	@Test
	void testGivenSocket_whenDisconnect_thenItsIdAndItsCookieArePassed() {
		this.connectionManager.onDisconnected(this.client.asClient());

		assertEquals(List.of(SOCKET_ID + " " + COOKIE_HEADER), this.connectionUsecase.getDisconnections());
	}

	private RecordingSocketIOClient createClient() {
		DefaultHttpHeaders headers = new DefaultHttpHeaders();
		headers.add(HttpHeaderNames.COOKIE, COOKIE_HEADER);
		Map<String, List<String>> params = Map.of();
		InetSocketAddress address = new InetSocketAddress(0);
		boolean isCrossDomain = false;
		HandshakeData handshake = new HandshakeData(headers, params, address, "/", isCrossDomain);

		return new RecordingSocketIOClient(SOCKET_ID, handshake);
	}
}
