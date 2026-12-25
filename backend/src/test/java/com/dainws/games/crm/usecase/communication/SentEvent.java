package com.dainws.games.crm.usecase.communication;

import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.usecase.dto.response.EventDto;

public record SentEvent(Player player, EventDto eventDto) {
}
