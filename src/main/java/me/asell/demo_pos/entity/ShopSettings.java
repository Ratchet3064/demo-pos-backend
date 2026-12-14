package me.asell.demo_pos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * The single shop settings row (spec §4.10): printed at the top and bottom of every bill.
 */
@Entity
@Table(name = "shop_settings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShopSettings extends BaseEntity {

	@Column(nullable = false, length = 100)
	private String shopName;

	@Column(length = 255)
	private String address;

	@Column(length = 20)
	private String phone;

	@Column(length = 255)
	private String receiptFooter;
}
