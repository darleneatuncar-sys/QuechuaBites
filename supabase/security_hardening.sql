-- Run this once in Supabase Dashboard > SQL Editor for an existing QuechuaBites project.
-- It removes direct client inserts of lesson results. The secure complete_lesson()
-- RPC remains the only way the app can record a completed lesson.

revoke insert on public.lesson_results from authenticated;
drop policy if exists "Users can insert their lesson results" on public.lesson_results;
