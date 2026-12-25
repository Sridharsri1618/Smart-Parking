package com.example.smartparking;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(0)
public class BookingStatusSchemaMigration implements CommandLineRunner {

	private static final int REQUIRED_STATUS_LENGTH = 32;

	private final JdbcTemplate jdbcTemplate;

	public BookingStatusSchemaMigration(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public void run(String... args) {
		DatabaseColumn statusColumn = jdbcTemplate.execute(
				(ConnectionCallback<DatabaseColumn>) this::findStatusColumn);
		if (statusColumn == null) {
			throw new IllegalStateException("The bookings.status column was not found.");
		}
		if (statusColumn.isVarchar() && statusColumn.length() >= REQUIRED_STATUS_LENGTH) {
			return;
		}

		String databaseProduct = jdbcTemplate.execute(
				(ConnectionCallback<String>) connection -> connection.getMetaData().getDatabaseProductName());
		if ("MySQL".equalsIgnoreCase(databaseProduct) || "MariaDB".equalsIgnoreCase(databaseProduct)) {
			jdbcTemplate.execute("ALTER TABLE `bookings` MODIFY COLUMN `status` VARCHAR(32) NOT NULL");
		} else if ("H2".equalsIgnoreCase(databaseProduct)) {
			jdbcTemplate.execute("ALTER TABLE bookings ALTER COLUMN status VARCHAR(32) NOT NULL");
		} else {
			throw new IllegalStateException(
					"Cannot widen bookings.status for unsupported database: " + databaseProduct);
		}
	}

	private DatabaseColumn findStatusColumn(Connection connection) throws SQLException {
		DatabaseMetaData metadata = connection.getMetaData();
		String catalog = connection.getCatalog();
		for (String tableName : new String[] { "bookings", "BOOKINGS" }) {
			for (String columnName : new String[] { "status", "STATUS" }) {
				try (ResultSet columns = metadata.getColumns(catalog, null, tableName, columnName)) {
					if (columns.next()) {
						return new DatabaseColumn(
								columns.getString("TYPE_NAME"),
								columns.getInt("COLUMN_SIZE"));
					}
				}
			}
		}
		return null;
	}

	private record DatabaseColumn(String type, int length) {
		boolean isVarchar() {
			return "VARCHAR".equalsIgnoreCase(type)
					|| "CHARACTER VARYING".equalsIgnoreCase(type);
		}
	}
}
