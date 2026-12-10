# Email encryption recovery notes

`users.email` contains an AES-GCM envelope after migration V18, and
`users.email_lookup_hash` contains the corresponding HMAC lookup value. V20
makes the lookup hash non-null and removes `email_plaintext_backup`.

## Current migration constraint

Flyway runs all pending SQL migrations before Spring `ApplicationRunner`s.
Consequently, a database restored from before V18 must **not** be started with
the current application artifact: Flyway can apply V18 and V20 in one startup,
before `UserEmailEncryptionMigrationRunner` has encrypted legacy addresses
and populated their hashes. V20 is already applied in production, so do not
edit or replace that migration to address restore behavior.

No pre-V18 restore procedure is currently automated. Treat a restore from a
pre-V18 backup as blocked until a separately tested, staged migration and
backfill procedure is prepared. Do not run the current application against
that restore or attempt to repair it by changing migration history.

## Safe restore checks

For a restore from a backup known to have completed V20:

1. Restore to an isolated database first and verify the V18, V19, and V20
   rows are successful in `flyway_schema_history`.
2. Verify `users.email` and `users.email_lookup_hash` are `NOT NULL`, and
   `email_plaintext_backup` is absent.
3. Verify there are no plaintext-form emails and no missing hashes:

   ```sql
   SELECT
       COUNT(*) FILTER (WHERE email NOT LIKE 'v1:%') AS plaintext_emails,
       COUNT(*) FILTER (WHERE email_lookup_hash IS NULL) AS missing_hashes
   FROM users;
   ```

   Both counts must be zero. Run this as a read-only check.
4. Start the application only when the encryption and HMAC keys match the
   backup. Do not rotate or replace those keys as part of database recovery.

If any check fails, stop and investigate in the isolated environment; do not
point the production application at the database.
