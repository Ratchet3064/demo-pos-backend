package me.asell.demo_pos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A shop customer (spec §4.4). Customers are deactivated, never deleted, because orders
 * reference them.
 */
@Entity
@Table(name = "customers", indexes = @Index(name = "idx_customers_name", columnList = "name"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Customer extends BaseEntity {

	@Column(nullable = false, length = 100)
	private String name;

	/** Sri Lankan number: 10 digits starting with 0. */
	@Column(nullable = false, unique = true, length = 10)
	private String phone;

	@Column(length = 150)
	private String email;

	@Column(length = 255)
	private String address;

	@Builder.Default
	@Column(nullable = false)
	private boolean active = true;
}
