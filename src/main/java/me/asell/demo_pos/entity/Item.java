package me.asell.demo_pos.entity;

import java.math.BigDecimal;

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
 * A product for sale. Stock only changes through StockService, which logs every change as a
 * {@link StockMovement}. Items are deactivated, never deleted, because orders reference them.
 */
@Entity
@Table(name = "items", indexes = {
		@Index(name = "idx_items_name", columnList = "name"),
		@Index(name = "idx_items_category", columnList = "category") })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Item extends BaseEntity {

	public static final String DEFAULT_UNIT = "pcs";

	@Column(nullable = false, unique = true, length = 50)
	private String sku;

	@Column(nullable = false, length = 150)
	private String name;

	@Column(length = 60)
	private String category;

	@Builder.Default
	@Column(nullable = false, length = 20)
	private String unit = DEFAULT_UNIT;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal costPrice;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal sellingPrice;

	@Column(nullable = false)
	private int stockQuantity;

	@Builder.Default
	@Column(nullable = false)
	private int reorderLevel = 10;

	@Builder.Default
	@Column(nullable = false)
	private boolean active = true;

	/** At or below the reorder level (spec §4.9.3). */
	public boolean isLowStock() {
		return stockQuantity <= reorderLevel;
	}
}
