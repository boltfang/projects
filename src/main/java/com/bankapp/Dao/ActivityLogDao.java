package com.bankapp.Dao;

import com.bankapp.Models.ActivityLog;
import com.bankapp.Models.LogFilter;
import java.util.List;

public interface ActivityLogDao {
    ActivityLog insert(ActivityLog log);
    List<ActivityLog> find(LogFilter filter);
}