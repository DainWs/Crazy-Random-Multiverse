package com.dainws.games.crm.usecase.communication;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.corundumstudio.socketio.HandshakeData;
import com.corundumstudio.socketio.SocketIOClient;

public class RecordingSocketIOClient implements InvocationHandler {
	private static final String GET_SESSION_ID = "getSessionId";
	private static final String GET_HANDSHAKE_DATA = "getHandshakeData";
	private static final String DISCONNECT = "disconnect";
	private static final String SEND_EVENT = "sendEvent";
	private static final String HASH_CODE = "hashCode";
	private static final String EQUALS = "equals";
	private static final String TO_STRING = "toString";

	private UUID sessionId;
	private HandshakeData handshakeData;
	private boolean isDisconnected;
	private boolean isBroken;
	private List<String> sentChannels;
	private Map<String, InvocationHandler> handlers;

	public RecordingSocketIOClient(UUID sessionId, HandshakeData handshakeData) {
		this.sessionId = sessionId;
		this.handshakeData = handshakeData;
		this.isDisconnected = false;
		this.sentChannels = new ArrayList<>();
		this.handlers = new HashMap<>();
		this.handlers.put(GET_SESSION_ID, (proxy, method, arguments) -> this.sessionId);
		this.handlers.put(GET_HANDSHAKE_DATA, (proxy, method, arguments) -> this.handshakeData);
		this.handlers.put(DISCONNECT, (proxy, method, arguments) -> this.disconnect());
		this.handlers.put(SEND_EVENT, (proxy, method, arguments) -> this.recordSend((String) arguments[0]));
		this.handlers.put(HASH_CODE, (proxy, method, arguments) -> System.identityHashCode(proxy));
		this.handlers.put(EQUALS, (proxy, method, arguments) -> proxy == arguments[0]);
		this.handlers.put(TO_STRING, (proxy, method, arguments) -> "RecordingSocketIOClient[" + this.sessionId + "]");
	}

	public SocketIOClient asClient() {
		ClassLoader classLoader = SocketIOClient.class.getClassLoader();
		Class<?>[] interfaces = { SocketIOClient.class };
		return (SocketIOClient) Proxy.newProxyInstance(classLoader, interfaces, this);
	}

	public void breakConnection() {
		this.isBroken = true;
	}

	public boolean isDisconnected() {
		return this.isDisconnected;
	}

	public List<String> getSentChannels() {
		return List.copyOf(this.sentChannels);
	}

	@Override
	public Object invoke(Object proxy, Method method, Object[] arguments) throws Throwable {
		InvocationHandler handler = this.handlers.get(method.getName());
		if (handler == null) {
			throw new UnsupportedOperationException(method.getName());
		}

		return handler.invoke(proxy, method, arguments);
	}

	private Object disconnect() {
		this.isDisconnected = true;
		return null;
	}

	private Object recordSend(String channel) {
		if (this.isBroken) {
			throw new IllegalStateException("The connection is broken");
		}

		this.sentChannels.add(channel);
		return null;
	}
}
