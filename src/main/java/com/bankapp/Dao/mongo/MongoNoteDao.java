package com.bankapp.Dao.mongo;

import com.bankapp.Models.AccountNote;
import com.bankapp.Models.NoteFilter;
import com.bankapp.Dao.NoteDao;
import com.bankapp.Exception.DataAccessException;
import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.util.*;

public class MongoNoteDao implements NoteDao {
    private static final String SUSPICIOUS = "suspicious-activity";
    private static final String RESOLVED = "resolved";

    private final MongoCollection<Document> notes;

    public MongoNoteDao(MongoDatabase db) {
        this.notes = db.getCollection("account_notes");
        try {
            notes.createIndex(Indexes.ascending("tags"));
            notes.createIndex(Indexes.compoundIndex(Indexes.ascending("accountId"), Indexes.descending("createdAt")));
        } catch (MongoException e) {
            throw new DataAccessException("Failed to create note indexes", e);
        }
    }

    @Override
    public AccountNote insert(AccountNote n) {
        if (n == null) {
            throw new IllegalArgumentException("Account Note must not be null");
        }
        try {
            Document doc = new Document("accountId", n.accountId())
                    .append("employeeId", n.employeeId())
                    .append("text", n.text())
                    .append("tags", n.tags())
                    .append("createdAt", Date.from(n.createdAt()))
                    .append("transactionId", n.transactionId());
            notes.insertOne(doc);
            return new AccountNote(doc.getObjectId("_id").toHexString(), n.accountId(),
                    n.employeeId(), n.text(), n.tags(), n.createdAt(), n.transactionId());
        } catch (MongoException e) {
            throw new DataAccessException("Failed to save note", e);
        }
    }

    @Override 
    public List<AccountNote> findByAccount(long accountId, NoteFilter filter) {
        NoteFilter activeFilter = filter != null ? filter : NoteFilter.none();
        List<Bson> conditions = new ArrayList<>();
        conditions.add(Filters.eq("accountId", accountId));

        if (activeFilter.tags() != null && !activeFilter.tags().isEmpty()) 
            conditions.add(tagCondition(activeFilter.tags(), activeFilter.matchAllTags()));
        if (activeFilter.employeeId() != null) 
            conditions.add(Filters.eq("employeeId", activeFilter.employeeId()));
        if (activeFilter.from() != null) 
            conditions.add(Filters.gte("createdAt", Date.from(activeFilter.from())));
        if (activeFilter.to() != null) 
            conditions.add(Filters.lte("createdAt", Date.from(activeFilter.to())));

        return query(Filters.and(conditions));
    } 

    @Override
    public List<AccountNote> findByTags(Set<String> tags, boolean matchAll, Long accountId) {
        Bson filter = tagCondition(tags, matchAll);
        if (accountId != null) filter = Filters.and(filter, Filters.eq("accountId", accountId));
        return query(filter);
    }

    @Override
    public Set<String> findDistinctTags() {
        try {
            return notes.distinct("tags", String.class).into(new HashSet<>());
        } catch (MongoException e) {
            throw new DataAccessException("Failed to find all tags", e);
        }
    }

    @Override
    public List<Long> findAccountsWithOpenSuspiciousFlags() {
        try {
            Set<Long> accountFlags = new TreeSet<>();
            for (Document doc : notes.find(Filters.in("tags", SUSPICIOUS, RESOLVED)).sort(Sorts.ascending("createdAt"))) {
                long accountId = doc.getLong("accountId");
                List<String> tags = doc.getList("tags", String.class);
                if (tags == null) {
                    continue;
                }
                if (tags.contains(RESOLVED)) {
                    accountFlags.remove(accountId);
                } else if (tags.contains(SUSPICIOUS)) {
                    accountFlags.add(accountId);
                }
            }
            
            return new ArrayList<>(accountFlags);
        } catch (MongoException e) {
            throw new DataAccessException("Failed to find accounts with open suspicious flags", e);
        }
    }
    
    private Bson tagCondition(Set<String> tags, boolean matchAll) {
        return matchAll ? Filters.all("tags", tags) : Filters.in("tags", tags);
    }

    private List<AccountNote> query(Bson filter) {
        try {
            List<AccountNote> result = new ArrayList<>();
            for (Document doc : notes.find(filter).sort(Sorts.descending("createdAt"))) {
                result.add(toAccountNote(doc));
            }
            return result;
        } catch (MongoException e) {
            throw new DataAccessException("Failed to query notes", e);
        }
    }

    private AccountNote toAccountNote(Document doc) {
        if (doc == null) {
            throw new IllegalArgumentException("Document must not be null");
        }
        ObjectId objectId = doc.getObjectId("_id");
        String id = objectId != null ? objectId.toHexString() : null;

        Date created = doc.getDate("createdAt");
        Instant createdAt = created != null ? created.toInstant() : null;

        List<String> tags = doc.getList("tags", String.class);
        Long tx = toLong(doc.get("transactionId"));

        return new AccountNote(
                id,
                toLongPrimitive(doc.get("accountId")),
                toLongPrimitive(doc.get("employeeId")),
                doc.getString("text"),
                tags != null ? tags : List.of(),
                createdAt,
                tx
        );
    }

    private Long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }

    private long toLongPrimitive(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }
}