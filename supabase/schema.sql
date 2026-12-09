-- ============================================================================
-- CampusLoop — Complete Supabase PostgreSQL Schema, Upgrade Migrations,
-- Atomic RPCs, RLS Policies, Triggers, Storage Buckets, Realtime & Seeds
-- Safe to run on both fresh and existing CampusLoop Supabase databases.
-- ============================================================================

create extension if not exists pgcrypto;

-- 1. COLLEGES
create table if not exists public.colleges (
  id uuid primary key default gen_random_uuid(),
  name text not null unique,
  short_name text not null,
  city text not null,
  state text not null,
  email_domains text[] not null default '{}',
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

-- 2. CATEGORIES
create table if not exists public.categories (
  id uuid primary key default gen_random_uuid(),
  name text not null unique,
  slug text not null unique,
  icon_key text not null default 'category',
  sort_order int not null default 0,
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

-- 3. PROFILES (Never exposes private email or password publicly)
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  full_name text not null check (char_length(full_name) between 2 and 80),
  college_id uuid references public.colleges(id) on delete set null,
  college_name text not null default '',
  course text not null default 'B.Tech',
  branch text not null default '',
  academic_year text not null default '1st Year' check (academic_year in ('1st Year', '2nd Year', '3rd Year', '4th Year', 'PG / Other')),
  bio text not null default '' check (char_length(bio) <= 300),
  avatar_url text,
  is_verified boolean not null default false,
  email_verified boolean not null default false,
  role text not null default 'student' check (role in ('student', 'admin')),
  is_suspended boolean not null default false,
  rating_avg numeric(3,2) not null default 0.00,
  rating_count int not null default 0,
  last_seen_at timestamptz not null default now(),
  member_since timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.profiles add column if not exists last_seen_at timestamptz not null default now();

-- 4. LISTINGS
create table if not exists public.listings (
  id uuid primary key default gen_random_uuid(),
  seller_id uuid not null references public.profiles(id) on delete cascade,
  college_id uuid references public.colleges(id) on delete set null,
  college_name text not null default '',
  category_id uuid references public.categories(id) on delete set null,
  category_name text not null default 'Others',
  title text not null check (char_length(title) between 3 and 120),
  description text not null check (char_length(description) between 10 and 2000),
  selling_price numeric(10,2) not null check (selling_price > 0 and selling_price <= 500000),
  original_price numeric(10,2) check (original_price is null or original_price >= selling_price),
  condition text not null check (condition in ('Brand New', 'New', 'Like New', 'Good', 'Fair')),
  brand text not null default '',
  campus_name text not null default '',
  is_negotiable boolean not null default true,
  meetup_location text not null default 'Campus Library / Main Canteen',
  contact_preference text not null default 'In-App Chat',
  academic_tag text not null default '',
  listing_mode text not null default 'fixed' check (listing_mode in ('fixed', 'auction')),
  auction_id uuid,
  status text not null default 'active' check (status in ('draft', 'active', 'paused', 'sold', 'removed')),
  view_count int not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.listings add column if not exists brand text not null default '';
alter table public.listings add column if not exists campus_name text not null default '';
alter table public.listings add column if not exists listing_mode text not null default 'fixed';
alter table public.listings add column if not exists auction_id uuid;

do $$
begin
  alter table public.listings drop constraint if exists listings_condition_check;
  alter table public.listings add constraint listings_condition_check
    check (condition in ('Brand New', 'New', 'Like New', 'Good', 'Fair'));
exception when others then null;
end $$;

create index if not exists idx_listings_status_created on public.listings(status, created_at desc);
create index if not exists idx_listings_category on public.listings(category_name, status);
create index if not exists idx_listings_college on public.listings(college_name, status);
create index if not exists idx_listings_seller on public.listings(seller_id, status);

-- 5. LISTING IMAGES
create table if not exists public.listing_images (
  id uuid primary key default gen_random_uuid(),
  listing_id uuid not null references public.listings(id) on delete cascade,
  image_url text not null,
  storage_path text not null default '',
  sort_order int not null default 0,
  created_at timestamptz not null default now()
);

create index if not exists idx_listing_images_listing on public.listing_images(listing_id, sort_order);

-- 6. AUCTIONS (Part 3 — Dedicated Auction Centre)
create table if not exists public.auctions (
  id uuid primary key default gen_random_uuid(),
  seller_id uuid not null references public.profiles(id) on delete cascade,
  listing_id uuid references public.listings(id) on delete set null,
  college_id uuid references public.colleges(id) on delete set null,
  college_name text not null default '',
  category_name text not null default 'Others',
  title text not null check (char_length(title) between 3 and 120),
  description text not null check (char_length(description) between 10 and 2000),
  condition text not null check (condition in ('Brand New', 'New', 'Like New', 'Good', 'Fair')),
  meetup_location text not null default 'Campus Library / Main Canteen',
  starting_price numeric(10,2) not null check (starting_price > 0 and starting_price <= 500000),
  min_increment numeric(10,2) not null default 50 check (min_increment >= 1 and min_increment <= 100000),
  reserve_price numeric(10,2) check (reserve_price is null or reserve_price >= starting_price),
  current_highest_bid numeric(10,2) not null default 0,
  highest_bidder_id uuid references public.profiles(id) on delete set null,
  bid_count int not null default 0,
  start_time timestamptz not null default now(),
  end_time timestamptz not null,
  status text not null default 'live' check (status in ('upcoming', 'live', 'ended', 'cancelled', 'unsuccessful')),
  winner_id uuid references public.profiles(id) on delete set null,
  final_transaction_id uuid,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check (end_time > start_time)
);

create index if not exists idx_auctions_status_end on public.auctions(status, end_time asc);
create index if not exists idx_auctions_college_status on public.auctions(college_name, status);
create index if not exists idx_auctions_seller on public.auctions(seller_id, created_at desc);

create table if not exists public.auction_images (
  id uuid primary key default gen_random_uuid(),
  auction_id uuid not null references public.auctions(id) on delete cascade,
  image_url text not null,
  storage_path text not null default '',
  sort_order int not null default 0,
  created_at timestamptz not null default now()
);

create index if not exists idx_auction_images_auction on public.auction_images(auction_id, sort_order);

-- Immutable Bids Table (no UPDATE / DELETE policies)
create table if not exists public.auction_bids (
  id uuid primary key default gen_random_uuid(),
  auction_id uuid not null references public.auctions(id) on delete cascade,
  bidder_id uuid not null references public.profiles(id) on delete cascade,
  amount numeric(10,2) not null check (amount > 0),
  created_at timestamptz not null default now()
);

create index if not exists idx_auction_bids_auction_created on public.auction_bids(auction_id, amount desc, created_at desc);

-- 7. PRIVATE CONVERSATIONS (Product Enquiries & Auction Winner Conversations)
create table if not exists public.conversations (
  id uuid primary key default gen_random_uuid(),
  listing_id uuid references public.listings(id) on delete set null,
  auction_id uuid references public.auctions(id) on delete set null,
  conversation_type text not null default 'product' check (conversation_type in ('product', 'auction')),
  listing_title text not null default '',
  listing_price numeric(10,2) not null default 0,
  listing_image_url text,
  buyer_id uuid not null references public.profiles(id) on delete cascade,
  seller_id uuid not null references public.profiles(id) on delete cascade,
  negotiated_offer numeric(10,2),
  is_blocked boolean not null default false,
  blocked_by uuid references public.profiles(id) on delete set null,
  last_message_text text not null default '',
  last_message_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  check (buyer_id <> seller_id)
);

alter table public.conversations add column if not exists auction_id uuid references public.auctions(id) on delete set null;
alter table public.conversations add column if not exists conversation_type text not null default 'product';
alter table public.conversations add column if not exists negotiated_offer numeric(10,2);

create unique index if not exists idx_conv_unique_listing_pair
  on public.conversations(listing_id, buyer_id, seller_id) where listing_id is not null;
create unique index if not exists idx_conv_unique_auction_pair
  on public.conversations(auction_id, buyer_id, seller_id) where auction_id is not null;
create index if not exists idx_conversations_participants on public.conversations(buyer_id, seller_id, last_message_at desc);

create table if not exists public.conversation_members (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  last_read_at timestamptz not null default now(),
  is_muted boolean not null default false,
  joined_at timestamptz not null default now(),
  unique (conversation_id, user_id)
);

-- 8. PRIVATE MESSAGES (Supports text, image sharing, price offers, reply, edit, soft delete)
create table if not exists public.messages (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  sender_id uuid not null references public.profiles(id) on delete cascade,
  body text not null default '',
  image_url text,
  offer_amount numeric(10,2),
  reply_to_id uuid references public.messages(id) on delete set null,
  reply_preview text,
  is_read boolean not null default false,
  is_deleted boolean not null default false,
  edited_at timestamptz,
  created_at timestamptz not null default now(),
  check (
    char_length(trim(body)) between 1 and 1000
    or image_url is not null
    or offer_amount is not null
    or is_deleted = true
  )
);

alter table public.messages add column if not exists image_url text;
alter table public.messages add column if not exists offer_amount numeric(10,2);
alter table public.messages add column if not exists reply_to_id uuid references public.messages(id) on delete set null;
alter table public.messages add column if not exists reply_preview text;
alter table public.messages add column if not exists is_deleted boolean not null default false;
alter table public.messages add column if not exists edited_at timestamptz;

create index if not exists idx_messages_conversation on public.messages(conversation_id, created_at asc);

-- 9. USER BLOCKS (Cross-platform blocking for Campus Chat, Groups & Private Chat)
create table if not exists public.user_blocks (
  id uuid primary key default gen_random_uuid(),
  blocker_id uuid not null references public.profiles(id) on delete cascade,
  blocked_id uuid not null references public.profiles(id) on delete cascade,
  created_at timestamptz not null default now(),
  check (blocker_id <> blocked_id),
  unique (blocker_id, blocked_id)
);

-- 10. PART 1 — CAMPUS CHAT (College-exclusive public rooms)
create table if not exists public.campus_chat_rooms (
  id uuid primary key default gen_random_uuid(),
  college_id uuid references public.colleges(id) on delete set null,
  college_name text not null,
  slug text not null,
  name text not null,
  description text not null default '',
  category_key text not null default 'general',
  sort_order int not null default 0,
  is_active boolean not null default true,
  last_message_text text not null default '',
  last_message_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  unique (college_name, slug)
);

create index if not exists idx_campus_rooms_college on public.campus_chat_rooms(college_name, sort_order asc);

create table if not exists public.campus_chat_members (
  id uuid primary key default gen_random_uuid(),
  room_id uuid not null references public.campus_chat_rooms(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  last_read_at timestamptz not null default now(),
  joined_at timestamptz not null default now(),
  unique (room_id, user_id)
);

create table if not exists public.campus_chat_messages (
  id uuid primary key default gen_random_uuid(),
  room_id uuid not null references public.campus_chat_rooms(id) on delete cascade,
  sender_id uuid not null references public.profiles(id) on delete cascade,
  body text not null check (char_length(body) <= 1000),
  reply_to_id uuid references public.campus_chat_messages(id) on delete set null,
  reply_preview text,
  is_edited boolean not null default false,
  is_deleted boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_campus_msgs_room on public.campus_chat_messages(room_id, created_at asc);

-- 11. PART 2 — STUDENT GROUPS
create table if not exists public.groups (
  id uuid primary key default gen_random_uuid(),
  name text not null check (char_length(name) between 3 and 80),
  description text not null default '' check (char_length(description) <= 600),
  category text not null default 'Community',
  avatar_url text,
  college_id uuid references public.colleges(id) on delete set null,
  college_name text not null default '',
  is_private boolean not null default false,
  created_by uuid not null references public.profiles(id) on delete cascade,
  member_count int not null default 1,
  last_message_text text not null default '',
  last_message_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_groups_college on public.groups(college_name, last_message_at desc);

create table if not exists public.group_members (
  id uuid primary key default gen_random_uuid(),
  group_id uuid not null references public.groups(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  role text not null default 'member' check (role in ('admin', 'moderator', 'member')),
  status text not null default 'active' check (status in ('active', 'pending', 'invited', 'removed')),
  last_read_at timestamptz not null default now(),
  joined_at timestamptz not null default now(),
  unique (group_id, user_id)
);

create index if not exists idx_group_members_user on public.group_members(user_id, status);

create table if not exists public.group_messages (
  id uuid primary key default gen_random_uuid(),
  group_id uuid not null references public.groups(id) on delete cascade,
  sender_id uuid not null references public.profiles(id) on delete cascade,
  message_type text not null default 'text' check (message_type in ('text', 'announcement', 'listing', 'image')),
  body text not null default '' check (char_length(body) <= 1200),
  shared_listing_id uuid references public.listings(id) on delete set null,
  shared_listing_title text,
  shared_listing_price numeric(10,2),
  shared_listing_image_url text,
  image_url text,
  reply_to_id uuid references public.group_messages(id) on delete set null,
  reply_preview text,
  is_edited boolean not null default false,
  is_deleted boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_group_messages_group on public.group_messages(group_id, created_at asc);

-- 12. WISHLISTS
create table if not exists public.wishlists (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  listing_id uuid not null references public.listings(id) on delete cascade,
  created_at timestamptz not null default now(),
  unique (user_id, listing_id)
);

-- 13. TRANSACTIONS
create table if not exists public.transactions (
  id uuid primary key default gen_random_uuid(),
  listing_id uuid references public.listings(id) on delete set null,
  auction_id uuid references public.auctions(id) on delete set null,
  seller_id uuid not null references public.profiles(id) on delete cascade,
  buyer_id uuid not null references public.profiles(id) on delete cascade,
  agreed_price numeric(10,2) not null check (agreed_price >= 0),
  status text not null default 'completed' check (status in ('pending', 'completed', 'cancelled')),
  completed_at timestamptz not null default now(),
  check (seller_id <> buyer_id),
  unique (listing_id),
  unique (auction_id)
);

alter table public.transactions add column if not exists auction_id uuid references public.auctions(id) on delete set null;
alter table public.transactions alter column listing_id drop not null;
create unique index if not exists idx_transactions_auction_unique on public.transactions(auction_id) where auction_id is not null;

-- 14. REVIEWS (Transaction-gated, no self-reviews)
create table if not exists public.reviews (
  id uuid primary key default gen_random_uuid(),
  transaction_id uuid not null references public.transactions(id) on delete cascade,
  reviewer_id uuid not null references public.profiles(id) on delete cascade,
  reviewee_id uuid not null references public.profiles(id) on delete cascade,
  rating int not null check (rating between 1 and 5),
  comment text not null default '' check (char_length(comment) <= 500),
  created_at timestamptz not null default now(),
  check (reviewer_id <> reviewee_id),
  unique (transaction_id, reviewer_id)
);

-- 15. REPORTS
create table if not exists public.reports (
  id uuid primary key default gen_random_uuid(),
  reporter_id uuid not null references public.profiles(id) on delete cascade,
  target_type text not null check (target_type in ('listing', 'user', 'message', 'campus_message', 'group', 'group_message', 'auction')),
  target_listing_id uuid references public.listings(id) on delete set null,
  target_user_id uuid references public.profiles(id) on delete set null,
  target_reference_id uuid,
  reason text not null check (char_length(reason) between 3 and 120),
  details text not null default '' check (char_length(details) <= 1000),
  status text not null default 'open' check (status in ('open', 'reviewed', 'resolved', 'dismissed')),
  admin_note text not null default '',
  created_at timestamptz not null default now(),
  resolved_at timestamptz
);

alter table public.reports add column if not exists target_reference_id uuid;
alter table public.reports drop constraint if exists reports_target_type_check;
alter table public.reports add constraint reports_target_type_check
  check (target_type in ('listing', 'user', 'message', 'campus_message', 'group', 'group_message', 'auction'));

-- 16. NOTIFICATIONS (Extended for Private Chat, Campus Chat, Groups, Auctions & Listings)
create table if not exists public.notifications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  type text not null check (type in (
    'message', 'enquiry', 'listing_status', 'sold', 'review', 'system',
    'campus_reply', 'group_invite', 'group_message', 'group_announcement',
    'auction_new_bid', 'auction_outbid', 'auction_ending', 'auction_won', 'auction_lost'
  )),
  title text not null,
  body text not null,
  related_id uuid,
  is_read boolean not null default false,
  created_at timestamptz not null default now()
);

alter table public.notifications drop constraint if exists notifications_type_check;
alter table public.notifications add constraint notifications_type_check
  check (type in (
    'message', 'enquiry', 'listing_status', 'sold', 'review', 'system',
    'campus_reply', 'group_invite', 'group_message', 'group_announcement',
    'auction_new_bid', 'auction_outbid', 'auction_ending', 'auction_won', 'auction_lost'
  ));

create index if not exists idx_notifications_user on public.notifications(user_id, created_at desc);

-- ============================================================================
-- HELPER FUNCTIONS & TRIGGERS
-- ============================================================================

create or replace function public.is_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.profiles
    where id = auth.uid() and role = 'admin' and is_suspended = false
  );
$$;

create or replace function public.is_not_suspended()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select coalesce((
    select not is_suspended from public.profiles where id = auth.uid()
  ), true);
$$;

create or replace function public.my_college_name()
returns text
language sql
stable
security definer
set search_path = public
as $$
  select coalesce((select college_name from public.profiles where id = auth.uid()), '');
$$;

create or replace function public.is_group_member(p_group_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.group_members
    where group_id = p_group_id and user_id = auth.uid() and status = 'active'
  );
$$;

create or replace function public.is_group_moderator(p_group_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.group_members
    where group_id = p_group_id
      and user_id = auth.uid()
      and status = 'active'
      and role in ('admin', 'moderator')
  );
$$;

-- Protect role & verification fields from client-side privilege escalation
create or replace function public.enforce_profile_security()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  user_email text;
  user_confirmed boolean;
  allowed_domains text[];
  domain_part text;
begin
  select email, (email_confirmed_at is not null)
    into user_email, user_confirmed
  from auth.users where id = new.id;

  new.email_verified := coalesce(user_confirmed, false);

  if not public.is_admin() then
    if tg_op = 'INSERT' then
      new.role := 'student';
      new.is_suspended := false;
      new.is_verified := false;
    else
      new.role := old.role;
      new.is_suspended := old.is_suspended;
      new.is_verified := old.is_verified;
    end if;
  end if;

  if user_email is not null then
    domain_part := lower(split_part(user_email, '@', 2));
    if new.college_id is not null then
      select email_domains into allowed_domains from public.colleges where id = new.college_id;
    end if;
    if (allowed_domains is not null and domain_part = any(allowed_domains))
      or domain_part like '%.ac.in'
      or domain_part like '%.edu.in'
      or domain_part like '%.edu' then
      new.is_verified := true;
    end if;
  end if;

  new.updated_at := now();
  return new;
end;
$$;

drop trigger if exists trg_profiles_security on public.profiles;
create trigger trg_profiles_security
before insert or update on public.profiles
for each row execute function public.enforce_profile_security();

-- Automatically bootstrap student profile on auth.users creation (fixes email-confirm profile bug)
create or replace function public.handle_new_auth_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  meta jsonb;
  v_name text;
  v_college_id uuid;
  v_college_name text;
  v_course text;
  v_branch text;
  v_year text;
begin
  meta := coalesce(new.raw_user_meta_data, '{}'::jsonb);
  v_name := coalesce(nullif(trim(meta->>'full_name'), ''), split_part(coalesce(new.email, 'Student'), '@', 1));
  if char_length(v_name) < 2 then
    v_name := 'Campus Student';
  end if;
  v_college_name := coalesce(meta->>'college_name', '');
  begin
    v_college_id := nullif(meta->>'college_id', '')::uuid;
  exception when others then
    v_college_id := null;
  end;
  v_course := coalesce(nullif(meta->>'course', ''), 'B.Tech');
  v_branch := coalesce(meta->>'branch', '');
  v_year := coalesce(nullif(meta->>'academic_year', ''), '1st Year');
  if v_year not in ('1st Year', '2nd Year', '3rd Year', '4th Year', 'PG / Other') then
    v_year := '1st Year';
  end if;

  insert into public.profiles (id, full_name, college_id, college_name, course, branch, academic_year)
  values (new.id, left(v_name, 80), v_college_id, v_college_name, v_course, v_branch, v_year)
  on conflict (id) do nothing;

  return new;
end;
$$;

drop trigger if exists trg_on_auth_user_created on auth.users;
create trigger trg_on_auth_user_created
after insert on auth.users
for each row execute function public.handle_new_auth_user();

-- Presence heartbeat RPC
create or replace function public.heartbeat_presence()
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
  if auth.uid() is not null then
    update public.profiles set last_seen_at = now() where id = auth.uid();
  end if;
end;
$$;

-- Update profile rating aggregates on review insert
create or replace function public.update_profile_rating()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  update public.profiles
  set rating_avg = coalesce((select round(avg(rating)::numeric, 2) from public.reviews where reviewee_id = new.reviewee_id), 0),
      rating_count = (select count(*) from public.reviews where reviewee_id = new.reviewee_id)
  where id = new.reviewee_id;

  insert into public.notifications (user_id, type, title, body, related_id)
  values (new.reviewee_id, 'review', 'New Campus Review', 'You received a ' || new.rating || '-star student review.', new.transaction_id);
  return new;
end;
$$;

drop trigger if exists trg_review_rating on public.reviews;
create trigger trg_review_rating
after insert on public.reviews
for each row execute function public.update_profile_rating();

-- Update conversation preview & notify recipient on private message insert
create or replace function public.on_new_message()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  conv record;
  recipient uuid;
  sender_name text;
  preview_txt text;
  notif_type text;
begin
  select * into conv from public.conversations where id = new.conversation_id;
  if conv.buyer_id = new.sender_id then
    recipient := conv.seller_id;
  else
    recipient := conv.buyer_id;
  end if;

  select full_name into sender_name from public.profiles where id = new.sender_id;

  preview_txt := case
    when new.offer_amount is not null then 'Offer: Rs.' || round(new.offer_amount)::text || case when char_length(trim(new.body)) > 0 then ' - ' || new.body else '' end
    when new.image_url is not null and char_length(trim(new.body)) = 0 then 'Sent a photo'
    else new.body
  end;

  update public.conversations
  set last_message_text = left(preview_txt, 120),
      last_message_at = new.created_at,
      negotiated_offer = coalesce(new.offer_amount, negotiated_offer)
  where id = new.conversation_id;

  notif_type := case when new.sender_id = conv.buyer_id and conv.last_message_text = '' then 'enquiry' else 'message' end;

  insert into public.notifications (user_id, type, title, body, related_id)
  values (
    recipient,
    notif_type,
    coalesce(sender_name, 'Student') || case when conv.conversation_type = 'auction' then ' (Auction Chat)' else ' sent a message' end,
    left(preview_txt, 100),
    new.conversation_id
  );
  return new;
end;
$$;

drop trigger if exists trg_new_message on public.messages;
create trigger trg_new_message
after insert on public.messages
for each row execute function public.on_new_message();

-- Notify wishlisters when listing status changes (sold / paused / removed)
create or replace function public.on_listing_status_change()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  if old.status is distinct from new.status then
    if new.status = 'sold' then
      insert into public.notifications (user_id, type, title, body, related_id)
      select w.user_id, 'sold', 'Saved Item Sold', '"' || new.title || '" has been marked as sold.', new.id
      from public.wishlists w
      where w.listing_id = new.id and w.user_id <> new.seller_id;
    elsif new.status = 'removed' then
      insert into public.notifications (user_id, type, title, body, related_id)
      values (new.seller_id, 'listing_status', 'Listing Status Updated', 'Your listing "' || new.title || '" was removed by campus moderation.', new.id);
    end if;
  end if;
  return new;
end;
$$;

drop trigger if exists trg_listing_status_change on public.listings;
create trigger trg_listing_status_change
after update on public.listings
for each row execute function public.on_listing_status_change();

-- Safe atomic view increment RPC
create or replace function public.increment_listing_views(p_listing_id uuid)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
  update public.listings
  set view_count = view_count + 1
  where id = p_listing_id and status = 'active';
end;
$$;

-- ============================================================================
-- CAMPUS CHAT TRIGGERS & RPC
-- ============================================================================

create or replace function public.ensure_college_chat_rooms(p_college_name text, p_college_id uuid default null)
returns setof public.campus_chat_rooms
language plpgsql
security definer
set search_path = public
as $$
declare
  v_college text;
begin
  v_college := coalesce(nullif(trim(p_college_name), ''), public.my_college_name());
  if v_college = '' then
    return;
  end if;

  if auth.uid() is not null and not public.is_admin() then
    if lower(v_college) <> lower(public.my_college_name()) then
      raise exception 'Unauthorized: You can only join campus chat rooms for your own college.';
    end if;
  end if;

  insert into public.campus_chat_rooms (college_id, college_name, slug, name, description, category_key, sort_order)
  values
    (p_college_id, v_college, 'general', 'General Campus Discussion', 'Campus news, events, notices & casual student chatter.', 'general', 1),
    (p_college_id, v_college, 'books-study', 'Books and Study Material', 'Notes, PYQs, semester textbooks & reference guides.', 'books', 2),
    (p_college_id, v_college, 'electronics', 'Electronics', 'Laptops, calculators, lab kits, headphones & tech help.', 'electronics', 3),
    (p_college_id, v_college, 'buy-sell', 'Buy and Sell', 'Quick requests (ISO) and campus deal shoutouts.', 'buy_sell', 4),
    (p_college_id, v_college, 'hostel', 'Hostel and Accommodation', 'PGs, roommates, coolers, mattresses & hostel setups.', 'hostel', 5),
    (p_college_id, v_college, 'sports', 'Sports and Activities', 'Matches, gym buddies, rackets, cycles & club meets.', 'sports', 6)
  on conflict (college_name, slug) do nothing;

  return query
    select * from public.campus_chat_rooms
    where college_name = v_college and is_active = true
    order by sort_order asc;
end;
$$;

create or replace function public.on_new_campus_message()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  sender_name text;
  reply_author uuid;
begin
  select full_name into sender_name from public.profiles where id = new.sender_id;

  update public.campus_chat_rooms
  set last_message_text = left(coalesce(sender_name, 'Student') || ': ' || new.body, 120),
      last_message_at = new.created_at
  where id = new.room_id;

  if new.reply_to_id is not null then
    select sender_id into reply_author from public.campus_chat_messages where id = new.reply_to_id;
    if reply_author is not null and reply_author <> new.sender_id then
      insert into public.notifications (user_id, type, title, body, related_id)
      values (
        reply_author,
        'campus_reply',
        coalesce(sender_name, 'Student') || ' replied in Campus Chat',
        left(new.body, 100),
        new.room_id
      );
    end if;
  end if;

  return new;
end;
$$;

drop trigger if exists trg_new_campus_message on public.campus_chat_messages;
create trigger trg_new_campus_message
after insert on public.campus_chat_messages
for each row execute function public.on_new_campus_message();

-- ============================================================================
-- GROUPS TRIGGERS & MEMBERSHIP AUTOMATION
-- ============================================================================

create or replace function public.on_group_created()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.group_members (group_id, user_id, role, status)
  values (new.id, new.created_by, 'admin', 'active')
  on conflict (group_id, user_id) do update set role = 'admin', status = 'active';
  return new;
end;
$$;

drop trigger if exists trg_group_created on public.groups;
create trigger trg_group_created
after insert on public.groups
for each row execute function public.on_group_created();

create or replace function public.sync_group_member_count()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  v_group_id uuid;
begin
  v_group_id := coalesce(new.group_id, old.group_id);
  update public.groups
  set member_count = (
    select count(*) from public.group_members where group_id = v_group_id and status = 'active'
  ),
  updated_at = now()
  where id = v_group_id;

  if tg_op = 'INSERT' and new.status = 'invited' then
    insert into public.notifications (user_id, type, title, body, related_id)
    select new.user_id, 'group_invite', 'Group Invitation', 'You were invited to join "' || g.name || '".', g.id
    from public.groups g where g.id = new.group_id;
  end if;
  return coalesce(new, old);
end;
$$;

drop trigger if exists trg_group_member_count on public.group_members;
create trigger trg_group_member_count
after insert or update or delete on public.group_members
for each row execute function public.sync_group_member_count();

create or replace function public.on_new_group_message()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  sender_name text;
  g_name text;
  preview_txt text;
  notif_type text;
begin
  select full_name into sender_name from public.profiles where id = new.sender_id;
  select name into g_name from public.groups where id = new.group_id;

  preview_txt := case
    when new.message_type = 'listing' then 'Shared listing: ' || coalesce(new.shared_listing_title, 'Product')
    when new.message_type = 'announcement' then 'Announcement: ' || new.body
    when new.message_type = 'image' and char_length(trim(new.body)) = 0 then 'Shared a photo'
    else new.body
  end;

  update public.groups
  set last_message_text = left(coalesce(sender_name, 'Member') || ': ' || preview_txt, 120),
      last_message_at = new.created_at,
      updated_at = new.created_at
  where id = new.group_id;

  notif_type := case when new.message_type = 'announcement' then 'group_announcement' else 'group_message' end;

  insert into public.notifications (user_id, type, title, body, related_id)
  select
    gm.user_id,
    notif_type,
    coalesce(g_name, 'Campus Group') || case when new.message_type = 'announcement' then ' Announcement' else '' end,
    left(coalesce(sender_name, 'Member') || ': ' || preview_txt, 100),
    new.group_id
  from public.group_members gm
  where gm.group_id = new.group_id
    and gm.status = 'active'
    and gm.user_id <> new.sender_id;

  return new;
end;
$$;

drop trigger if exists trg_new_group_message on public.group_messages;
create trigger trg_new_group_message
after insert on public.group_messages
for each row execute function public.on_new_group_message();

-- ============================================================================
-- AUCTION ENGINE TRIGGERS & ATOMIC RPCs (Part 3 & Part 8)
-- ============================================================================

-- Prevent seller from modifying rules, start/end times, or starting/reserve prices after first bid
create or replace function public.lock_auction_rules_after_bids()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  if current_setting('app.bypass_auction_lock', true) = 'true' or public.is_admin() then
    new.updated_at := now();
    return new;
  end if;

  if old.bid_count > 0 then
    if new.starting_price is distinct from old.starting_price
      or new.min_increment is distinct from old.min_increment
      or new.reserve_price is distinct from old.reserve_price
      or new.start_time is distinct from old.start_time
      or new.end_time is distinct from old.end_time then
      raise exception 'Auction rules and starting price cannot be modified after bidding has begun.';
    end if;
  end if;

  new.updated_at := now();
  return new;
end;
$$;

drop trigger if exists trg_lock_auction_rules on public.auctions;
create trigger trg_lock_auction_rules
before update on public.auctions
for each row execute function public.lock_auction_rules_after_bids();

-- Atomic Bid Submission (Row-locked PostgreSQL transaction)
create or replace function public.place_auction_bid(p_auction_id uuid, p_amount numeric)
returns public.auctions
language plpgsql
security definer
set search_path = public
as $$
declare
  v_user_id uuid;
  v_profile record;
  v_auction public.auctions;
  v_min_required numeric;
  v_prev_bidder uuid;
  v_bidder_name text;
begin
  v_user_id := auth.uid();
  if v_user_id is null then
    raise exception 'Authentication required to place a bid.';
  end if;

  select * into v_profile from public.profiles where id = v_user_id;
  if v_profile is null or v_profile.is_suspended then
    raise exception 'Eligible active student account required to bid.';
  end if;

  perform set_config('app.bypass_auction_lock', 'true', true);

  -- Lock the auction row exclusively to avoid concurrent bid race conditions
  select * into v_auction from public.auctions where id = p_auction_id for update;
  if v_auction is null then
    raise exception 'Auction not found.';
  end if;

  if v_auction.seller_id = v_user_id then
    raise exception 'You cannot bid on your own auction.';
  end if;

  if v_auction.college_name <> '' and v_profile.college_name <> '' and lower(v_auction.college_name) <> lower(v_profile.college_name) then
    raise exception 'Only students from % can bid in this campus auction.', v_auction.college_name;
  end if;

  if v_auction.status = 'cancelled' then
    raise exception 'This auction has been cancelled.';
  end if;

  if now() < v_auction.start_time then
    raise exception 'Bidding has not started yet.';
  end if;

  if now() >= v_auction.end_time or v_auction.status in ('ended', 'unsuccessful') then
    raise exception 'This auction has already ended.';
  end if;

  if v_auction.bid_count = 0 then
    v_min_required := v_auction.starting_price;
  else
    v_min_required := v_auction.current_highest_bid + v_auction.min_increment;
  end if;

  if p_amount < v_min_required then
    raise exception 'Bid must be at least Rs.%', round(v_min_required);
  end if;

  v_prev_bidder := v_auction.highest_bidder_id;
  v_bidder_name := coalesce(v_profile.full_name, 'A student');

  insert into public.auction_bids (auction_id, bidder_id, amount)
  values (p_auction_id, v_user_id, p_amount);

  update public.auctions
  set current_highest_bid = p_amount,
      highest_bidder_id = v_user_id,
      bid_count = bid_count + 1,
      status = 'live',
      updated_at = now()
  where id = p_auction_id
  returning * into v_auction;

  -- Notify seller of new bid
  insert into public.notifications (user_id, type, title, body, related_id)
  values (
    v_auction.seller_id,
    'auction_new_bid',
    'New Bid on ' || left(v_auction.title, 40),
    v_bidder_name || ' bid Rs.' || round(p_amount)::text || ' (Bid #' || v_auction.bid_count || ').',
    p_auction_id
  );

  -- Notify previous highest bidder they were outbid
  if v_prev_bidder is not null and v_prev_bidder <> v_user_id then
    insert into public.notifications (user_id, type, title, body, related_id)
    values (
      v_prev_bidder,
      'auction_outbid',
      'You Were Outbid!',
      'Someone bid Rs.' || round(p_amount)::text || ' on "' || v_auction.title || '".',
      p_auction_id
    );
  end if;

  return v_auction;
end;
$$;

-- Server-side Auction Winner Selection & Finalization RPC
create or replace function public.finalize_due_auctions()
returns int
language plpgsql
security definer
set search_path = public
as $$
declare
  v_rec public.auctions;
  v_top_bid record;
  v_txn_id uuid;
  v_count int := 0;
  v_img_url text;
  v_conv_id uuid;
begin
  perform set_config('app.bypass_auction_lock', 'true', true);

  -- 1. Promote upcoming auctions whose start_time has arrived
  update public.auctions
  set status = 'live', updated_at = now()
  where status = 'upcoming' and start_time <= now() and end_time > now();

  -- 2. Finalize due auctions whose end_time has passed
  for v_rec in
    select * from public.auctions
    where status in ('upcoming', 'live') and end_time <= now()
    for update skip locked
  loop
    select * into v_top_bid
    from public.auction_bids
    where auction_id = v_rec.id
    order by amount desc, created_at asc
    limit 1;

    if v_top_bid is not null and (v_rec.reserve_price is null or v_top_bid.amount >= v_rec.reserve_price) then
      -- Reserve met: winner selected server-side
      insert into public.transactions (listing_id, auction_id, seller_id, buyer_id, agreed_price, status)
      values (v_rec.listing_id, v_rec.id, v_rec.seller_id, v_top_bid.bidder_id, v_top_bid.amount, 'completed')
      on conflict (auction_id) do update set agreed_price = excluded.agreed_price
      returning id into v_txn_id;

      if v_rec.listing_id is not null then
        update public.listings set status = 'sold', updated_at = now() where id = v_rec.listing_id;
      end if;

      update public.auctions
      set status = 'ended',
          winner_id = v_top_bid.bidder_id,
          current_highest_bid = v_top_bid.amount,
          final_transaction_id = v_txn_id,
          updated_at = now()
      where id = v_rec.id;

      -- Create auction winner conversation automatically so buyer can contact seller immediately
      select image_url into v_img_url from public.auction_images where auction_id = v_rec.id order by sort_order asc limit 1;
      insert into public.conversations (
        listing_id, auction_id, conversation_type, listing_title, listing_price, listing_image_url,
        buyer_id, seller_id, last_message_text, last_message_at
      )
      values (
        v_rec.listing_id, v_rec.id, 'auction', v_rec.title, v_top_bid.amount, v_img_url,
        v_top_bid.bidder_id, v_rec.seller_id,
        'Auction won at Rs.' || round(v_top_bid.amount)::text || '! Arrange campus meetup.',
        now()
      )
      on conflict do nothing
      returning id into v_conv_id;

      -- Notify Winner
      insert into public.notifications (user_id, type, title, body, related_id)
      values (
        v_top_bid.bidder_id,
        'auction_won',
        'Auction Won!',
        'Congrats! You won "' || v_rec.title || '" for Rs.' || round(v_top_bid.amount)::text || '. Contact seller to arrange campus pickup.',
        v_rec.id
      );

      -- Notify Seller
      insert into public.notifications (user_id, type, title, body, related_id)
      values (
        v_rec.seller_id,
        'auction_won',
        'Auction Ended with Winner',
        '"' || v_rec.title || '" closed at Rs.' || round(v_top_bid.amount)::text || '.',
        v_rec.id
      );

      -- Notify losing bidders
      insert into public.notifications (user_id, type, title, body, related_id)
      select distinct b.bidder_id, 'auction_lost', 'Auction Ended', '"' || v_rec.title || '" closed at Rs.' || round(v_top_bid.amount)::text || '.', v_rec.id
      from public.auction_bids b
      where b.auction_id = v_rec.id and b.bidder_id <> v_top_bid.bidder_id;
    else
      -- Unsuccessful auction (no bids or reserve not met)
      update public.auctions
      set status = 'unsuccessful',
          winner_id = null,
          updated_at = now()
      where id = v_rec.id;

      insert into public.notifications (user_id, type, title, body, related_id)
      values (
        v_rec.seller_id,
        'listing_status',
        'Auction Ended Without Sale',
        case when v_top_bid is null then '"' || v_rec.title || '" received no bids.'
             else '"' || v_rec.title || '" did not meet your reserve price.' end,
        v_rec.id
      );

      if v_top_bid is not null then
        insert into public.notifications (user_id, type, title, body, related_id)
        select distinct b.bidder_id, 'auction_lost', 'Auction Closed (Reserve Not Met)', '"' || v_rec.title || '" ended without meeting the seller''s reserve price.', v_rec.id
        from public.auction_bids b
        where b.auction_id = v_rec.id;
      end if;
    end if;

    v_count := v_count + 1;
  end loop;

  return v_count;
end;
$$;

-- Cancel Auction RPC (Seller before bids, or Admin anytime)
create or replace function public.cancel_auction(p_auction_id uuid, p_reason text default 'Cancelled by seller')
returns public.auctions
language plpgsql
security definer
set search_path = public
as $$
declare
  v_rec public.auctions;
begin
  perform set_config('app.bypass_auction_lock', 'true', true);
  select * into v_rec from public.auctions where id = p_auction_id for update;
  if v_rec is null then
    raise exception 'Auction not found.';
  end if;

  if not public.is_admin() then
    if v_rec.seller_id <> auth.uid() then
      raise exception 'Only the auction seller or admin can cancel this auction.';
    end if;
    if v_rec.bid_count > 0 then
      raise exception 'Cannot cancel an auction once students have placed bids.';
    end if;
  end if;

  update public.auctions
  set status = 'cancelled', updated_at = now()
  where id = p_auction_id
  returning * into v_rec;

  insert into public.notifications (user_id, type, title, body, related_id)
  select distinct b.bidder_id, 'listing_status', 'Auction Cancelled', '"' || v_rec.title || '" was cancelled: ' || coalesce(p_reason, ''), v_rec.id
  from public.auction_bids b
  where b.auction_id = p_auction_id;

  return v_rec;
end;
$$;

-- ============================================================================
-- ROW LEVEL SECURITY (RLS)
-- ============================================================================

alter table public.colleges enable row level security;
alter table public.categories enable row level security;
alter table public.profiles enable row level security;
alter table public.listings enable row level security;
alter table public.listing_images enable row level security;
alter table public.auctions enable row level security;
alter table public.auction_images enable row level security;
alter table public.auction_bids enable row level security;
alter table public.conversations enable row level security;
alter table public.conversation_members enable row level security;
alter table public.messages enable row level security;
alter table public.user_blocks enable row level security;
alter table public.campus_chat_rooms enable row level security;
alter table public.campus_chat_members enable row level security;
alter table public.campus_chat_messages enable row level security;
alter table public.groups enable row level security;
alter table public.group_members enable row level security;
alter table public.group_messages enable row level security;
alter table public.wishlists enable row level security;
alter table public.transactions enable row level security;
alter table public.reviews enable row level security;
alter table public.reports enable row level security;
alter table public.notifications enable row level security;

-- Drop & recreate idempotently
drop policy if exists "colleges_public_read" on public.colleges;
drop policy if exists "colleges_admin_write" on public.colleges;
create policy "colleges_public_read" on public.colleges for select using (true);
create policy "colleges_admin_write" on public.colleges for all using (public.is_admin()) with check (public.is_admin());

drop policy if exists "categories_public_read" on public.categories;
drop policy if exists "categories_admin_write" on public.categories;
create policy "categories_public_read" on public.categories for select using (true);
create policy "categories_admin_write" on public.categories for all using (public.is_admin()) with check (public.is_admin());

drop policy if exists "profiles_public_read" on public.profiles;
drop policy if exists "profiles_insert_own" on public.profiles;
drop policy if exists "profiles_update_own_or_admin" on public.profiles;
create policy "profiles_public_read" on public.profiles for select using (true);
create policy "profiles_insert_own" on public.profiles for insert with check (auth.uid() = id);
create policy "profiles_update_own_or_admin" on public.profiles for update
  using (auth.uid() = id or public.is_admin())
  with check (auth.uid() = id or public.is_admin());

drop policy if exists "listings_read_active_or_owner_or_admin" on public.listings;
drop policy if exists "listings_insert_owner" on public.listings;
drop policy if exists "listings_update_owner_or_admin" on public.listings;
drop policy if exists "listings_delete_owner_or_admin" on public.listings;
create policy "listings_read_active_or_owner_or_admin" on public.listings for select
  using (status = 'active' or seller_id = auth.uid() or public.is_admin());
create policy "listings_insert_owner" on public.listings for insert
  with check (auth.uid() = seller_id and public.is_not_suspended());
create policy "listings_update_owner_or_admin" on public.listings for update
  using (auth.uid() = seller_id or public.is_admin())
  with check (auth.uid() = seller_id or public.is_admin());
create policy "listings_delete_owner_or_admin" on public.listings for delete
  using (auth.uid() = seller_id or public.is_admin());

drop policy if exists "listing_images_read" on public.listing_images;
drop policy if exists "listing_images_owner_write" on public.listing_images;
create policy "listing_images_read" on public.listing_images for select using (true);
create policy "listing_images_owner_write" on public.listing_images for all
  using (exists (select 1 from public.listings l where l.id = listing_id and (l.seller_id = auth.uid() or public.is_admin())))
  with check (exists (select 1 from public.listings l where l.id = listing_id and (l.seller_id = auth.uid() or public.is_admin())));

-- Auctions & Bids
drop policy if exists "auctions_read_college_or_admin" on public.auctions;
drop policy if exists "auctions_seller_insert" on public.auctions;
drop policy if exists "auctions_seller_or_admin_update" on public.auctions;
create policy "auctions_read_college_or_admin" on public.auctions for select
  using (
    auth.uid() is not null and (
      college_name = '' or lower(college_name) = lower(public.my_college_name()) or seller_id = auth.uid() or public.is_admin()
    )
  );
create policy "auctions_seller_insert" on public.auctions for insert
  with check (auth.uid() = seller_id and public.is_not_suspended());
create policy "auctions_seller_or_admin_update" on public.auctions for update
  using (auth.uid() = seller_id or public.is_admin())
  with check (auth.uid() = seller_id or public.is_admin());

drop policy if exists "auction_images_read" on public.auction_images;
drop policy if exists "auction_images_owner_write" on public.auction_images;
create policy "auction_images_read" on public.auction_images for select using (auth.uid() is not null);
create policy "auction_images_owner_write" on public.auction_images for all
  using (exists (select 1 from public.auctions a where a.id = auction_id and (a.seller_id = auth.uid() or public.is_admin())))
  with check (exists (select 1 from public.auctions a where a.id = auction_id and (a.seller_id = auth.uid() or public.is_admin())));

drop policy if exists "auction_bids_read" on public.auction_bids;
create policy "auction_bids_read" on public.auction_bids for select
  using (auth.uid() is not null);
-- Bids inserted exclusively via place_auction_bid() RPC; no direct insert/update/delete policies!

-- Conversations & Private Messages
drop policy if exists "conversations_participants_read" on public.conversations;
drop policy if exists "conversations_buyer_insert" on public.conversations;
drop policy if exists "conversations_participants_update" on public.conversations;
create policy "conversations_participants_read" on public.conversations for select
  using (auth.uid() = buyer_id or auth.uid() = seller_id);
create policy "conversations_buyer_insert" on public.conversations for insert
  with check ((auth.uid() = buyer_id or auth.uid() = seller_id) and buyer_id <> seller_id and public.is_not_suspended());
create policy "conversations_participants_update" on public.conversations for update
  using (auth.uid() = buyer_id or auth.uid() = seller_id);

drop policy if exists "conversation_members_own" on public.conversation_members;
create policy "conversation_members_own" on public.conversation_members for all
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

drop policy if exists "messages_participants_read" on public.messages;
drop policy if exists "messages_participants_insert" on public.messages;
drop policy if exists "messages_participants_update" on public.messages;
create policy "messages_participants_read" on public.messages for select
  using (exists (select 1 from public.conversations c where c.id = conversation_id and (c.buyer_id = auth.uid() or c.seller_id = auth.uid())));
create policy "messages_participants_insert" on public.messages for insert
  with check (
    auth.uid() = sender_id
    and public.is_not_suspended()
    and exists (
      select 1 from public.conversations c
      where c.id = conversation_id
        and c.is_blocked = false
        and (c.buyer_id = auth.uid() or c.seller_id = auth.uid())
    )
  );
create policy "messages_participants_update" on public.messages for update
  using (exists (select 1 from public.conversations c where c.id = conversation_id and (c.buyer_id = auth.uid() or c.seller_id = auth.uid())));

-- User Blocks
drop policy if exists "user_blocks_own" on public.user_blocks;
create policy "user_blocks_own" on public.user_blocks for all
  using (auth.uid() = blocker_id)
  with check (auth.uid() = blocker_id);

-- Campus Chat (Strictly college-isolated!)
drop policy if exists "campus_rooms_college_read" on public.campus_chat_rooms;
create policy "campus_rooms_college_read" on public.campus_chat_rooms for select
  using (
    auth.uid() is not null and (
      lower(college_name) = lower(public.my_college_name()) or public.is_admin()
    )
  );

drop policy if exists "campus_members_own" on public.campus_chat_members;
create policy "campus_members_own" on public.campus_chat_members for all
  using (
    auth.uid() = user_id
    and exists (
      select 1 from public.campus_chat_rooms r
      where r.id = room_id and lower(r.college_name) = lower(public.my_college_name())
    )
  )
  with check (
    auth.uid() = user_id
    and exists (
      select 1 from public.campus_chat_rooms r
      where r.id = room_id and lower(r.college_name) = lower(public.my_college_name())
    )
  );

drop policy if exists "campus_msgs_college_read" on public.campus_chat_messages;
drop policy if exists "campus_msgs_college_insert" on public.campus_chat_messages;
drop policy if exists "campus_msgs_sender_update" on public.campus_chat_messages;
create policy "campus_msgs_college_read" on public.campus_chat_messages for select
  using (
    auth.uid() is not null and (
      exists (
        select 1 from public.campus_chat_rooms r
        where r.id = room_id and lower(r.college_name) = lower(public.my_college_name())
      ) or public.is_admin()
    )
  );
create policy "campus_msgs_college_insert" on public.campus_chat_messages for insert
  with check (
    auth.uid() = sender_id
    and public.is_not_suspended()
    and exists (
      select 1 from public.campus_chat_rooms r
      where r.id = room_id and lower(r.college_name) = lower(public.my_college_name())
    )
  );
create policy "campus_msgs_sender_update" on public.campus_chat_messages for update
  using (auth.uid() = sender_id or public.is_admin())
  with check (auth.uid() = sender_id or public.is_admin());

-- Student Groups (Strict private group isolation!)
drop policy if exists "groups_read_authorized" on public.groups;
drop policy if exists "groups_auth_insert" on public.groups;
drop policy if exists "groups_admin_update" on public.groups;
create policy "groups_read_authorized" on public.groups for select
  using (
    auth.uid() is not null and (
      is_private = false
      or created_by = auth.uid()
      or exists (select 1 from public.group_members gm where gm.group_id = id and gm.user_id = auth.uid() and gm.status in ('active', 'pending', 'invited'))
      or public.is_admin()
    )
  );
create policy "groups_auth_insert" on public.groups for insert
  with check (auth.uid() = created_by and public.is_not_suspended());
create policy "groups_admin_update" on public.groups for update
  using (public.is_group_moderator(id) or public.is_admin())
  with check (public.is_group_moderator(id) or public.is_admin());

drop policy if exists "group_members_read" on public.group_members;
drop policy if exists "group_members_insert" on public.group_members;
drop policy if exists "group_members_update" on public.group_members;
drop policy if exists "group_members_delete" on public.group_members;
create policy "group_members_read" on public.group_members for select
  using (
    auth.uid() = user_id
    or public.is_group_member(group_id)
    or public.is_admin()
    or exists (select 1 from public.groups g where g.id = group_id and g.is_private = false)
  );
create policy "group_members_insert" on public.group_members for insert
  with check (
    public.is_not_suspended() and (
      (auth.uid() = user_id and status in ('active', 'pending') and (
        status = 'pending' or exists (select 1 from public.groups g where g.id = group_id and g.is_private = false)
      ))
      or public.is_group_moderator(group_id)
      or exists (select 1 from public.groups g where g.id = group_id and g.created_by = auth.uid())
    )
  );
create policy "group_members_update" on public.group_members for update
  using (
    public.is_group_moderator(group_id)
    or (auth.uid() = user_id and status = 'invited')
    or public.is_admin()
  );
create policy "group_members_delete" on public.group_members for delete
  using (auth.uid() = user_id or public.is_group_moderator(group_id) or public.is_admin());

drop policy if exists "group_messages_read" on public.group_messages;
drop policy if exists "group_messages_insert" on public.group_messages;
drop policy if exists "group_messages_update" on public.group_messages;
create policy "group_messages_read" on public.group_messages for select
  using (public.is_group_member(group_id) or public.is_admin());
create policy "group_messages_insert" on public.group_messages for insert
  with check (
    auth.uid() = sender_id
    and public.is_not_suspended()
    and public.is_group_member(group_id)
    and (message_type <> 'announcement' or public.is_group_moderator(group_id))
  );
create policy "group_messages_update" on public.group_messages for update
  using (auth.uid() = sender_id or public.is_group_moderator(group_id) or public.is_admin());

-- Wishlists
drop policy if exists "wishlists_own" on public.wishlists;
create policy "wishlists_own" on public.wishlists for all
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

-- Transactions & Reviews
drop policy if exists "transactions_participants_read" on public.transactions;
drop policy if exists "transactions_seller_insert" on public.transactions;
create policy "transactions_participants_read" on public.transactions for select
  using (auth.uid() = buyer_id or auth.uid() = seller_id or public.is_admin());
create policy "transactions_seller_insert" on public.transactions for insert
  with check (auth.uid() = seller_id);

drop policy if exists "reviews_public_read" on public.reviews;
drop policy if exists "reviews_eligible_insert" on public.reviews;
create policy "reviews_public_read" on public.reviews for select using (true);
create policy "reviews_eligible_insert" on public.reviews for insert
  with check (
    auth.uid() = reviewer_id
    and exists (
      select 1 from public.transactions t
      where t.id = transaction_id
        and t.status = 'completed'
        and (
          (t.buyer_id = auth.uid() and t.seller_id = reviewee_id)
          or (t.seller_id = auth.uid() and t.buyer_id = reviewee_id)
        )
    )
  );

-- Reports
drop policy if exists "reports_reporter_or_admin_read" on public.reports;
drop policy if exists "reports_auth_insert" on public.reports;
drop policy if exists "reports_admin_update" on public.reports;
create policy "reports_reporter_or_admin_read" on public.reports for select
  using (auth.uid() = reporter_id or public.is_admin());
create policy "reports_auth_insert" on public.reports for insert
  with check (auth.uid() = reporter_id);
create policy "reports_admin_update" on public.reports for update
  using (public.is_admin());

-- Notifications
drop policy if exists "notifications_own_read_update" on public.notifications;
drop policy if exists "notifications_own_update" on public.notifications;
drop policy if exists "notifications_auth_insert" on public.notifications;
create policy "notifications_own_read_update" on public.notifications for select
  using (auth.uid() = user_id);
create policy "notifications_own_update" on public.notifications for update
  using (auth.uid() = user_id);
create policy "notifications_auth_insert" on public.notifications for insert
  with check (auth.uid() is not null);

-- ============================================================================
-- STORAGE BUCKETS & POLICIES
-- ============================================================================

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values
  ('listing-images', 'listing-images', true, 5242880, array['image/jpeg', 'image/png', 'image/webp']),
  ('avatars', 'avatars', true, 3145728, array['image/jpeg', 'image/png', 'image/webp']),
  ('chat-media', 'chat-media', true, 5242880, array['image/jpeg', 'image/png', 'image/webp']),
  ('group-images', 'group-images', true, 5242880, array['image/jpeg', 'image/png', 'image/webp'])
on conflict (id) do nothing;

drop policy if exists "storage_public_read" on storage.objects;
drop policy if exists "storage_user_upload" on storage.objects;
drop policy if exists "storage_user_delete" on storage.objects;

create policy "storage_public_read" on storage.objects for select
  using (bucket_id in ('listing-images', 'avatars', 'chat-media', 'group-images'));

create policy "storage_user_upload" on storage.objects for insert
  with check (
    bucket_id in ('listing-images', 'avatars', 'chat-media', 'group-images')
    and auth.uid()::text = (storage.foldername(name))[1]
  );

create policy "storage_user_delete" on storage.objects for delete
  using (
    bucket_id in ('listing-images', 'avatars', 'chat-media', 'group-images')
    and (auth.uid()::text = (storage.foldername(name))[1] or public.is_admin())
  );

-- ============================================================================
-- REALTIME PUBLICATION
-- ============================================================================

do $$
begin
  alter publication supabase_realtime add table public.messages;
exception when duplicate_object then null;
end $$;
do $$
begin
  alter publication supabase_realtime add table public.conversations;
exception when duplicate_object then null;
end $$;
do $$
begin
  alter publication supabase_realtime add table public.notifications;
exception when duplicate_object then null;
end $$;
do $$
begin
  alter publication supabase_realtime add table public.listings;
exception when duplicate_object then null;
end $$;
do $$
begin
  alter publication supabase_realtime add table public.campus_chat_messages;
exception when duplicate_object then null;
end $$;
do $$
begin
  alter publication supabase_realtime add table public.group_messages;
exception when duplicate_object then null;
end $$;
do $$
begin
  alter publication supabase_realtime add table public.auctions;
exception when duplicate_object then null;
end $$;
do $$
begin
  alter publication supabase_realtime add table public.auction_bids;
exception when duplicate_object then null;
end $$;

-- ============================================================================
-- SEED DATA: INDIAN COLLEGES & 9 MARKETPLACE CATEGORIES
-- ============================================================================

insert into public.colleges (name, short_name, city, state, email_domains) values
  ('IIT Bombay', 'IITB', 'Mumbai', 'Maharashtra', array['iitb.ac.in']),
  ('IIT Delhi', 'IITD', 'New Delhi', 'Delhi', array['iitd.ac.in']),
  ('IIT Madras', 'IITM', 'Chennai', 'Tamil Nadu', array['iitm.ac.in', 'smail.iitm.ac.in']),
  ('NIT Trichy', 'NITT', 'Tiruchirappalli', 'Tamil Nadu', array['nitt.edu']),
  ('NIT Surathkal', 'NITK', 'Mangaluru', 'Karnataka', array['nitk.edu.in']),
  ('BITS Pilani', 'BITS', 'Pilani', 'Rajasthan', array['pilani.bits-pilani.ac.in', 'bits-pilani.ac.in']),
  ('VIT Vellore', 'VIT', 'Vellore', 'Tamil Nadu', array['vitstudent.ac.in', 'vit.ac.in']),
  ('University of Delhi', 'DU', 'New Delhi', 'Delhi', array['du.ac.in']),
  ('Anna University', 'CEG', 'Chennai', 'Tamil Nadu', array['annauniv.edu']),
  ('SRM Institute of Science & Technology', 'SRMIST', 'Chennai', 'Tamil Nadu', array['srmist.edu.in']),
  ('Manipal Institute of Technology', 'MIT', 'Manipal', 'Karnataka', array['learner.manipal.edu', 'manipal.edu']),
  ('Delhi Technological University', 'DTU', 'New Delhi', 'Delhi', array['dtu.ac.in']),
  ('Jadavpur University', 'JU', 'Kolkata', 'West Bengal', array['jadavpuruniversity.in']),
  ('COEP Technological University', 'COEP', 'Pune', 'Maharashtra', array['coeptech.ac.in'])
on conflict (name) do nothing;

insert into public.categories (name, slug, icon_key, sort_order) values
  ('Books & Study Material', 'books-study-material', 'menu_book', 1),
  ('Electronics', 'electronics', 'laptop', 2),
  ('Engineering Equipment', 'engineering-equipment', 'architecture', 3),
  ('Calculators', 'calculators', 'calculate', 4),
  ('Cycles & Transportation', 'cycles-transportation', 'pedal_bike', 5),
  ('Hostel Essentials', 'hostel-essentials', 'bed', 6),
  ('Fashion & Accessories', 'fashion-accessories', 'checkroom', 7),
  ('Sports Equipment', 'sports-equipment', 'sports_cricket', 8),
  ('Others', 'others', 'category', 9)
on conflict (slug) do nothing;
