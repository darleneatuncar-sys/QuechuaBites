-- Run this once in Supabase Dashboard > SQL Editor for an existing project.
-- Each category is now a single complete lesson: 10, 12, or 14 words at once.

update public.learning_categories
set lesson_count = 1;

-- A user who was partway through an old two-part category restarts that category
-- as one complete lesson; no category is unlocked accidentally.
update public.user_progress
set current_lesson_index = 0,
    updated_at = now()
where current_lesson_index <> 0;
