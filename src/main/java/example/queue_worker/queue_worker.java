package example.queue_worker;

import java.io.IOException;

final class QueueWorker {
    private final InfraiClient client;
    private final String queue;

    QueueWorker(InfraiClient client, String queue) {
        this.client = client;
        this.queue = queue;
    }

    String publish(ImageJob job) throws IOException, InterruptedException {
        if (!job.account().mayProcessImages()) {
            throw new IllegalStateException("tenant account is not eligible for image processing");
        }
        return client.post("/v1/queue/publish", "{\"queue\":\"" + queue + "\",\"payload\":" + job.queuePayload() + "}");
    }

    String processOne(ImageJob job) throws IOException, InterruptedException {
        client.post("/v1/queue/consume", "{\"queue\":\"" + queue + "\",\"max_messages\":1,\"visibility_timeout\":60}");
        return client.post("/v1/image/resize", job.resizeRequest());
    }
}
