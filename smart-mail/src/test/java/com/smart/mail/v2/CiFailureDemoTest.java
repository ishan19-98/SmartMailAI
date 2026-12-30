package com.smart.mail.v2;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;

/** Temporary: fails on purpose to show a red check on the pull request. Delete before merging. */
class CiFailureDemoTest {

	@Test
	void failsOnPurpose() {
		fail("Dummy failure to check that the CI pipeline turns red");
	}
}
