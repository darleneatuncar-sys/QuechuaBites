-- QuechuaBites: initial database schema
-- Run this once in Supabase Dashboard > SQL Editor after choosing the QuechuaBites project.
-- The app only uses the publishable key. Never put a service_role/secret key in the app.

create extension if not exists pgcrypto;

create table public.learning_categories (
  category_key text primary key,
  position smallint not null unique check (position >= 0),
  lesson_count smallint not null check (lesson_count > 0)
);

insert into public.learning_categories (category_key, position, lesson_count) values
  ('greetings', 0, 1),
  ('family', 1, 1),
  ('body', 2, 1),
  ('nature', 3, 1),
  ('animals', 4, 1),
  ('food', 5, 1),
  ('home', 6, 1),
  ('time', 7, 1),
  ('verbs', 8, 1)
on conflict (category_key) do update
  set position = excluded.position,
      lesson_count = excluded.lesson_count;

create table public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null check (char_length(trim(display_name)) between 1 and 60),
  learning_purpose text not null,
  experience_level text not null,
  daily_minutes smallint not null check (daily_minutes in (5, 10, 15, 20)),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table public.user_progress (
  user_id uuid primary key references auth.users(id) on delete cascade,
  current_category_index smallint not null default 0 check (current_category_index >= 0),
  current_lesson_index smallint not null default 0 check (current_lesson_index >= 0),
  completed_category_count smallint not null default 0 check (completed_category_count >= 0),
  updated_at timestamptz not null default now()
);

create table public.lesson_results (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  category_key text not null references public.learning_categories(category_key),
  lesson_index smallint not null check (lesson_index >= 0),
  exercise_count smallint not null check (exercise_count > 0),
  correct_answers smallint not null check (correct_answers between 0 and exercise_count),
  completed_at timestamptz not null default now(),
  unique (user_id, category_key, lesson_index)
);

create table public.word_search_results (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  puzzle_number integer not null check (puzzle_number >= 0),
  found_words text[] not null check (cardinality(found_words) between 1 and 4),
  completed_at timestamptz not null default now()
);

alter table public.profiles enable row level security;
alter table public.user_progress enable row level security;
alter table public.lesson_results enable row level security;
alter table public.word_search_results enable row level security;
alter table public.learning_categories enable row level security;

-- Remove any project-specific default grants, then expose only what the app needs.
revoke all on public.profiles, public.user_progress, public.lesson_results,
  public.word_search_results, public.learning_categories from anon, authenticated;
grant select on public.learning_categories to authenticated;
grant select, insert, update on public.profiles to authenticated;
grant select on public.user_progress to authenticated;
grant select on public.lesson_results to authenticated;
grant select, insert on public.word_search_results to authenticated;

create policy "Authenticated users can read categories"
  on public.learning_categories for select to authenticated using (true);

create policy "Users can read their profile"
  on public.profiles for select to authenticated using ((select auth.uid()) = id);
create policy "Users can create their profile"
  on public.profiles for insert to authenticated with check ((select auth.uid()) = id);
create policy "Users can update their profile"
  on public.profiles for update to authenticated
  using ((select auth.uid()) = id) with check ((select auth.uid()) = id);

create policy "Users can read their progress"
  on public.user_progress for select to authenticated using ((select auth.uid()) = user_id);

create policy "Users can read their lesson results"
  on public.lesson_results for select to authenticated using ((select auth.uid()) = user_id);
-- Lesson results are written only through complete_lesson(), which validates the
-- current unlocked lesson on the server. Clients therefore cannot forge results.

create policy "Users can read their word search results"
  on public.word_search_results for select to authenticated using ((select auth.uid()) = user_id);
create policy "Users can add their word search results"
  on public.word_search_results for insert to authenticated with check ((select auth.uid()) = user_id);

-- Creates the profile and a locked-at-first-lesson progress row for every new account.
create function public.create_profile_for_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.user_progress (user_id) values (new.id);
  return new;
end;
$$;
revoke all on function public.create_profile_for_new_user() from public, anon, authenticated;

create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.create_profile_for_new_user();

-- The app calls this RPC after a lesson. The server validates that the request
-- matches the next allowed lesson, records the result, and unlocks only the next step.
create function public.complete_lesson(
  p_category_key text,
  p_lesson_index smallint,
  p_exercise_count smallint,
  p_correct_answers smallint
)
returns public.user_progress
language plpgsql
security definer
set search_path = public
as $$
declare
  v_user_id uuid := auth.uid();
  v_category public.learning_categories%rowtype;
  v_progress public.user_progress%rowtype;
begin
  if v_user_id is null then
    raise exception 'Authentication is required';
  end if;

  select * into v_category from public.learning_categories where category_key = p_category_key;
  if not found then raise exception 'Unknown category'; end if;

  select * into v_progress from public.user_progress where user_id = v_user_id for update;
  if v_progress.current_category_index <> v_category.position
     or v_progress.current_lesson_index <> p_lesson_index then
    raise exception 'This lesson is not unlocked yet';
  end if;

  insert into public.lesson_results (user_id, category_key, lesson_index, exercise_count, correct_answers)
  values (v_user_id, p_category_key, p_lesson_index, p_exercise_count, p_correct_answers)
  on conflict (user_id, category_key, lesson_index) do update
    set exercise_count = excluded.exercise_count,
        correct_answers = excluded.correct_answers,
        completed_at = now();

  if p_lesson_index + 1 >= v_category.lesson_count then
    update public.user_progress
      set current_category_index = current_category_index + 1,
          current_lesson_index = 0,
          completed_category_count = completed_category_count + 1,
          updated_at = now()
      where user_id = v_user_id
      returning * into v_progress;
  else
    update public.user_progress
      set current_lesson_index = current_lesson_index + 1,
          updated_at = now()
      where user_id = v_user_id
      returning * into v_progress;
  end if;

  return v_progress;
end;
$$;
revoke all on function public.complete_lesson(text, smallint, smallint, smallint) from public;
grant execute on function public.complete_lesson(text, smallint, smallint, smallint) to authenticated;
