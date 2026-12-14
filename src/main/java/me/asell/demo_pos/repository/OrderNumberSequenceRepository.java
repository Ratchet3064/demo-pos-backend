package me.asell.demo_pos.repository;

import java.time.LocalDate;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import me.asell.demo_pos.entity.OrderNumberSequence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderNumberSequenceRepository extends JpaRepository<OrderNumberSequence, LocalDate> {

	/**
	 * Creates the counter row for a day if it does not exist yet. An upsert, so two checkouts
	 * that are the first of the day cannot both try to insert the row.
	 */
	@Modifying
	@Query(value = "insert into order_number_sequence (seq_date, last_number) values (:date, 0) "
			+ "on duplicate key update last_number = last_number", nativeQuery = true)
	void ensureRowExists(@Param("date") LocalDate date);

	/** Locks the day's row until the transaction ends. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from OrderNumberSequence s where s.seqDate = :date")
	Optional<OrderNumberSequence> findForUpdate(@Param("date") LocalDate date);
}
