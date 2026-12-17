package example.queue_worker;

public final class QueueWorkerDemo {
    public static void main(String[] args) throws Exception {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("Set INFRAI_API_KEY before running the demo");
        }
        TenantAccount account = new TenantAccount("tenant-acme", true, true);
        ImageJob job = new ImageJob("job-1001", account, "uploaded-image-1001", 1200, 800);
        QueueWorker worker = new QueueWorker(new InfraiClient(key), "saas-image-backlog");
        System.out.println(worker.publish(job));
        System.out.println(worker.processOne(job));
    }
}
