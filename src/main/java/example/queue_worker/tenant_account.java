package example.queue_worker;

record TenantAccount(String tenantId, boolean onboardingComplete, boolean active) {
    boolean mayProcessImages() {
        return !tenantId.isBlank() && onboardingComplete && active;
    }
}
