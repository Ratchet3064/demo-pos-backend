package me.asell.demo_pos.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import me.asell.demo_pos.entity.Item;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemRepository extends JpaRepository<Item, Long>, JpaSpecificationExecutor<Item> {

	boolean existsBySkuIgnoreCase(String sku);

	boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);

	Optional<Item> findBySkuIgnoreCaseAndActiveTrue(String sku);

	/** Locks the row until the transaction ends, so concurrent stock changes cannot interleave. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select i from Item i where i.id = :id")
	Optional<Item> findByIdForUpdate(@Param("id") Long id);

	@Query("select distinct i.category from Item i where i.category is not null and i.category <> '' order by i.category")
	List<String> findDistinctCategories();
}
