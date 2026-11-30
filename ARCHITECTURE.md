# **Subscription Manager — Product Concept**

The app should feel less like a finance app and more like a **personal subscription planner and renewal calendar**.

Its central purpose is not just to record what someone pays. It should let them answer:

- What subscriptions do I currently have?
- What will I have to pay this week, month, or year?
- Which subscriptions are about to expire?
- What pack or plan should I renew with?
- Should I renew, downgrade, upgrade, pause, or cancel?
- How much money will I need to set aside for upcoming renewals?

I'd build it around three main pillars:

1. **Calendar:** When subscriptions happen.
2. **Subscriptions:** What the user owns or plans to purchase.
3. **Dashboard:** How much everything costs and what is coming next.

# **1. Overall application structure**

**SUBSCRIPTION MANAGER**

Proposed layout

Example home screen · Light theme

# **Overview**

Monday, 30 November

Monthly cost

# **₹2,849**

8 active subscriptions

Upcoming

# **₹799**

Next 7 days

**Upcoming renewals**

View all

Netflix

2 December · Monthly

**₹199**

Spotify

5 December · Monthly

**₹119**

Jio Fiber

8 December · Monthly

**₹481**

**November spending**

₹2,849

Illustrative spending trend

Calendar

Items

Insights

Settings

Illustrative interface only. The example amounts and subscriptions are mock data.

## **Recommended navigation**

| Section          | Purpose                                     |
| ---------------- | ------------------------------------------- |
| Overview         | Spending summary, alerts, upcoming renewals |
| Calendar         | Day, week, month and year planning          |
| Subscriptions    | List, small tiles and large tiles           |
| Settings/Profile | Preferences, currency, reminders, backups   |

A permanent **Add (+)** button should be accessible from the main screens. I wouldn't make adding a subscription a separate bottom-navigation destination.

# **2. Calendar — the central planning feature**

The calendar should be more than a visual representation of renewal dates. It should be the place where users plan and modify future subscription activity.

**Calendar**

Mock interface

DayWeekMonthYear

**December 2026**

S

M

T

W

T

F

S

29

30

1

2

3

4

5

6

7

8

9

10

11

12

13

14

15

16

17

18

19

20

21

22

23

24

25

26

27

28

29

30

31

1

2

Renewal

Planned purchase / change

**12 December · Selected date**

2 planned transactions · ₹798 total

Show selected date

*Interactive mockup: switch views and select dates to explore the proposed layout.*

### **Four calendar modes**

**Day view**

Show the events of a single day in chronological order. Each event should display the subscription name, expected cost, event type and status.

Allow users to:

- Mark a payment as completed.
- Change the next renewal date.
- Change the selected pack.
- Skip or cancel an upcoming renewal.
- Add a new planned subscription.

**Week view**

Use a compact agenda rather than a complicated hourly calendar. Subscriptions normally renew on dates, not at specific hours, so an hourly schedule would waste space.

Display each day with its associated renewal events and daily total.

**Month view**

This should be the default calendar view.

Use small colored dots or compact labels to indicate activity. Selecting a date opens an agenda beneath the calendar.

Important: don't cram subscription names and full prices inside every date cell. It will become difficult to read.

**Year view**

This view is for financial and long-term planning.

Display 12 months with:

- Number of renewals.
- Expected expenditure.
- Planned purchases.
- Highest-spending months.
- Annual expenditure estimate.

A user should be able to select a month and open its monthly calendar.

### **Essential calendar capabilities**

| Capability         | Description                                 |
| ------------------ | ------------------------------------------- |
| Drag/reschedule    | Change a planned renewal date               |
| Date selection     | View all events and transactions on a day   |
| Event creation     | Schedule a subscription or pack purchase    |
| Event modification | Change amount, plan or date                 |
| Event filtering    | Active, planned, cancelled, paid            |
| Calendar export    | Export selected events to device calendar   |
| Repeated events    | Automatically generate future renewal dates |

I'd also include a toggle between **Renewal dates** and **All planned activity**. Users might not want future purchases cluttering their regular renewal calendar.

# **3. Subscriptions — Items page**

This is the library of everything the user subscribes to, has subscribed to, or intends to subscribe to.

The page should offer three display modes:

**Subscriptions**

UI options

ListSmall tilesLarge tiles

**Netflix**

Entertainment · 2 Dec

**₹199**

**Spotify**

Music · 5 Dec

**₹119**

**Google One**

Storage · 10 Dec

**₹130**

### **List mode**

Best for users managing many subscriptions.

Display name, category, next renewal, amount and status in compact rows.

### **Small tile mode**

A good compromise between visual simplicity and information density. Two or three columns depending on screen width.

### **Large tile mode**

Best for fewer subscriptions where users prefer more details at a glance. Show the logo/icon, price, renewal information, plan and status.

### **Filters and sorting**

Provide quick filters:

- All
- Active
- Upcoming
- Planned
- Paused
- Expired
- Cancelled

And sorting options:

- Next renewal date
- Highest price
- Lowest price
- Recently added
- Alphabetical
- Category

Also include a search field and optional category filters.

# **4. Subscription details page**

Selecting an item should open a dedicated detail page.

SUBSCRIPTION DETAILS

# **Netflix**

Active

# **₹199/month**

Current subscription plan

Next renewal

**2 December 2026**

Billing cycle

**Monthly**

**Next renewal plan**

**Netflix Mobile**

Selected

# **₹149**

Example alternative pack for next renewal

Change next renewal plan

**Renewal history**

2 November 2026

**₹199**

2 October 2026

**₹199**

2 September 2026

**₹199**

Edit

Cancel

The actual detail page should have additional sections:

| Section           | Information                                       |
| ----------------- | ------------------------------------------------- |
| General           | Name, logo, category, description, website        |
| Current plan      | Pack name, amount, billing period                 |
| Renewal           | Renewal date and automatic/manual setting         |
| Next renewal plan | Proposed future pack and price                    |
| Reminders         | Reminder schedules and notification preferences   |
| History           | Previous renewals, payments, pack changes         |
| Notes             | Custom notes, account information (non-sensitive) |
| Statistics        | Total spent, average cost, annual projection      |

# **5. The most important feature: Renewal Planner**

This is the feature that would distinguish the application from a normal expense tracker.

A subscription should have two separate things:

**Current subscription:** What the user is currently paying for.

**Next renewal plan:** What the user intends to pay for next.

These do not need to be the same.

For example:

| Property | Current | Next renewal |
| -------- | ------- | ------------ |
| Service  | Jio     | Jio          |
| Pack     | ₹299    | ₹349         |
| Validity | 28 days | 30 days      |
| Date     | 2 Dec   | 30 Dec       |
| Status   | Active  | Planned      |

A user may want to upgrade, downgrade, change validity, or purchase a completely different pack.

### **Renewal planning modes**

**1. Repeat current plan**

Automatically use the same pack and amount for the next cycle.

Default option

**2. Choose another preset plan**

Select a different pack from saved or available plan options.

**3. Create a custom renewal**

Enter a new price, pack name, validity and renewal date.

**4. Decide later**

Keep the renewal date but mark the plan as undecided. Alert the user before the due date.

**5. Skip or discontinue**

Skip the upcoming cycle, pause the subscription or schedule cancellation.

### **Pack catalogue**

Allow multiple plans to be stored under one service.

For example, a Jio recharge entry could have:

| Pack   | Price        | Validity     |
| ------ | ------------ | ------------ |
| Pack A | ₹199         | 18 days      |
| Pack B | ₹299         | 28 days      |
| Pack C | ₹349         | 30 days      |
| Pack D | ₹899         | 90 days      |
| Custom | User-defined | User-defined |

These are illustrative sample values, not verified current plans.

A pack should contain:

- Pack name.
- Price in INR.
- Validity.
- Data/benefits description.
- Additional fees.
- Plan type.
- Notes.
- Source and last-verified date (optional for manually maintained catalogues).

**Important design decision:** Treat preset subscriptions and their prices as editable templates, not live pricing data. Prices and package terms change. The app should never silently overwrite a user's saved price with an outdated preset.

# **6. Add / Edit / Delete subscriptions**

Create one reusable form for adding and editing. Use a progressive form so the user only sees advanced fields when required.

### **Suggested form structure**

**Add subscription**

Example form layout

Subscription name

CategorySelect category

Amount (INR)

Billing cycleSelect...

Next renewal dateSelect date...

Subscription status

Active

Planned

**Optional information**

Plan / Pack name

Notes

Save subscription (mock form)

### **Additional optional fields**

Don't force every user to fill in everything. Offer an expandable Advanced section with:

- Start date.
- End date or expiry date.
- Renewal cycle anchor.
- Payment method.
- Website.
- Auto-renew enabled/disabled.
- Reminder preferences.
- Tax and convenience fees.
- Trial period.
- Custom validity in days.
- Grace period.
- Tags.

### **Delete behaviour**

I recommend three different actions:

| Action             | Behaviour                                     |
| ------------------ | --------------------------------------------- |
| Archive            | Remove from active lists but preserve history |
| Cancel             | Mark subscription as discontinued             |
| Delete permanently | Remove item and its associated data           |

A confirmation screen should explain which historical records will be removed. Default to cancellation or archiving rather than permanent deletion.

# **7. Dashboard and financial insights**

The dashboard should answer questions rather than simply display graphs.

### **Recommended dashboard sections**

**Financial overview**

Monthly equivalent

# **₹2,849**

Yearly estimate

# **₹34,188**

Active services

# **8**

Planned services

# **3**

**Spending by category**

Entertainment

₹1,200

Internet & Telecom

₹799

Software

₹513

Storage

₹337

**Upcoming costs**

Next 7 days

**₹799**

Next 30 days

**₹2,849**

Next 12 months

**₹34,188**

Sample data for demonstrating the dashboard, not actual financial calculations.

### **Useful calculations**

| Metric                    | Calculation                                    |
| ------------------------- | ---------------------------------------------- |
| Monthly equivalent        | Recurring charges normalized to monthly cost   |
| Annual estimate           | Monthly equivalent × 12                        |
| Upcoming expenditure      | Sum of expected charges within selected period |
| Actual expenditure        | Sum of confirmed payments                      |
| Average subscription cost | Monthly equivalent ÷ active subscription count |
| Category expenditure      | Sum of costs grouped by category               |
| Price changes             | Difference between previous and upcoming pack  |
| Savings from changes      | Difference between current and planned costs   |

For recurring subscriptions:

- Monthly: amount.
- Quarterly: amount ÷ 3.
- Half-yearly: amount ÷ 6.
- Yearly: amount ÷ 12.
- Weekly: amount × 52 ÷ 12.
- Daily: amount × 365 ÷ 12.

These are normalized estimates. Actual cash-flow forecasts must use the real renewal dates and amounts rather than relying on monthly equivalents.

Also distinguish **expected spending** from **confirmed spending**. A renewal reminder does not prove that a payment happened.

### **Other useful dashboard insights**

- Most expensive subscription.
- Cheapest subscription.
- Highest-spending category.
- Upcoming payment peak.
- Subscriptions unused or potentially unnecessary (user-labelled).
- Total spent since installation.
- Total number of renewals.
- Price increases over time.
- Cancelled subscription savings.
- Current versus planned monthly expenditure.

A particularly valuable feature would be a **future spending forecast**: let users see how much they expect to spend in the coming 3, 6, or 12 months.

# **8. Reminder and alarm system**

This should be configurable per subscription as well as globally.

### **Reminder options**

| Setting         | Example                         |
| --------------- | ------------------------------- |
| Before renewal  | 1, 3, 5, 7, 15 days             |
| On renewal date | At selected time                |
| After renewal   | Follow-up if not marked paid    |
| Expiry reminder | Before pack validity ends       |
| Custom reminder | Select any date and time        |
| Repeat reminder | Every day until action is taken |

### **Example reminder flow**

**Netflix renewal**

3 days left

# **₹199**

Renewal expected on 2 December 2026

**What would you like to do?**

**Renew current plan**

Continue with the current package.

**Change plan**

Choose a different package for the next cycle.

**Skip / Cancel**

Don't continue the subscription.

**Remind me later**

Snooze this notification.

I would support two reminder modes:

**Simple mode:** Automatically notify the user based on the subscription period and selected lead time.

**Advanced mode:** Let the user define multiple independent reminders, times, repeat intervals, and actions.

For Android, support notification channels, notification permission handling, reboot recovery, and configurable alarm behaviour. Exact alarms may require special permission on newer Android versions, so ordinary reminders should not depend on exact-alarm access.

# **9. Preset subscription catalogue**

Create a catalogue designed for Indian users, grouped into categories.

**Browse subscriptions**

**Entertainment**

Netflix, Prime Video, JioHotstar

**Music**

Spotify, Apple Music, YouTube Music

**Internet & Telecom**

Jio, Airtel, Vi, BSNL, broadband

**Cloud & Storage**

Google One, iCloud, Dropbox

**Software & Tools**

Microsoft 365, GitHub, JetBrains

**Education**

Coursera, Udemy, NPTEL-related services

**Gaming**

PlayStation Plus, Xbox, game passes

**Shopping & Membership**

Amazon Prime, memberships, clubs

Other categories could include health and fitness, insurance, news, transportation, utilities, domain/hosting, VPNs and financial services.

### **Catalogue behaviour**

When selecting a preset:

1. Select the service.
2. Choose an available saved plan, or choose custom.
3. Enter the amount and validity if unknown.
4. Set the start and renewal dates.
5. Configure reminders.
6. Save.

For a first release, the catalogue should mainly provide names, categories, logos and plan templates. Don't make the product dependent on external APIs for current prices.

# **10. Visual design system**

Your design direction should be **functional, restrained, and information-dense without becoming cramped**.

I'd avoid neon accents, excessive gradients, glassmorphism, decorative background effects, and oversized illustrations.

### **Proposed design direction**

**Colour palette**

Light mode · Proposed tokens

Background

\#F5F6F8

Surface

\#FFFFFF

Text

\#242A33

Primary

\#6686A8

Success

\#718E6C

Warning

\#D4A45C

Danger

\#C66F6A

Muted

\#A1A8B1

**Component styles**

Primary action

Secondary

Active

Upcoming

Overdue

Paused

Use semantic colours sparingly. Subscription category colours should be muted and consistent.

### **Visual guidelines**

| Element        | Recommendation                            |
| -------------- | ----------------------------------------- |
| Background     | Off-white or very light grey              |
| Cards          | White, subtle borders                     |
| Primary accent | Muted blue                                |
| Success        | Soft green                                |
| Warning        | Muted amber                               |
| Danger         | Muted red                                 |
| Typography     | Roboto or another clear sans-serif        |
| Corners        | 10–14dp                                   |
| Touch targets  | Around 48dp or larger                     |
| Icons          | Simple, consistent line icons             |
| Shadows        | Very subtle, preferably minimal           |
| Gradients      | Optional, extremely subtle; not necessary |

Use light mode as the initial default. Offer a restrained dark theme as a setting, rather than forcing a dark neon appearance.

### **UX priorities**

**Speed over decoration.** The user should be able to add a simple subscription in a few seconds.

**Progressive disclosure.** Don't display 20 fields at once. Basic information first, advanced settings when needed.

**Consistent interaction.** Reuse the same edit, reminder and renewal components throughout the app.

**Offline-first.** All major functionality should work without internet access.

**Predictable navigation.** Back navigation, save/cancel actions and confirmation messages should behave consistently.

# **11. Data model and underlying logic**

I'd separate the subscription service, the user's subscription, the available packs, and actual renewal records. These are different entities and should not be combined into one large subscription object.

| Entity         | Main fields                                          |
| -------------- | ---------------------------------------------------- |
| Service        | ID, name, category, logo, website                    |
| Subscription   | ID, service ID, status, current plan ID              |
| Plan / Pack    | ID, name, price, validity, features                  |
| Renewal Plan   | Subscription ID, planned date, selected pack, amount |
| Renewal Event  | Date, expected amount, status                        |
| Payment Record | Date, paid amount, payment method                    |
| Reminder Rule  | Lead time, time, repeat settings                     |
| Category       | ID, name, colour                                     |
| Settings       | Currency, theme, date format, preferences            |

### **Important status separation**

Don't use a single status field for everything.

For example:

- Subscription status: Active, Planned, Paused, Cancelled, Expired.
- Renewal status: Upcoming, Planned, Due, Paid, Skipped, Failed, Overdue.
- Renewal decision: Repeat current, Change plan, Decide later, Discontinue.

This makes calendar behaviour and financial calculations much easier to implement.

### **Renewal engine**

The basic logic should be:

1. Read the subscription's billing period and renewal anchor.
2. Calculate its next expected renewal date.
3. Check whether a custom next-renewal plan exists.
4. Use the planned pack and price when present.
5. Otherwise, use the current pack.
6. Create an upcoming renewal event.
7. Schedule the user's reminder rules.
8. Once marked paid, save the payment and advance the next renewal.

For variable-validity services such as mobile recharges, calculate the next date using the selected pack's validity rather than assuming every month has the same duration.

Also, don't automatically assume that a subscription has been paid just because its expected renewal date has passed.

# **12. Additional features worth considering**

These would make the application substantially more useful, but I wouldn't put all of them into version one.

| Feature                    | Why it matters                          | Priority |
| -------------------------- | --------------------------------------- | -------- |
| Subscription comparison    | Compare different saved packs           | High     |
| Multiple renewal scenarios | Compare future expenditure              | High     |
| CSV export                 | Portability and personal records        | High     |
| Local backup/restore       | Protect user data                       | High     |
| Custom tags                | Organize subscriptions                  | Medium   |
| Widget                     | Show next renewal on home screen        | Medium   |
| Calendar integration       | Show renewals in device calendar        | Medium   |
| Trial tracking             | Warn before free trials expire          | High     |
| Household subscriptions    | Track shared costs and contributors     | Medium   |
| Multiple currencies        | Useful for international services       | Low      |
| Price history              | Track changes over time                 | Medium   |
| Payment tracking           | Separate expected and actual costs      | High     |
| Spending limits            | Warn when projected costs exceed budget | Medium   |
| Multiple profiles          | Separate personal and work expenses     | Low      |
| Import from CSV            | Migrate from another tracker            | Medium   |

A particularly interesting addition would be **what-if planning**.

For example:

> What would my monthly spending become if I upgraded Spotify, downgraded Netflix and added Microsoft 365?

The user could make these changes in a temporary scenario without affecting their real subscriptions. The dashboard would show the projected cost difference.

# **13. Recommended development roadmap**

I would avoid building the full application in one go. The renewal engine, event model and calendar should be designed properly from the beginning, even if some advanced features come later.

| Phase                      | Features                                       |
| -------------------------- | ---------------------------------------------- |
| 1. Foundation              | Local database, navigation, design system      |
| 2. Subscription management | Presets, custom entries, add/edit/archive      |
| 3. Calendar                | Day, week, month, year, event generation       |
| 4. Renewal planner         | Current pack, next pack, custom scheduling     |
| 5. Reminders               | Notifications, alarms, repeat rules, snooze    |
| 6. Dashboard               | Spending, category breakdown, forecasts        |
| 7. Quality of life         | Backup, restore, CSV, widgets, calendar export |
| 8. Advanced                | Scenarios, price history, household tracking   |

### **Phase 9 behavior**

- Subscriptions may store an optional free-trial end date. Trials ending within seven days are highlighted on the subscription card and Overview screen.
- The Settings screen accepts an optional monthly spending limit in the active display currency. Overview warns when projected active monthly spending exceeds that limit; limits are not converted across currencies.
- Phase 9 remains offline-first and is included in full `.subman` backups. Trial and limit fields default safely when restoring older backup versions.

### **Phase 8 behavior**

- What-if scenarios store signed monthly adjustments separately from real subscriptions. Projections are grouped by currency and do not assume exchange rates.
- Price history keeps an initial plan snapshot and records later changes to the plan name, price, currency, billing cycle, or custom validity. Existing subscriptions receive a baseline during the database migration.
- Household members can be assigned a share of a subscription in that subscription's currency. Shares are kept even when their total exceeds the current price; the UI warns about the mismatch without changing the subscription.
- Version 2 backups include Phase 8 data while remaining able to restore version 1 backups with empty advanced-feature tables.

### **Suggested Android technology stack**

Since this is intended as a native Android application:

| Layer                | Recommendation                                       |
| -------------------- | ---------------------------------------------------- |
| Language             | Kotlin                                               |
| UI                   | Jetpack Compose                                      |
| Design               | Material 3, customized                               |
| Architecture         | MVVM with repository pattern                         |
| Database             | Room                                                 |
| Preferences          | DataStore                                            |
| Background work      | WorkManager                                          |
| Reminders            | NotificationManager + AlarmManager where appropriate |
| Navigation           | Navigation Compose                                   |
| Charts               | Compose-compatible chart library                     |
| Dependency injection | Hilt or Koin                                         |
| Testing              | JUnit, Compose UI tests                              |

I would start with Kotlin and Jetpack Compose rather than making a cross-platform application immediately. The calendar, notification and alarm requirements benefit from native Android integration.

# **14. My recommended MVP**

The first release should have these screens:

**Version 1.0**

Recommended scope

1. **Overview**

   Spending summary, next renewals, upcoming expenditure and subscription count.
2. **Calendar**

   Four calendar modes with selectable dates and event details.
3. **Subscriptions**

   List, small tile and large tile layouts, filters, sorting and search.
4. **Subscription detail**

   Current pack, next renewal plan, history and reminder settings.
5. **Add/Edit form**

   Preset and custom services, billing period, date and amount.
6. **Renewal planner**

   Repeat, change pack, customize, decide later, skip or cancel.
7. **Reminder manager**

   Customizable alerts, snooze, repeat and notification actions.
8. **Settings**

   INR, theme, date format, backups and notification preferences.

## **15. Decisions I'd lock in before development**

There are a few design choices that will have a large impact on the quality of the app:

| Design question             | My recommendation                                                   |
| --------------------------- | ------------------------------------------------------------------- |
| Default home screen         | Overview                                                            |
| Default calendar mode       | Month                                                               |
| Default subscription layout | List                                                                |
| Currency                    | INR (₹), configurable later                                         |
| Preset prices               | Editable, manually verified                                         |
| Default renewal behaviour   | Repeat current plan, but require user confirmation when appropriate |
| Data storage                | Local-first                                                         |
| Delete behaviour            | Archive/cancel by default                                           |
| Reminders                   | Per-subscription and global                                         |
| Theme                       | Light default, optional dark                                        |
| Financial forecasts         | Separate actual, expected and hypothetical amounts                  |

**One important distinction:** A subscription manager should not assume that every recurring service behaves like Netflix. A mobile recharge can involve variable validity and pack changes; broadband can have a recurring bill; a domain may renew annually; a free trial may convert into a paid subscription; and a prepaid service might require a new manual purchase. The data model should support all of these without awkward workarounds.

My strongest recommendation is to make the **Renewal Planner + Calendar** the defining feature, with the dashboard acting as the financial overview. This gives the application a more distinctive purpose than simply listing subscriptions and adding up their prices.