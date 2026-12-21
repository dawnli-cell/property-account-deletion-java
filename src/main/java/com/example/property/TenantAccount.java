package com.example.property;

import java.util.List;

public record TenantAccount(String tenantId, String userId, String keyId,
                            List<String> maintenanceRequests,
                            List<String> tenantDocuments,
                            List<String> inspectionReminders) {}
