# QuechuaBites backend setup

1. Choose or create a Supabase project only for QuechuaBites.
2. In **SQL Editor**, run `quechuabites_schema.sql` once.
3. In **Authentication > Providers > Email**, keep email/password enabled.
4. During the contest demo, email confirmation can stay enabled; the app will show a clear "check your email" state after sign-up.
5. In **Project Connect**, copy only the project URL and **publishable key**.
6. Add these local values to `local.properties` (this file is already ignored by Git):

```properties
SUPABASE_URL=https://your-project-ref.supabase.co
SUPABASE_PUBLISHABLE_KEY=sb_publishable_...
```

Never add a `service_role` / secret key to the app or repository.

The next app change will add the Kotlin Multiplatform Supabase client, sign-up/sign-in screens, profile upload, and progress synchronization.
