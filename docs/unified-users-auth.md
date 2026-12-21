# Unified users auth — Rider Android notes

- Login still uses `rider.id` as the app session id (`rid`).
- Response may include `user_id` and `type=rider` (mapped on `User` model).
- Password changes go through `rapi/profile.php` / `rapi/pinmatch.php`, which update `users.password` only.
- Backend doc: AdminPhp `docs/android-unified-users-auth.md`.
