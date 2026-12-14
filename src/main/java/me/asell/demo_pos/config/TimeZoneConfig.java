package me.asell.demo_pos.config;

import java.time.Clock;
import java.time.ZoneId;
import java.util.TimeZone;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * All business dates (bills, "today", report buckets) use the shop's time zone (Asia/Colombo).
 * Code that needs the current time injects {@link Clock} so tests can control it.
 */
@Configuration
public class TimeZoneConfig {

	private final ZoneId zoneId;

	public TimeZoneConfig(AppProperties properties) {
		this.zoneId = ZoneId.of(properties.timezone());
		TimeZone.setDefault(TimeZone.getTimeZone(zoneId));
	}

	@Bean
	public Clock clock() {
		return Clock.system(zoneId);
	}
}
