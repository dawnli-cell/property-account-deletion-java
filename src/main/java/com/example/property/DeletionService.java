package com.example.property;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DeletionService {
    private static final Pattern SESSION_ID = Pattern.compile("\\\"session_id\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"");

    public interface TenantStore { void delete(String tenantId); }
    private final InfraiClient client; private final TenantStore store;
    public DeletionService(InfraiClient client, TenantStore store) { this.client = client; this.store = store; }
    public String delete(TenantAccount account) throws Exception {
        String sessions = client.listSessions(account.userId());
        Matcher sessionObjects = SESSION_ID.matcher(sessions);
        boolean foundItems = sessions.contains("\"items\":[");
        if (foundItems) {
            while (sessionObjects.find()) client.revokeSession(sessionObjects.group(1));
        } else {
            int start = sessions.indexOf("\"data\":[") + 8;
            int end = sessions.indexOf("]", start);
            if (start < 8 || end < 0) throw new IllegalStateException("session data is missing");
            for (String sessionId : sessions.substring(start, end).replace("\"", "").split(",")) {
                if (!sessionId.isBlank()) client.revokeSession(sessionId.trim());
            }
        }
        client.revokeKey(account.keyId()); store.delete(account.tenantId()); return "DELETED";
    }
}
