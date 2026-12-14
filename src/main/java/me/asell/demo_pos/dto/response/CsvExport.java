package me.asell.demo_pos.dto.response;

/** A CSV download: the suggested file name and the file's bytes (UTF-8). */
public record CsvExport(String filename, byte[] content) {
}
