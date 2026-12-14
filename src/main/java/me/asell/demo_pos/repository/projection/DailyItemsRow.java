package me.asell.demo_pos.repository.projection;

import java.time.LocalDate;

/** Units sold on one day (shop time) in completed orders. */
public interface DailyItemsRow {

	LocalDate getDay();

	Long getItemsSold();
}
