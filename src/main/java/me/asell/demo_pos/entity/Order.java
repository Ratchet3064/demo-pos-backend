package me.asell.demo_pos.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import me.asell.demo_pos.entity.enums.DiscountType;
import me.asell.demo_pos.entity.enums.OrderStatus;
import me.asell.demo_pos.entity.enums.PaymentMethod;

/**
 * A completed sale (spec §5). All totals are calculated by the backend at checkout and stored,
 * so reports and reprinted bills never depend on current item prices.
 */
@Entity
@Table(name = "orders", indexes = {
		@Index(name = "idx_orders_order_date", columnList = "order_date"),
		@Index(name = "idx_orders_status", columnList = "status") })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order extends BaseEntity {

	/** INV-YYYYMMDD-NNNN */
	@Column(nullable = false, unique = true, length = 20)
	private String orderNumber;

	/** Shop-local (Asia/Colombo) time of the sale. */
	@Column(nullable = false)
	private LocalDateTime orderDate;

	/** Null for a walk-in customer. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "customer_id")
	private Customer customer;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "cashier_id", nullable = false)
	private User cashier;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal subtotal;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private DiscountType discountType;

	/** The percentage (PERCENTAGE) or Rs. amount (FIXED) entered; 0.00 for NONE. */
	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal discountValue;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal discountAmount;

	@Column(length = 255)
	private String discountNote;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal total;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal totalCost;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal profit;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private PaymentMethod paymentMethod;

	/** CASH only. */
	@Column(precision = 12, scale = 2)
	private BigDecimal amountTendered;

	/** CASH only. */
	@Column(precision = 12, scale = 2)
	private BigDecimal changeAmount;

	/** CARD only, optional (e.g. last 4 digits). */
	@Column(length = 50)
	private String cardReference;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private OrderStatus status;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "voided_by")
	private User voidedBy;

	private LocalDateTime voidedAt;

	@Column(length = 255)
	private String voidReason;

	@Builder.Default
	@OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id")
	private List<OrderItem> lines = new ArrayList<>();

	public void addLine(OrderItem line) {
		line.setOrder(this);
		lines.add(line);
	}

	/** Total number of units sold ("Items: 5" on the bill). */
	public int getItemCount() {
		return lines.stream().mapToInt(OrderItem::getQuantity).sum();
	}
}
