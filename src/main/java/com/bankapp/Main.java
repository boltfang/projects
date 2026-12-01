package com.bankapp;

import com.bankapp.Config.ConnectionUtil;
import com.bankapp.Config.MongoConfig;
import com.bankapp.Service.ActivityLogService;
import com.bankapp.Service.EmployeeService;
import com.bankapp.Service.NoteService;
import DAO.EmployeeDAO;
import DAO.impl.EmployeeDAOImpl;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

public class Main {
    public static void main(String[] args) {
        Properties mongoProps = MongoConfig.loadProperties("src/main/resources/application.properties");
        EmployeeDAO employeeDao = new EmployeeDAOImpl();

        verifyPostgresConnection();

        try (MongoConfig mongoConfig = new MongoConfig(mongoProps)) {
            NoteService noteService = mongoConfig.noteService();
            ActivityLogService activityLogService = mongoConfig.activityLogService();
            EmployeeService employeeService = new EmployeeService(employeeDao, noteService, activityLogService);

            runApp(employeeService, noteService, activityLogService);
        }
    }

    private static void verifyPostgresConnection() {
        try (Connection conn = ConnectionUtil.getConnection()) {
            if (conn == null || conn.isClosed()) {
                throw new IllegalStateException("PostgreSQL connection could not be opened.");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to connect to PostgreSQL.", e);
        }
    }

    private static void runApp(
            EmployeeService employeeService,
            NoteService noteService,
            ActivityLogService activityLogService
    ) {
    }
}