package com.bankapp.config;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;

import java.io.InputStream;
import java.util.Properties;

public class MongoConnectionTest {
    public static void main(String[] args) throws Exception {
        Properties props = new Properties();
        try (InputStream in = MongoConnectionTest.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (in == null) throw new IllegalStateException("application.properties not found");
            props.load(in);
        }

        try (MongoClient client = MongoClients.create(props.getProperty("mongo.uri"))) {
            MongoDatabase db = client.getDatabase(props.getProperty("mongo.database"));
            Document ping = db.runCommand(new Document("ping", 1));
            System.out.println("Connected! " + ping.toJson());
        }
    }
}