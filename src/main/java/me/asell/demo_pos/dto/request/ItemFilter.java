package me.asell.demo_pos.dto.request;

/**
 * Item list filters. Null means "no filter". {@code active} is ignored for cashiers, who only
 * ever see active items.
 */
public record ItemFilter(String search, String category, Boolean active, boolean lowStock) {
}
