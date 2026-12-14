package me.asell.demo_pos.repository;

import me.asell.demo_pos.entity.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

	@EntityGraph(attributePaths = "user")
	Page<StockMovement> findByItemId(Long itemId, Pageable pageable);
}
