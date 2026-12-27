package com.smart.mail.v2.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class SavedEmailTest {

	@Test
	void setsCreatedAtWhenFirstSaved() {
		SavedEmail email = new SavedEmail();
		assertThat(email.getCreatedAt()).isNull();

		Instant before = Instant.now();
		email.setCreatedAtOnFirstSave();

		assertThat(email.getCreatedAt()).isBetween(before, Instant.now());
	}

}
