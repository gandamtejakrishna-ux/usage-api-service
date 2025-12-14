package models

case class DailyConsumptionRow(
                                household_id: Int,
                                total_consumption_kwh: Double,
                                reading_count: Long,
                                first_ts: Long,
                                last_ts: Long,
                                generated_at: java.sql.Timestamp
                              )

case class DailyAnomalyRow(
                            household_id: Long,
                            spike_count: Long,
                            drop_count: Long,
                            total_readings: Long,
                            event_day: String,
                            generated_at: String
                          )

case class DailyVoltageStatsRow(
                                 min_voltage: Double,
                                 avg_voltage: Double,
                                 max_voltage: Double,
                                 stddev_voltage: Double,
                                 voltage_count: Long,
                                 event_day: String,
                                 generated_at: String
                               )
