package me.asell.demo_pos.repository;

import java.math.BigDecimal;
import java.util.Optional;

import me.asell.demo_pos.entity.Order;
import me.asell.demo_pos.entity.enums.OrderStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

	/** An order with everything the bill needs, in one query. */
	@EntityGraph(attributePaths = { "lines", "customer", "cashier", "voidedBy" })
	@Query("select o from Order o where o.id = :id")
	Optional<Order> findWithDetailsById(@Param("id") Long id);

	long countByCustomerIdAndStatus(Long customerId, OrderStatus status);

	@Query("select coalesce(sum(o.total), 0) from Order o where o.customer.id = :customerId and o.status = :status")
	BigDecimal sumTotalByCustomerIdAndStatus(@Param("customerId") Long customerId, @Param("status") OrderStatus status);
}
