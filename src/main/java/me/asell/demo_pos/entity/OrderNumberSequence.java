package me.asell.demo_pos.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Daily counter for order numbers (INV-YYYYMMDD-NNNN). The row for today is locked while a
 * number is taken, so concurrent checkouts never get the same number.
 */
@Entity
@Table(name = "order_number_sequence")
@Getter
@Setter
@NoArgsConstructor
public class OrderNumberSequence {

	@Id
	private LocalDate seqDate;

	/** Not "last_value": that is a reserved word in MySQL 8 (a window function). */
	@Column(nullable = false)
	private int lastNumber;
}
