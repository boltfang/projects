package com.bankapp;

import com.bankapp.Config.MongoConfig;
import com.bankapp.Services.ActivityLogService;
import com.bankapp.Services.EmployeeService;
import com.bankapp.Services.NoteService;

import java.util.Properties;

public class Main {
    public static void main(String[] args) {
        Properties props = MongoConfig.loadProperties("application.properties");

        try (MongoConfig mongoConfig = new MongoConfig(props)) {
            NoteService noteService = mongoConfig.noteService();
            ActivityLogService activityLogService = mongoConfig.activityLogService();
            EmployeeService employeeService = mongoConfig.employeeService();

            runApp(employeeService, noteService, activityLogService);
        }
    }

    private static void runApp(EmployeeService employeeService, NoteService noteService, ActivityLogService activityLogService) {
    }
}