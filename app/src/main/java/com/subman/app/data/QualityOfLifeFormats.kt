package com.subman.app.data

import com.subman.app.data.local.SubscriptionRow
import com.subman.app.data.model.PaymentRecordEntity
import com.subman.app.data.model.PlanEntity
import com.subman.app.data.model.PriceHistoryEntity
import com.subman.app.data.model.ReminderRuleEntity
import com.subman.app.data.model.RenewalEventEntity
import com.subman.app.data.model.RenewalPlanEntity
import com.subman.app.data.model.ScenarioAdjustmentEntity
import com.subman.app.data.model.ScenarioEntity
import com.subman.app.data.model.ServiceEntity
import com.subman.app.data.model.SubscriptionContributionEntity
import com.subman.app.data.model.SubscriptionEntity
import com.subman.app.data.model.HouseholdMemberEntity
import java.time.DateTimeException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.LocalDate
import java.math.BigDecimal
import java.util.Currency
import java.util.Locale

data class AppSettingsBackup(
    val currencyCode: String = "INR",
    val theme: String = "LIGHT",
    val remindersEnabled: Boolean = false,
    val defaultReminderDays: Int = 3,
    val defaultReminderHour: Int = 9,
    val defaultReminderMinute: Int = 0,
    val defaultRepeatDaily: Boolean = false,
    val monthlyLimitMinorUnits: Long? = null,
)

data class AppBackupSnapshot(
    val services: List<ServiceEntity>,
    val plans: List<PlanEntity>,
    val subscriptions: List<SubscriptionEntity>,
    val renewalPlans: List<RenewalPlanEntity>,
    val renewalEvents: List<RenewalEventEntity>,
    val paymentRecords: List<PaymentRecordEntity>,
    val reminderRules: List<ReminderRuleEntity>,
    val settings: AppSettingsBackup,
    val priceHistory: List<PriceHistoryEntity> = emptyList(),
    val scenarios: List<ScenarioEntity> = emptyList(),
    val scenarioAdjustments: List<ScenarioAdjustmentEntity> = emptyList(),
    val householdMembers: List<HouseholdMemberEntity> = emptyList(),
    val contributions: List<SubscriptionContributionEntity> = emptyList(),
)

object AppBackupCodec {
    private const val MAGIC = "SUBMAN-BACKUP"
    private const val VERSION = 3
    private const val MAX_BACKUP_BYTES = 32 * 1024 * 1024
    private const val MAX_ROWS = 10_000
    private const val MAX_TEXT_BYTES = 1024 * 1024

    fun encode(snapshot: AppBackupSnapshot): ByteArray {
        validate(snapshot)
        val bytes = BoundedByteArrayOutputStream(MAX_BACKUP_BYTES)
        DataOutputStream(bytes).use { output ->
            output.writeText(MAGIC)
            output.writeInt(VERSION)
            output.writeRows(snapshot.services) { service ->
                writeText(service.id)
                writeText(service.name)
                writeText(service.category)
                writeNullableText(service.website)
                writeLong(service.createdAtEpochMillis)
            }
            output.writeRows(snapshot.plans) { plan ->
                writeText(plan.id)
                writeText(plan.serviceId)
                writeText(plan.name)
                writeLong(plan.priceMinorUnits)
                writeText(plan.currencyCode)
                writeText(plan.billingCycle)
                writeNullableInt(plan.validityDays)
                writeNullableText(plan.features)
            }
            output.writeRows(snapshot.subscriptions) { subscription ->
                writeText(subscription.id)
                writeText(subscription.serviceId)
                writeNullableText(subscription.currentPlanId)
                writeText(subscription.status)
                writeNullableLong(subscription.startDateEpochMillis)
                writeNullableLong(subscription.nextRenewalDateEpochMillis)
                writeBoolean(subscription.autoRenew)
                writeNullableText(subscription.notes)
                writeLong(subscription.createdAtEpochMillis)
                if (VERSION >= 3) writeNullableLong(subscription.trialEndEpochMillis)
            }
            output.writeRows(snapshot.renewalPlans) { plan ->
                writeText(plan.id)
                writeText(plan.subscriptionId)
                writeNullableText(plan.planId)
                writeLong(plan.plannedDateEpochMillis)
                writeText(plan.decision)
                writeLong(plan.amountMinorUnits)
                writeText(plan.currencyCode)
                writeLong(plan.createdAtEpochMillis)
            }
            output.writeRows(snapshot.renewalEvents) { event ->
                writeText(event.id)
                writeText(event.subscriptionId)
                writeLong(event.dueDateEpochMillis)
                writeLong(event.expectedAmountMinorUnits)
                writeText(event.currencyCode)
                writeText(event.status)
                writeNullableText(event.renewalDecision)
            }
            output.writeRows(snapshot.paymentRecords) { payment ->
                writeText(payment.id)
                writeText(payment.subscriptionId)
                writeNullableText(payment.renewalEventId)
                writeLong(payment.paidAtEpochMillis)
                writeLong(payment.amountMinorUnits)
                writeText(payment.currencyCode)
                writeNullableText(payment.paymentMethod)
            }
            output.writeRows(snapshot.reminderRules) { rule ->
                writeText(rule.id)
                writeText(rule.subscriptionId)
                writeInt(rule.daysBefore)
                writeInt(rule.hourOfDay)
                writeInt(rule.minute)
                writeBoolean(rule.enabled)
                writeBoolean(rule.repeatDaily)
                writeNullableLong(rule.nextTriggerEpochMillis)
                writeNullableLong(rule.snoozedUntilEpochMillis)
            }
            with(snapshot.settings) {
                output.writeText(currencyCode)
                output.writeText(theme)
                output.writeBoolean(remindersEnabled)
                output.writeInt(defaultReminderDays)
                output.writeInt(defaultReminderHour)
                output.writeInt(defaultReminderMinute)
                output.writeBoolean(defaultRepeatDaily)
                output.writeNullableLong(monthlyLimitMinorUnits)
            }
            output.writeRows(snapshot.priceHistory) { record ->
                writeText(record.id)
                writeText(record.subscriptionId)
                writeNullableText(record.planId)
                writeText(record.planName)
                writeLong(record.priceMinorUnits)
                writeText(record.currencyCode)
                writeText(record.billingCycle)
                writeNullableInt(record.validityDays)
                writeLong(record.recordedAtEpochMillis)
            }
            output.writeRows(snapshot.scenarios) { scenario ->
                writeText(scenario.id)
                writeText(scenario.name)
                writeLong(scenario.createdAtEpochMillis)
            }
            output.writeRows(snapshot.scenarioAdjustments) { adjustment ->
                writeText(adjustment.id)
                writeText(adjustment.scenarioId)
                writeText(adjustment.description)
                writeText(adjustment.currencyCode)
                writeLong(adjustment.monthlyDeltaMinorUnits)
                writeLong(adjustment.createdAtEpochMillis)
            }
            output.writeRows(snapshot.householdMembers) { member ->
                writeText(member.id)
                writeText(member.name)
                writeLong(member.createdAtEpochMillis)
            }
            output.writeRows(snapshot.contributions) { contribution ->
                writeText(contribution.id)
                writeText(contribution.subscriptionId)
                writeText(contribution.householdMemberId)
                writeLong(contribution.amountMinorUnits)
                writeText(contribution.currencyCode)
                writeLong(contribution.updatedAtEpochMillis)
            }
        }
        return bytes.toByteArray()
    }

    fun decode(bytes: ByteArray): AppBackupSnapshot {
        require(bytes.isNotEmpty() && bytes.size <= MAX_BACKUP_BYTES) {
            "The backup file is empty or too large."
        }
        val snapshot = DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            require(input.readText() == MAGIC) { "This is not a SubMan backup file." }
            val version = input.readInt()
            require(version in 1..VERSION) { "This backup format version is not supported." }
            val services = input.readRows {
                ServiceEntity(
                    id = readText(),
                    name = readText(),
                    category = readText(),
                    website = readNullableText(),
                    createdAtEpochMillis = readLong(),
                )
            }
            val plans = input.readRows {
                PlanEntity(
                    id = readText(),
                    serviceId = readText(),
                    name = readText(),
                    priceMinorUnits = readLong(),
                    currencyCode = readText(),
                    billingCycle = readText(),
                    validityDays = readNullableInt(),
                    features = readNullableText(),
                )
            }
            val subscriptions = input.readRows {
                SubscriptionEntity(
                    id = readText(),
                    serviceId = readText(),
                    currentPlanId = readNullableText(),
                    status = readText(),
                    startDateEpochMillis = readNullableLong(),
                    nextRenewalDateEpochMillis = readNullableLong(),
                    autoRenew = readBoolean(),
                    notes = readNullableText(),
                    createdAtEpochMillis = readLong(),
                    trialEndEpochMillis = if (version >= 3) readNullableLong() else null,
                )
            }
            val renewalPlans = input.readRows {
                RenewalPlanEntity(
                    id = readText(),
                    subscriptionId = readText(),
                    planId = readNullableText(),
                    plannedDateEpochMillis = readLong(),
                    decision = readText(),
                    amountMinorUnits = readLong(),
                    currencyCode = readText(),
                    createdAtEpochMillis = readLong(),
                )
            }
            val renewalEvents = input.readRows {
                RenewalEventEntity(
                    id = readText(),
                    subscriptionId = readText(),
                    dueDateEpochMillis = readLong(),
                    expectedAmountMinorUnits = readLong(),
                    currencyCode = readText(),
                    status = readText(),
                    renewalDecision = readNullableText(),
                )
            }
            val paymentRecords = input.readRows {
                PaymentRecordEntity(
                    id = readText(),
                    subscriptionId = readText(),
                    renewalEventId = readNullableText(),
                    paidAtEpochMillis = readLong(),
                    amountMinorUnits = readLong(),
                    currencyCode = readText(),
                    paymentMethod = readNullableText(),
                )
            }
            val reminderRules = input.readRows {
                ReminderRuleEntity(
                    id = readText(),
                    subscriptionId = readText(),
                    daysBefore = readInt(),
                    hourOfDay = readInt(),
                    minute = readInt(),
                    enabled = readBoolean(),
                    repeatDaily = readBoolean(),
                    nextTriggerEpochMillis = readNullableLong(),
                    snoozedUntilEpochMillis = readNullableLong(),
                )
            }
            val settings = AppSettingsBackup(
                currencyCode = input.readText(),
                theme = input.readText(),
                remindersEnabled = input.readBoolean(),
                defaultReminderDays = input.readInt(),
                defaultReminderHour = input.readInt(),
                defaultReminderMinute = input.readInt(),
                defaultRepeatDaily = input.readBoolean(),
                monthlyLimitMinorUnits = if (version >= 3) input.readNullableLong() else null,
            )
            val priceHistory = if (version >= 2) input.readRows {
                PriceHistoryEntity(
                    id = readText(),
                    subscriptionId = readText(),
                    planId = readNullableText(),
                    planName = readText(),
                    priceMinorUnits = readLong(),
                    currencyCode = readText(),
                    billingCycle = readText(),
                    validityDays = readNullableInt(),
                    recordedAtEpochMillis = readLong(),
                )
            } else {
                emptyList()
            }
            val scenarios = if (version >= 2) input.readRows {
                ScenarioEntity(
                    id = readText(),
                    name = readText(),
                    createdAtEpochMillis = readLong(),
                )
            } else {
                emptyList()
            }
            val scenarioAdjustments = if (version >= 2) input.readRows {
                ScenarioAdjustmentEntity(
                    id = readText(),
                    scenarioId = readText(),
                    description = readText(),
                    currencyCode = readText(),
                    monthlyDeltaMinorUnits = readLong(),
                    createdAtEpochMillis = readLong(),
                )
            } else {
                emptyList()
            }
            val householdMembers = if (version >= 2) input.readRows {
                HouseholdMemberEntity(
                    id = readText(),
                    name = readText(),
                    createdAtEpochMillis = readLong(),
                )
            } else {
                emptyList()
            }
            val contributions = if (version >= 2) input.readRows {
                SubscriptionContributionEntity(
                    id = readText(),
                    subscriptionId = readText(),
                    householdMemberId = readText(),
                    amountMinorUnits = readLong(),
                    currencyCode = readText(),
                    updatedAtEpochMillis = readLong(),
                )
            } else {
                emptyList()
            }
            require(input.read() == -1) { "The backup contains unexpected trailing data." }
            AppBackupSnapshot(
                services = services,
                plans = plans,
                subscriptions = subscriptions,
                renewalPlans = renewalPlans,
                renewalEvents = renewalEvents,
                paymentRecords = paymentRecords,
                reminderRules = reminderRules,
                settings = settings,
                priceHistory = priceHistory,
                scenarios = scenarios,
                scenarioAdjustments = scenarioAdjustments,
                householdMembers = householdMembers,
                contributions = contributions,
            )
        }
        validate(snapshot)
        return snapshot
    }

    private fun validate(snapshot: AppBackupSnapshot) {
        val services = snapshot.services.map { it.id }.requireUnique("service")
        snapshot.plans.map { it.id }.requireUnique("plan")
        val plansById = snapshot.plans.associateBy { it.id }
        val subscriptions = snapshot.subscriptions.map { it.id }.requireUnique("subscription")
        val renewalEvents = snapshot.renewalEvents.map { it.id }.requireUnique("renewal event")
        snapshot.renewalPlans.map { it.id }.requireUnique("renewal plan")
        snapshot.paymentRecords.map { it.id }.requireUnique("payment")
        snapshot.reminderRules.map { it.id }.requireUnique("reminder rule")
        snapshot.priceHistory.map { it.id }.requireUnique("price history record")
        snapshot.scenarios.map { it.id }.requireUnique("scenario")
        snapshot.scenarioAdjustments.map { it.id }.requireUnique("scenario adjustment")
        val householdMemberIds = snapshot.householdMembers.map { it.id }
            .requireUnique("household member")
        snapshot.contributions.map { it.id }.requireUnique("contribution")
        snapshot.renewalPlans.map { it.subscriptionId }.requireUnique("subscription renewal plan")
        snapshot.reminderRules.map { it.subscriptionId }.requireUnique("subscription reminder rule")
        require(
            snapshot.contributions.map { it.subscriptionId to it.householdMemberId }.distinct().size ==
                snapshot.contributions.size,
        ) { "The backup contains duplicate household contributions." }

        require(snapshot.services.all { it.name.isNotBlank() && it.category.isNotBlank() }) {
            "The backup contains an invalid service."
        }
        snapshot.plans.forEach { requireCurrencyCode(it.currencyCode) }
        snapshot.renewalPlans.forEach { requireCurrencyCode(it.currencyCode) }
        snapshot.renewalEvents.forEach { requireCurrencyCode(it.currencyCode) }
        snapshot.paymentRecords.forEach { requireCurrencyCode(it.currencyCode) }
        snapshot.priceHistory.forEach { requireCurrencyCode(it.currencyCode) }
        snapshot.scenarioAdjustments.forEach { requireCurrencyCode(it.currencyCode) }
        snapshot.contributions.forEach { requireCurrencyCode(it.currencyCode) }
        requireCurrencyCode(snapshot.settings.currencyCode)
        require(snapshot.settings.theme.isNotBlank()) { "The backup contains an invalid theme." }
        require(snapshot.plans.all { it.serviceId in services }) {
            "The backup contains a plan without its service."
        }
        require(snapshot.subscriptions.all {
            it.serviceId in services &&
                (it.currentPlanId == null || plansById[it.currentPlanId]?.serviceId == it.serviceId)
        }) {
            "The backup contains a subscription with missing related data."
        }
        val subscriptionsById = snapshot.subscriptions.associateBy { it.id }
        require(snapshot.renewalPlans.all { renewalPlan ->
            val subscription = subscriptionsById[renewalPlan.subscriptionId]
            subscription != null &&
                (renewalPlan.planId == null ||
                    plansById[renewalPlan.planId]?.serviceId == subscription.serviceId)
        }) {
            "The backup contains a renewal plan with missing related data."
        }
        require(snapshot.renewalEvents.all { it.subscriptionId in subscriptions }) {
            "The backup contains a renewal event without its subscription."
        }
        require(snapshot.paymentRecords.all {
            it.subscriptionId in subscriptions &&
                (it.renewalEventId == null || it.renewalEventId in renewalEvents)
        }) {
            "The backup contains a payment with missing related data."
        }
        require(snapshot.reminderRules.all { it.subscriptionId in subscriptions }) {
            "The backup contains a reminder without its subscription."
        }
        require(snapshot.priceHistory.all { record ->
            val subscription = subscriptionsById[record.subscriptionId]
            subscription != null &&
                (record.planId == null ||
                    plansById[record.planId]?.serviceId == subscription.serviceId)
        }) {
            "The backup contains price history with missing related data."
        }
        val scenarioIds = snapshot.scenarios.map { it.id }.toSet()
        require(snapshot.scenarios.all { it.name.isNotBlank() }) {
            "The backup contains an invalid scenario."
        }
        require(snapshot.scenarioAdjustments.all {
            it.scenarioId in scenarioIds &&
                it.description.isNotBlank() &&
                it.monthlyDeltaMinorUnits != 0L
        }) {
            "The backup contains an invalid scenario adjustment."
        }
        require(snapshot.householdMembers.all { it.name.isNotBlank() }) {
            "The backup contains an invalid household member."
        }
        require(snapshot.contributions.all {
            it.subscriptionId in subscriptions &&
                it.householdMemberId in householdMemberIds &&
                it.amountMinorUnits > 0L
        }) {
            "The backup contains a contribution with missing related data."
        }
        require(
            snapshot.settings.defaultReminderDays >= 0 &&
                snapshot.settings.defaultReminderHour in 0..23 &&
                snapshot.settings.defaultReminderMinute in 0..59 &&
                (snapshot.settings.monthlyLimitMinorUnits == null ||
                    snapshot.settings.monthlyLimitMinorUnits >= 0L),
        ) { "The backup contains invalid reminder settings." }
        require(
            snapshot.services.size + snapshot.plans.size + snapshot.subscriptions.size +
                snapshot.renewalPlans.size + snapshot.renewalEvents.size +
                snapshot.paymentRecords.size + snapshot.reminderRules.size +
                snapshot.priceHistory.size + snapshot.scenarios.size +
                snapshot.scenarioAdjustments.size + snapshot.householdMembers.size +
                snapshot.contributions.size <= MAX_ROWS,
        ) { "The backup contains too many records." }
    }

    private fun List<String>.requireUnique(label: String): Set<String> {
        require(size == distinct().size) { "The backup contains duplicate $label IDs." }
        return toSet()
    }

    private fun requireCurrencyCode(currencyCode: String) {
        require(currencyCode.matches(Regex("[A-Z]{3}"))) {
            "The backup contains an invalid currency code."
        }
        Currency.getInstance(currencyCode)
    }

    private fun DataOutputStream.writeText(value: String) {
        val encoded = value.toByteArray(StandardCharsets.UTF_8)
        require(encoded.size <= MAX_TEXT_BYTES) { "A backup field is too large." }
        writeInt(encoded.size)
        write(encoded)
    }

    private fun DataOutputStream.writeNullableText(value: String?) {
        writeBoolean(value != null)
        if (value != null) writeText(value)
    }

    private fun DataOutputStream.writeNullableLong(value: Long?) {
        writeBoolean(value != null)
        if (value != null) writeLong(value)
    }

    private fun DataOutputStream.writeNullableInt(value: Int?) {
        writeBoolean(value != null)
        if (value != null) writeInt(value)
    }

    private inline fun <T> DataOutputStream.writeRows(rows: List<T>, writeRow: DataOutputStream.(T) -> Unit) {
        require(rows.size <= MAX_ROWS) { "The backup contains too many records." }
        writeInt(rows.size)
        rows.forEach { writeRow(it) }
    }

    private fun DataInputStream.readText(): String {
        val size = readInt()
        require(size in 0..MAX_TEXT_BYTES) { "The backup contains an invalid text field." }
        val bytes = ByteArray(size)
        readFully(bytes)
        return String(bytes, StandardCharsets.UTF_8)
    }

    private fun DataInputStream.readNullableText(): String? =
        if (readBoolean()) readText() else null

    private fun DataInputStream.readNullableLong(): Long? =
        if (readBoolean()) readLong() else null

    private fun DataInputStream.readNullableInt(): Int? =
        if (readBoolean()) readInt() else null

    private inline fun <T> DataInputStream.readRows(readRow: DataInputStream.() -> T): List<T> {
        val count = readInt()
        require(count in 0..MAX_ROWS) { "The backup contains an invalid record count." }
        return List(count) { readRow() }
    }

    private class BoundedByteArrayOutputStream(private val maxBytes: Int) : ByteArrayOutputStream() {
        override fun write(value: Int) {
            require(count < maxBytes) { "Backup is too large." }
            super.write(value)
        }

        override fun write(buffer: ByteArray, offset: Int, length: Int) {
            require(length <= maxBytes - count) { "Backup is too large." }
            super.write(buffer, offset, length)
        }
    }
}

data class CsvSubscription(
    val serviceName: String,
    val category: String,
    val website: String?,
    val planName: String?,
    val amountMinorUnits: Long,
    val currencyCode: String,
    val billingCycle: String,
    val validityDays: Int?,
    val status: String,
    val startDateEpochMillis: Long?,
    val nextRenewalDateEpochMillis: Long?,
    val autoRenew: Boolean,
    val notes: String?,
)

object SubscriptionCsvCodec {
    private val headers = listOf(
        "serviceName",
        "category",
        "website",
        "planName",
        "amount",
        "currencyCode",
        "billingCycle",
        "validityDays",
        "status",
        "startDate",
        "nextRenewalDate",
        "autoRenew",
        "notes",
    )
    private const val MAX_ROWS = 10_000

    fun encode(subscriptions: List<SubscriptionRow>): String = buildString {
        appendCsvRow(headers)
        subscriptions.forEach { subscription ->
            appendCsvRow(
                listOf(
                    subscription.serviceName,
                    subscription.category,
                    subscription.website,
                    subscription.planName,
                    subscription.priceMinorUnits
                        ?.let { BigDecimal.valueOf(it, 2).toPlainString() },
                    subscription.currencyCode,
                    subscription.billingCycle,
                    subscription.validityDays?.toString(),
                    subscription.status,
                    subscription.startDateEpochMillis?.toCsvDate(),
                    subscription.nextRenewalDateEpochMillis?.toCsvDate(),
                    subscription.autoRenew.toString(),
                    subscription.notes,
                ),
            )
        }
    }

    fun decode(csv: String): List<CsvSubscription> {
        val rows = parseCsv(csv.removePrefix("\uFEFF"))
        require(rows.isNotEmpty() && rows.first() == headers) {
            "CSV headers do not match the SubMan subscription export format."
        }
        val dataRows = rows.drop(1).filterNot { row -> row.all(String::isEmpty) }
        require(dataRows.size <= MAX_ROWS) { "The CSV contains too many subscriptions." }
        return dataRows.mapIndexed { index, row ->
            require(row.size == headers.size) {
                "CSV row ${index + 2} has ${row.size} columns; expected ${headers.size}."
            }
            val fields = row.withIndex().associate { headers[it.index] to it.value }
            fun required(name: String): String =
                fields.getValue(name).also {
                    require(it.isNotBlank()) { "CSV row ${index + 2} is missing $name." }
                }
            fun optionalDate(name: String): Long? {
                val value = fields.getValue(name)
                if (value.isBlank()) return null
                return try {
                    LocalDate.parse(value).atStartOfDay(ZoneId.systemDefault())
                        .toInstant().toEpochMilli()
                } catch (exception: DateTimeException) {
                    throw IllegalArgumentException("CSV row ${index + 2} has an invalid $name.")
                }
            }

            val amount = MoneyParser.parseMinorUnits(required("amount"))
            require(amount != null && amount > 0) {
                "CSV row ${index + 2} must have a positive amount with up to two decimals."
            }
            val currencyCode = required("currencyCode").uppercase(Locale.ROOT)
            require(currencyCode.matches(Regex("[A-Z]{3}"))) {
                "CSV row ${index + 2} has an invalid currency code."
            }
            Currency.getInstance(currencyCode)
            val cycle = required("billingCycle")
            val status = required("status").uppercase(Locale.ROOT)
            require(status in SUBSCRIPTION_STATUSES) {
                "CSV row ${index + 2} has an unsupported subscription status."
            }
            val validity = fields.getValue("validityDays").takeIf(String::isNotBlank)?.toIntOrNull()
            require(fields.getValue("validityDays").isBlank() || validity != null && validity > 0) {
                "CSV row ${index + 2} has an invalid validity."
            }
            val autoRenewText = required("autoRenew").lowercase(Locale.ROOT)
            require(autoRenewText == "true" || autoRenewText == "false") {
                "CSV row ${index + 2} must use true or false for autoRenew."
            }
            CsvSubscription(
                serviceName = required("serviceName").trim(),
                category = required("category").trim(),
                website = fields.getValue("website").takeIf(String::isNotBlank),
                planName = fields.getValue("planName").takeIf(String::isNotBlank),
                amountMinorUnits = amount,
                currencyCode = currencyCode,
                billingCycle = cycle,
                validityDays = validity,
                status = status,
                startDateEpochMillis = optionalDate("startDate"),
                nextRenewalDateEpochMillis = optionalDate("nextRenewalDate"),
                autoRenew = autoRenewText == "true",
                notes = fields.getValue("notes").takeIf(String::isNotBlank),
            )
        }
    }

    private fun StringBuilder.appendCsvRow(fields: List<String?>) {
        append(fields.joinToString(",") { field ->
            val value = field.orEmpty()
            if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
                "\"${value.replace("\"", "\"\"")}\""
            } else {
                value
            }
        })
        append("\r\n")
    }

    private fun parseCsv(csv: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var afterQuote = false
        var index = 0

        fun finishField() {
            row += field.toString()
            field.setLength(0)
            afterQuote = false
        }

        fun finishRow() {
            finishField()
            rows += row.toList()
            require(rows.size <= MAX_ROWS + 1) { "The CSV contains too many rows." }
            row.clear()
        }

        while (index < csv.length) {
            val char = csv[index]
            if (quoted) {
                if (char == '"') {
                    if (index + 1 < csv.length && csv[index + 1] == '"') {
                        field.append('"')
                        index++
                    } else {
                        quoted = false
                        afterQuote = true
                    }
                } else {
                    field.append(char)
                }
            } else {
                when (char) {
                    '"' -> {
                        require(field.isEmpty() && !afterQuote) {
                            "CSV contains a quote in an unquoted field."
                        }
                        quoted = true
                    }
                    ',' -> finishField()
                    '\n' -> finishRow()
                    '\r' -> {
                        if (index + 1 < csv.length && csv[index + 1] == '\n') index++
                        finishRow()
                    }
                    else -> {
                        require(!afterQuote || char.isWhitespace()) {
                            "CSV contains unexpected data after a quoted field."
                        }
                        if (!afterQuote) field.append(char)
                    }
                }
            }
            index++
        }
        require(!quoted) { "CSV contains an unclosed quoted field." }
        if (field.isNotEmpty() || row.isNotEmpty() || afterQuote) finishRow()
        return rows
    }

    private fun Long.toCsvDate(): String =
        Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate().toString()

    private val SUBSCRIPTION_STATUSES =
        setOf("ACTIVE", "PLANNED", "PAUSED", "EXPIRED", "CANCELLED", "ARCHIVED")
}

data class CalendarExportEvent(
    val id: String,
    val serviceName: String,
    val dueDateEpochMillis: Long,
    val amountMinorUnits: Long,
    val currencyCode: String,
    val status: String,
    val decision: String?,
)

object IcsCalendarExporter {
    fun export(events: List<CalendarExportEvent>, zone: ZoneId, exportedAt: Instant): String {
        val lines = mutableListOf(
            "BEGIN:VCALENDAR",
            "VERSION:2.0",
            "PRODID:-//SubMan//Subscription Renewals//EN",
            "CALSCALE:GREGORIAN",
        )
        val timestamp = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'", Locale.ROOT)
            .withZone(java.time.ZoneOffset.UTC)
            .format(exportedAt)
        val dateFormatter = DateTimeFormatter.BASIC_ISO_DATE
        events.forEach { event ->
            val date = Instant.ofEpochMilli(event.dueDateEpochMillis).atZone(zone).toLocalDate()
            val details = if (event.decision == "DECIDE_LATER") {
                "Amount undecided"
            } else {
                "${event.currencyCode} ${event.amountMinorUnits / 100}.${(event.amountMinorUnits % 100)
                    .toString().padStart(2, '0')}"
            }
            lines += listOf(
                "BEGIN:VEVENT",
                "UID:${escapeIcs(event.id)}@subman.local",
                "DTSTAMP:$timestamp",
                "DTSTART;VALUE=DATE:${date.format(dateFormatter)}",
                "DTEND;VALUE=DATE:${date.plusDays(1).format(dateFormatter)}",
                "SUMMARY:${escapeIcs("${event.serviceName} renewal")}",
                "DESCRIPTION:${escapeIcs("$details · ${event.status.lowercase(Locale.ROOT)}")}",
                "END:VEVENT",
            )
        }
        lines += "END:VCALENDAR"
        return lines.joinToString("\r\n", postfix = "\r\n") { foldIcsLine(it) }
    }

    private fun escapeIcs(value: String): String =
        value.replace("\\", "\\\\")
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace("\n", "\\n")
            .replace(",", "\\,")
            .replace(";", "\\;")

    private fun foldIcsLine(line: String): String {
        val folded = StringBuilder()
        var column = 0
        var index = 0
        while (index < line.length) {
            val codePoint = line.codePointAt(index)
            val charCount = Character.charCount(codePoint)
            val value = String(Character.toChars(codePoint))
            val byteCount = value.toByteArray(StandardCharsets.UTF_8).size
            if (column + byteCount > 75) {
                folded.append("\r\n ")
                column = 1
            }
            folded.append(value)
            column += byteCount
            index += charCount
        }
        return folded.toString()
    }
}
