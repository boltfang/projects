package com.bankapp.Config;

import com.bankapp.Dao.ActivityLogDao;
import com.bankapp.Dao.NoteDao;
import com.bankapp.Dao.mongo.MongoActivityLog;
import com.bankapp.Dao.mongo.MongoNoteDao;
import com.bankapp.Service.ActivityLogService;
import com.bankapp.Service.EmployeeService;
import com.bankapp.Service.NoteService;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Manages MongoDB client lifecycle, database handle, DAO instances, and note/audit service wiring.
 * Implements AutoCloseable so callers can close the underlying MongoClient cleanly.
 */
public class MongoConfig implements AutoCloseable {
    private final MongoClient mongoClient;
    private final MongoDatabase database;
    private final NoteDao noteDao;
    private final ActivityLogDao activityLogDao;
    private final NoteService noteService;
    private final ActivityLogService activityLogService;
    private final EmployeeService employeeService;

    /**
     * Initializes the MongoDB client, database, DAOs, and service dependencies from
     * environment variables first and fallback properties second.
     *
     * @param props optional fallback properties containing mongo.uri and mongo.database
     * @throws IllegalStateException if neither environment variables nor properties provide a URI or database name
     */
    public MongoConfig(Properties props) {
        Properties safeProps = props != null ? props : new Properties();

        String uri = firstNonBlank(System.getenv("MONGO_URI"), safeProps.getProperty("mongo.uri"));
        if (uri == null) {
            throw new IllegalStateException("Missing required MongoDB configuration: set MONGO_URI environment variable.");
        }

        String dbName = firstNonBlank(System.getenv("MONGO_DATABASE"), safeProps.getProperty("mongo.database"));
        if (dbName == null) {
            throw new IllegalStateException("Missing required MongoDB database name: set MONGO_DATABASE or mongo.database.");
        }

        this.mongoClient = MongoClients.create(uri);
        this.database = mongoClient.getDatabase(dbName);

        this.noteDao = new MongoNoteDao(this.database);
        this.activityLogDao = new MongoActivityLog(this.database);

        this.noteService = new NoteService(this.noteDao);
        this.activityLogService = new ActivityLogService(this.activityLogDao);
        this.employeeService = new EmployeeService(this.noteService, this.activityLogService);
    }

    /**
     * Loads key-value properties from a file path if the path is non-blank and exists on disk.
     *
     * @param path path to the properties file
     * @return loaded Properties instance, or an empty Properties instance if the path is blank or missing
     * @throws UncheckedIOException if reading the existing properties file fails
     */
    public static Properties loadProperties(String path) {
        Properties props = new Properties();
        if (path == null || path.isBlank()) {
            return props;
        }
        Path filePath = Path.of(path);
        if (Files.exists(filePath)) {
            try (InputStream in = Files.newInputStream(filePath)) {
                props.load(in);
            } catch (IOException e) {
                throw new UncheckedIOException("Failed to load MongoDB configuration from " + path, e);
            }
        }
        return props;
    }

    public MongoDatabase database() {
        return database;
    }

    public NoteDao noteDao() {
        return noteDao;
    }

    public ActivityLogDao activityLogDao() {
        return activityLogDao;
    }

    public NoteService noteService() {
        return noteService;
    }

    public ActivityLogService activityLogService() {
        return activityLogService;
    }

    public EmployeeService employeeService() {
        return employeeService;
    }

    @Override
    public void close() {
        mongoClient.close();
    }

    private static String firstNonBlank(String... candidates) {
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank()) {
                return candidate.trim();
            }
        }
        return null;
    }
}