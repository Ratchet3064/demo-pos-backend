package me.asell.demo_pos.repository;

import java.time.LocalDateTime;
import java.util.List;

import me.asell.demo_pos.entity.Order;
import me.asell.demo_pos.entity.enums.OrderStatus;
import me.asell.demo_pos.repository.projection.DailyItemsRow;
import me.asell.demo_pos.repository.projection.DailySalesRow;
import me.asell.demo_pos.repository.projection.DiscountedLineRow;
import me.asell.demo_pos.repository.projection.ItemSalesRow;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/**
 * Report aggregation, done in SQL (spec §10: about 10k orders in under 2 s). Order dates are
 * stored in shop time, so the date part of {@code orderDate} is the shop's calendar day. Ranges
 * are half-open: {@code from <= orderDate < to}. Pass {@link OrderStatus#COMPLETED} as status so
 * voided orders are left out.
 */
public interface ReportRepository extends Repository<Order, Long> {

	@Query("""
			select cast(o.orderDate as LocalDate) as day, count(o) as orders, sum(o.subtotal) as grossSales,
			       sum(o.discountAmount) as discounts, sum(o.total) as netRevenue, sum(o.totalCost) as cogs
			from Order o
			where o.status = :status and o.orderDate >= :from and o.orderDate < :to
			group by cast(o.orderDate as LocalDate)
			""")
	List<DailySalesRow> dailySales(OrderStatus status, LocalDateTime from, LocalDateTime to);

	@Query("""
			select cast(o.orderDate as LocalDate) as day, sum(l.quantity) as itemsSold
			from OrderItem l join l.order o
			where o.status = :status and o.orderDate >= :from and o.orderDate < :to
			group by cast(o.orderDate as LocalDate)
			""")
	List<DailyItemsRow> dailyItemsSold(OrderStatus status, LocalDateTime from, LocalDateTime to);

	/** Per-item totals of orders without a discount: their line totals are already net revenue. */
	@Query("""
			select i.id as itemId, i.sku as sku, i.name as name, sum(l.quantity) as quantity,
			       sum(l.lineTotal) as revenue, sum(l.lineCost) as cost
			from OrderItem l join l.order o join l.item i
			where o.status = :status and o.orderDate >= :from and o.orderDate < :to and o.discountAmount = 0
			group by i.id, i.sku, i.name
			""")
	List<ItemSalesRow> itemSalesWithoutDiscount(OrderStatus status, LocalDateTime from, LocalDateTime to);

	/** Lines of discounted orders, grouped by order and in line order, to share each discount out. */
	@Query("""
			select o.id as orderId, o.subtotal as subtotal, o.discountAmount as discountAmount,
			       i.id as itemId, i.sku as sku, i.name as name, l.quantity as quantity,
			       l.lineTotal as lineTotal, l.lineCost as lineCost
			from OrderItem l join l.order o join l.item i
			where o.status = :status and o.orderDate >= :from and o.orderDate < :to and o.discountAmount > 0
			order by o.id, l.id
			""")
	List<DiscountedLineRow> discountedLines(OrderStatus status, LocalDateTime from, LocalDateTime to);
}
