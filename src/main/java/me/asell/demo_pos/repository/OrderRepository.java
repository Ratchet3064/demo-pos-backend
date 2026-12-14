package me.asell.demo_pos.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import me.asell.demo_pos.entity.Order;
import me.asell.demo_pos.entity.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

	/** An order with everything the bill needs, in one query. */
	@EntityGraph(attributePaths = { "lines", "customer", "cashier", "voidedBy" })
	@Query("select o from Order o where o.id = :id")
	Optional<Order> findWithDetailsById(@Param("id") Long id);

	/** Locks the order row so two admins cannot void it at the same time. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select o from Order o where o.id = :id")
	Optional<Order> findByIdForUpdate(@Param("id") Long id);

	/** List rows with customer and cashier loaded in the same query (no N+1). */
	@Override
	@EntityGraph(attributePaths = { "customer", "cashier" })
	Page<Order> findAll(Specification<Order> spec, Pageable pageable);

	long countByCustomerIdAndStatus(Long customerId, OrderStatus status);

	boolean existsByOrderDateBefore(LocalDateTime date);

	boolean existsByOrderDateGreaterThanEqualAndOrderDateLessThan(LocalDateTime from, LocalDateTime to);

	@Query("select coalesce(sum(o.total), 0) from Order o where o.customer.id = :customerId and o.status = :status")
	BigDecimal sumTotalByCustomerIdAndStatus(@Param("customerId") Long customerId, @Param("status") OrderStatus status);
}
