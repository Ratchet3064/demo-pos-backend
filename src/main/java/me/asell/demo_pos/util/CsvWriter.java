package me.asell.demo_pos.util;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

/**
 * Builds a small CSV file (RFC 4180: comma separated, CRLF line ends, quotes doubled). Starts
 * with a UTF-8 byte order mark so Excel shows characters such as "–" correctly. Text that a
 * spreadsheet would run as a formula (=, +, -, @) is prefixed with an apostrophe.
 */
public final class CsvWriter {

	private final StringBuilder out = new StringBuilder("﻿");

	/** Writes one row. Numbers are written plainly (money with 2 decimals, no "Rs."). */
	public CsvWriter row(Object... cells) {
		for (int i = 0; i < cells.length; i++) {
			if (i > 0) {
				out.append(',');
			}
			out.append(cell(cells[i]));
		}
		out.append("\r\n");
		return this;
	}

	public byte[] toBytes() {
		return out.toString().getBytes(StandardCharsets.UTF_8);
	}

	private static String cell(Object value) {
		if (value == null) {
			return "";
		}
		if (value instanceof BigDecimal number) {
			return number.toPlainString();
		}
		if (value instanceof Number) {
			return value.toString();
		}
		String text = value.toString();
		if (!text.isEmpty() && "=+-@".indexOf(text.charAt(0)) >= 0) {
			text = "'" + text;
		}
		if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
			text = '"' + text.replace("\"", "\"\"") + '"';
		}
		return text;
	}
}
