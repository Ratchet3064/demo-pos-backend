package me.asell.demo_pos.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class CsvWriterTest {

	@Test
	void quotesEscapesAndGuardsFormulas() {
		String csv = new String(new CsvWriter()
				.row("Name", "Amount", "Note")
				.row("Rice, 5kg", new BigDecimal("-1250.50"), "Say \"hi\"")
				.row("=SUM(A1)", 3, null)
				.toBytes(), StandardCharsets.UTF_8);

		assertThat(csv).isEqualTo("﻿Name,Amount,Note\r\n"
				+ "\"Rice, 5kg\",-1250.50,\"Say \"\"hi\"\"\"\r\n"
				+ "'=SUM(A1),3,\r\n");
	}
}
