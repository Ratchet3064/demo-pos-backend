package me.asell.demo_pos.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import lombok.RequiredArgsConstructor;
import me.asell.demo_pos.entity.OrderNumberSequence;
import me.asell.demo_pos.repository.OrderNumberSequenceRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Order numbers INV-YYYYMMDD-NNNN, counting from 0001 each day (spec §4.5.5). The day's counter
 * row stays locked until the checkout transaction ends, so numbers are unique and gap-free.
 */
@Component
@RequiredArgsConstructor
public class OrderNumberGenerator {

	private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;

	private final OrderNumberSequenceRepository sequenceRepository;

	@Transactional(propagation = Propagation.MANDATORY)
	public String next(LocalDate date) {
		sequenceRepository.ensureRowExists(date);
		OrderNumberSequence sequence = sequenceRepository.findForUpdate(date)
				.orElseThrow(() -> new IllegalStateException("Order number sequence row missing for " + date));
		sequence.setLastNumber(sequence.getLastNumber() + 1);
		return format(date, sequence.getLastNumber());
	}

	static String format(LocalDate date, int value) {
		return "INV-" + date.format(DATE) + "-" + String.format("%04d", value);
	}
}
