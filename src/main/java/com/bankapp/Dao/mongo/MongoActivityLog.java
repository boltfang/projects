package com.bankapp.Dao.mongo;

import com.bankapp.Dao.ActivityLogDao;
import com.bankapp.Models.ActionType;
import com.bankapp.Models.ActivityLog;
import com.bankapp.Models.LogFilter;
import com.bankapp.Exception.DataAccessException;
import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class MongoActivityLog implements ActivityLogDao {
    private final MongoCollection<Document> logs;

    public MongoActivityLog(MongoDatabase db) {
        this.logs = db.getCollection("activity_logs");
        try {
            logs.createIndex(Indexes.compoundIndex(Indexes.ascending("accountId"), Indexes.descending("timestamp")));
            logs.createIndex(Indexes.compoundIndex(Indexes.ascending("employeeId"), Indexes.descending("timestamp")));
            logs.createIndex(Indexes.ascending("action"));
        } catch (MongoException e) {
            throw new DataAccessException("Failed to create activity log indexes", e);
        }
    }

    @Override
    public ActivityLog insert(ActivityLog log) {
        if (log == null) {
            throw new IllegalArgumentException("Log must not be null");
        }
        try {
            Document doc = new Document("employeeId", log.employeeId())
                    .append("accountId", log.accountId())
                    .append("customerId", log.customerId())
                    .append("action", log.action().name())
                    .append("timestamp", Date.from(log.timestamp()))
                    .append("details", log.details());
            logs.insertOne(doc);
            return new ActivityLog(doc.getObjectId("_id").toHexString(), log.employeeId(),
                    log.action(), log.customerId(), log.accountId(), log.timestamp(), log.details());
        } catch (MongoException e) {
            throw new DataAccessException("Failed to save activity log", e);
        }
    }

    @Override
    public List<ActivityLog> find(LogFilter filter) {
        LogFilter activeFilter = filter != null ? filter : LogFilter.none();
        List<Bson> conditions = new ArrayList<>();
        if (activeFilter.employeeId() != null) {
            conditions.add(Filters.eq("employeeId", activeFilter.employeeId()));
        }
        if (activeFilter.accountId() != null) {
            conditions.add(Filters.eq("accountId", activeFilter.accountId()));
        }
        if (activeFilter.action() != null) {
            conditions.add(Filters.eq("action", activeFilter.action().name()));
        }
        if (activeFilter.from() != null) {
            conditions.add(Filters.gte("timestamp", Date.from(activeFilter.from())));
        }
        if (activeFilter.to() != null) {
            conditions.add(Filters.lte("timestamp", Date.from(activeFilter.to())));
        }
        Bson query = conditions.isEmpty() ? new Document() : Filters.and(conditions);

        try {
            List<ActivityLog> result = new ArrayList<>();
            for (Document doc : logs.find(query).sort(Sorts.descending("timestamp"))) {
                result.add(toActivityLog(doc));
            }
            return result;
        } catch (MongoException e) {
            throw new DataAccessException("Failed to query activity logs", e);
        }
    }

    private ActivityLog toActivityLog(Document doc) {
        if (doc == null) {
            throw new IllegalArgumentException("Document must not be null");
        }
        return new ActivityLog(
                doc.getObjectId("_id").toHexString(),
                toLong(doc.get("employeeId")),
                ActionType.valueOf(doc.getString("action")),
                toLong(doc.get("customerId")),
                toLong(doc.get("accountId")),
                doc.getDate("timestamp").toInstant(),
                doc.getString("details"));
    }

    private Long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }
}