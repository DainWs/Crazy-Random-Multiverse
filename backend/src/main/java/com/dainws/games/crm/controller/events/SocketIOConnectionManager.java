package com.dainws.games.crm.controller.events;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.corundumstudio.socketio.SocketIOClient;
import com.corundumstudio.socketio.SocketIOServer;
import com.dainws.games.crm.usecase.communication.ConnectionUsecase;

import io.netty.handler.codec.http.HttpHeaderNames;
import jakarta.annotation.PostConstruct;

@Component
@ConditionalOnProperty(value = "crm.communication.socket-io.enabled", havingValue = "true", matchIfMissing = true)
public class SocketIOConnectionManager {
	private final SocketIOServer server;
	private final ConnectionUsecase connectionUsecase;

	public SocketIOConnectionManager(SocketIOServer server, ConnectionUsecase connectionUsecase) {
		this.server = server;
		this.connectionUsecase = connectionUsecase;
	}

	@PostConstruct
	public void postConstruct() {
		this.server.addConnectListener(this::onConnected);
		this.server.addDisconnectListener(this::onDisconnected);
	}

	public void onConnected(SocketIOClient client) {
		this.connectionUsecase.connect(this.socketIdOf(client), this.cookieHeaderOf(client));
	}

	public void onDisconnected(SocketIOClient client) {
		this.connectionUsecase.disconnect(this.socketIdOf(client), this.cookieHeaderOf(client));
	}

	private String socketIdOf(SocketIOClient client) {
		return String.valueOf(client.getSessionId());
	}

	private String cookieHeaderOf(SocketIOClient client) {
		return client.getHandshakeData().getHttpHeaders().get(HttpHeaderNames.COOKIE);
	}
}
