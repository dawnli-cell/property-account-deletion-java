package com.example.property;

import java.util.ArrayList;
import java.util.List;

public final class AccountDeletionTest {
    public static void main(String[] args) throws Exception {
        List<String> calls = new ArrayList<>();
        InfraiClient client = new InfraiClient("https://api.infrai.cc/v1", "test-key", (method, path, body) -> {
            calls.add(method + " " + path + " " + body);
            if (path.contains("list_for_user")) return new InfraiClient.Response(200, "{\"ok\":true,\"data\":[\"s-1\",\"s-2\"]}", null);
            return new InfraiClient.Response(200, "{\"ok\":true,\"data\":{}}", null);
        });
        List<String> removed = new ArrayList<>();
        TenantAccount account = new TenantAccount("tenant-42", "user-42", "key-7", List.of("repair"), List.of("lease"), List.of("inspection"));
        String result = new DeletionService(client, removed::add).delete(account);
        if (!"DELETED".equals(result) || calls.size() != 4 || !calls.get(1).contains("\"session_id\":\"s-1\"") || !calls.get(3).startsWith("DELETE /account/keys/revoke/key-7")) throw new AssertionError(calls.toString());
        if (!removed.equals(List.of("tenant-42"))) throw new AssertionError(removed.toString());
        System.out.println("deletion decision passed");
    }
}
