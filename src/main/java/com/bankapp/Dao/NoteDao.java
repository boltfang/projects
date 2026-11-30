package com.bankapp.Dao;

import com.bankapp.Models.AccountNote;
import com.bankapp.Models.NoteFilter;
import java.util.List;
import java.util.Set;

public interface NoteDao {
    AccountNote insert(AccountNote note);
    List<AccountNote> findByAccount(long accountId, NoteFilter filter);
    List<AccountNote> findByTags(Set<String> tags, boolean matchAll, Long accountId);
    Set<String> findDistinctTags();
    List<Long> findAccountsWithOpenSuspiciousFlags();
}