package example.queue_worker;

record ImageJob(String jobId, TenantAccount account, String image, int width, int height) {
    String queuePayload() {
        return "{\"jobId\":\"" + jobId + "\",\"tenantId\":\"" + account.tenantId() + "\",\"image\":\"" + image + "\",\"width\":" + width + ",\"height\":" + height + "}";
    }

    String resizeRequest() {
        return "{\"image\":\"" + image + "\",\"width\":" + width + ",\"height\":" + height + ",\"fit\":\"contain\",\"enlarge\":false,\"format\":\"webp\",\"store\":false}";
    }
}
