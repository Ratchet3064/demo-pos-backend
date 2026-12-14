package me.asell.demo_pos.repository;

import java.util.Optional;

import me.asell.demo_pos.entity.ShopSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShopSettingsRepository extends JpaRepository<ShopSettings, Long> {

	/** There is only ever one row. */
	Optional<ShopSettings> findFirstByOrderByIdAsc();
}
