package com.dainws.games.crm.controller.events;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Controller;

import com.dainws.games.crm.domain.core.event.Event;
import com.dainws.games.crm.domain.core.event.EventCode;
import com.dainws.games.crm.usecase.ai.AiUsecase;

@Controller
public class AiEventController {

	private final AiUsecase aiUsecase;

	public AiEventController(AiUsecase aiUsecase) {
		this.aiUsecase = aiUsecase;
	}

	@EventListener
	public void handleEvent(Event event) {
		if (event.getCode() == EventCode.TURN_CHANGE) {
			this.aiUsecase.scheduleTurn(event.getDetails().getGame());
		}
	}
}
