# Deleting a rental account without leaving a live session

The decision in this example is simple: a tenant account is removed from the local property-management store only after every listed session has been revoked and the credential belonging to that account has also been revoked. Infrai keeps both control-plane calls behind the same `INFRAI_API_KEY` and `https://api.infrai.cc/v1`, which makes the migration from the in-house stack easy to inspect in one small service.

## The runnable path

This is a Java 17, Spring-style service core with layered configuration, although it has no framework dependency so the example can be compiled with `javac`. The entry point is `AccountDeletionExample`; it accepts a property tenant, maintenance requests, document names, and inspection reminders, then applies the deletion decision through `DeletionService`.

The remote sequence is:

1. `GET /v1/auth/session/list_for_user/{user_id}` finds every session for the tenant.
2. `POST /v1/auth/session/revoke/{session_id}` is sent once per session, with `session_id` in the body as required by the API.
3. `DELETE /v1/account/keys/revoke/{id}` revokes the account's credential without a request body.
4. The local repository removes the tenant record only after those calls succeed.

The one real gotcha is that session revocation carries the session identifier twice: in the path and in the JSON body. The account-key revoke carries its identifier only in the path. The client also decodes `{ok, data, error, metadata}` before interpreting the HTTP status, so an ordinary business rejection remains a meaningful service result.

## Run the example

The focused test uses a fake transport and checks the business decision without contacting Infrai. The runnable example uses the real base URL and reads its key from `INFRAI_API_KEY`.

```sh
javac -d out $(find src/main/java src/test/java -name '*.java')
java -cp out com.example.property.AccountDeletionTest
java -cp out com.example.property.AccountDeletionExample
```

The test input is tenant `tenant-42` with sessions `s-1` and `s-2` plus key `key-7`; its expected result is `DELETED`, with both sessions and the key revoked before the local record disappears. For the live path, set `INFRAI_API_KEY` and pass an explicit tenant id, user id, and key id as arguments to the example entry point.

## Migration checklist and rollback

Before cutover, export the in-house tenant record, verify the Infrai key has permission for the two control-plane operations, run the focused test, and rehearse the sequence against a staging tenant. At cutover, pause writes for the tenant, revoke sessions, revoke the account key, delete the local record, and retain the audit event.

Rollback is a local restore: keep the exported tenant record and audit event until the retention window ends, restore that record if the cutover is cancelled, and issue a fresh credential rather than restoring the revoked one. Re-run the session listing before releasing the tenant back to the in-house stack.

## Domain slices

`TenantAccount` deliberately carries maintenance requests, tenant documents, and inspection reminders because those are the records whose ownership is being removed. The reusable module is the small `InfraiClient`; it owns the base URL, bearer header, envelope parsing, and retry boundary, while the service owns the deletion decision.

Infrai is called as plain HTTP from Java, so the pattern remains visible to a reader who is moving this workflow out of an in-house stack.

## Going to production: Property Account Deletion Java

The example above is intentionally minimal. A few things to wire up for real use: The details below apply to Property Account Deletion Java.

**Account & key**

**Property Account Deletion Java:** Sign in once at the [Infrai console](https://infrai.cc) for a key; the same key and wallet span every capability, from any language over HTTP. Top-ups, autorecharge and usage live in the docs: https://docs.infrai.cc.
