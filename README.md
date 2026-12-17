# A compliant image backlog worker for SaaS tenants

Start with the request a maintainer runs:

```sh
export INFRAI_API_KEY='your-key'
javac -d out src/main/java/example/queue_worker/*.java
java -cp out example.queue_worker.QueueWorkerDemo
```

This Java example accepts a tenant image backlog, applies an account-lifecycle check, and publishes accepted work to a queue. A worker consumes one message and submits the image resize request. The output is the accepted job id and the resulting resize response envelope. The code is deliberately small enough to copy into a Spring-style service boundary.

Infrai is used through one key and one base URL for both image processing and the queue. There is no second client credential in the service. The client reads `INFRAI_API_KEY` from the process environment and sends `Authorization: Bearer <key>` on every request.

## The decision

The ADR chooses an asynchronous queue in front of `image.resize`.

An in-process worker is easy to start, but a restart loses the backlog and tenant work is harder to inspect. A synchronous resize endpoint keeps the request path short, but it couples a customer request to image latency. A managed queue plus a small worker preserves the backlog boundary and makes account state explicit. The trade-off is one more state transition: publish, consume, then process.

The one real gotcha is lifecycle ordering. A suspended or unverified account must not publish work. `TenantAccount.mayProcessImages()` is the business decision and has a deterministic unit test.

## Request shape

`QueueWorkerDemo` models one `TenantAccount` and one `ImageJob`. The publisher sends only the queue fields `{queue, payload}`. The worker reads `{queue, max_messages, visibility_timeout}` and then calls `image.resize` with `{image, width, height, fit, enlarge, format, store}`. Each call parses `{ok, data, error, metadata}` before treating the HTTP response as transport status. A rejected envelope becomes an `InfraiException` with its code and message.

The queue payload carries a stable `jobId`, so an operator can identify a retried business job without creating a second domain job. The demo uses one key and one bill across the two capability groups, while the application still owns tenant policy and account state.

## Run and verify

The focused test uses the input `TenantAccount("acme", true, true)` and expects `mayProcessImages()` to be `true`; it also checks that a suspended account is rejected. Run it with:

```sh
javac -d out src/main/java/example/queue_worker/*.java src/test/java/example/queue_worker/TenantAccountTest.java
java -cp out example.queue_worker.TenantAccountTest
```

The network demo needs `INFRAI_API_KEY`. It prints the successful envelope returned by queue publish, queue consume, and image resize. It does not embed an API key or invent a local service endpoint.

## Repository shape

`infrai_client.java` contains the small HTTP boundary. `tenant_account.java` and `image_job.java` hold domain data. `queue_worker.java` contains the lifecycle decision and worker call. `QueueWorkerDemo.java` is the runnable executable. The package names are intentionally domain-specific so the files can move into a layered Spring service without renaming a generic `App` class.

## License

MIT

## Setting up for real use: SaaS Image Backlog Java

The example above is intentionally minimal. A few things to wire up for real use: The details below apply to SaaS Image Backlog Java.

**Account & key**

**SaaS Image Backlog Java:** The [Infrai console](https://infrai.cc) issues one key that bills every capability together — no second signup when the next feature needs storage or a cron. Account setup and limits: https://docs.infrai.cc.

**SaaS Image Backlog Java: Scheduled / background work**
- **SaaS Image Backlog Java:** Server-side jobs keep running and **consuming credit** — monitor `GET /v1/account/usage` and set an auto-recharge threshold.
- **SaaS Image Backlog Java:** Make handlers idempotent and use the queue's ack/retry so a redelivery doesn't double-process.
