# Atlas Forge Platform API Guide

The Atlas Forge platform API is a fictional HTTP API used in this portfolio sample. Base URL: https://api.atlasforge.example/v1. All requests and responses use JSON. Errors use the problem+json media type.

The platform API rate limit is 120 requests per minute for each access token, with a burst allowance of 30 requests. When the limit is exceeded the API returns HTTP 429 and a Retry-After header. The quota resets on a rolling 60-second window, not at the top of the minute.

Authentication uses a bearer token. Send POST /v1/auth/token with client_id and client_secret. Access tokens expire after 60 minutes. Refresh tokens expire after 14 days. Send the access token in the Authorization header as Bearer followed by the token.

POST /v1/payments requires an Idempotency-Key header. Replaying the same key within 24 hours returns the original response and does not create a second payment. Keys are scoped to the client id.

List endpoints use cursor pagination. The default page size is 20 and the maximum is 100. Pass the next_cursor value from the previous response. A missing cursor starts at the beginning of the collection.

The API is versioned in the URL path. A version is announced deprecated with a Sunset header at least 90 days before it is removed. Webhooks are signed with HMAC-SHA256. The signature is sent in the X-Atlas-Signature header as a hex digest of the raw request body, using the endpoint secret.

Sandbox keys start with sk_test_ and never move money. Live keys start with sk_live_ and are shown only once, when they are created.
