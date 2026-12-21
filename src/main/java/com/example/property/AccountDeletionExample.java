package com.example.property;

import java.util.List;

public final class AccountDeletionExample {
    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            throw new IllegalArgumentException("usage: AccountDeletionExample <tenantId> <userId> <keyId>");
        }
        TenantAccount account = new TenantAccount(args[0], args[1], args[2],
            List.of("leaking tap"), List.of("lease.pdf"), List.of("annual inspection"));
        String result = new DeletionService(new InfraiClient(LayeredConfig.fromEnvironment()), id ->
            System.out.println("local tenant removed: " + id)).delete(account);
        System.out.println(result);
    }
}
