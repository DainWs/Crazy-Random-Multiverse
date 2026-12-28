package com.dainws.games.crm.configuration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.dainws.games.crm.domain.repositories.DeckRepository;
import com.dainws.games.crm.domain.repositories.GameRepository;
import com.dainws.games.crm.domain.repositories.PartyRepository;
import com.dainws.games.crm.domain.repositories.UserRepository;
import com.dainws.games.crm.persistence.memory.MemoryDeckRepository;
import com.dainws.games.crm.persistence.memory.MemoryEventSequence;
import com.dainws.games.crm.persistence.memory.MemoryGameRepository;
import com.dainws.games.crm.persistence.memory.MemoryPartyRepository;
import com.dainws.games.crm.persistence.memory.MemoryUserRepository;

@Configuration(proxyBeanMethods = false)
public class PersistenceConfiguration {
	@Bean(name = "GameRepository")
	@ConditionalOnMissingBean(GameRepository.class)
	MemoryGameRepository gameRepository(MemoryEventSequence eventSequence) {
		MemoryGameRepository gameRepository = new MemoryGameRepository();
		gameRepository.setEventSequence(eventSequence);
		return gameRepository;
	}
	
	@Bean(name = "DeckRepository")
	@ConditionalOnMissingBean(DeckRepository.class)
	MemoryDeckRepository deckRepository() {
		return new MemoryDeckRepository();
	}

	@Bean(name = "PartyRepository")
	@ConditionalOnMissingBean(PartyRepository.class)
	MemoryPartyRepository partyRepository() {
		return new MemoryPartyRepository();
	}
	
	@Bean(name = "UserRepository")
	@ConditionalOnMissingBean(UserRepository.class)
	MemoryUserRepository userRepository() {
		return new MemoryUserRepository();
	}
	
	@Bean
	@ConditionalOnMissingBean(MemoryEventSequence.class)
	MemoryEventSequence eventSequence() {
		return new MemoryEventSequence();
	}
}
