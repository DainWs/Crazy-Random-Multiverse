package com.dainws.games.crm.controller;

import java.io.IOException;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.dainws.games.crm.configuration.SessionConfiguration;
import com.dainws.games.crm.domain.UserCode;
import com.dainws.games.crm.services.UserService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** USER-7: only the requests renew the session, so they are the ones that renew the user. */
@Component
public class SessionActivityFilter extends OncePerRequestFilter {
	private UserService userService;

	public SessionActivityFilter(UserService userService) {
		this.userService = userService;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		HttpSession session = request.getSession(false);
		if (session != null && session.getAttribute(SessionConfiguration.USER_CODE_ATTRIBUTE) != null) {
			String userCode = (String) session.getAttribute(SessionConfiguration.USER_CODE_ATTRIBUTE);
			this.userService.registerRequestOf(UserCode.from(userCode));
		}

		chain.doFilter(request, response);
	}
}
