package example.queue_worker;

public final class TenantAccountTest {
    public static void main(String[] args) {
        TenantAccount ready = new TenantAccount("acme", true, true);
        TenantAccount suspended = new TenantAccount("acme", true, false);
        if (!ready.mayProcessImages()) {
            throw new AssertionError("an onboarded active account should enter the image backlog");
        }
        if (suspended.mayProcessImages()) {
            throw new AssertionError("a suspended account must stay out of the image backlog");
        }
        System.out.println("TenantAccountTest passed");
    }
}
