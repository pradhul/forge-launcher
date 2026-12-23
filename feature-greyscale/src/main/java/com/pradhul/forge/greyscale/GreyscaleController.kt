package com.pradhul.forge.greyscale

import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.notification.Condition
import android.service.notification.ZenDeviceEffects
import androidx.annotation.RequiresApi

internal object GreyscaleController {
    private const val PREFS = "forge_greyscale"
    private const val KEY_RULE_ID = "rule_id"
    val CONDITION_ID: Uri = Uri.parse("condition://com.pradhul.forge.greyscale/toggle")

    fun snapshot(context: Context): GreyscaleLogic.Snapshot {
        val sdk = Build.VERSION.SDK_INT
        if (sdk < Greyscale.MIN_SDK) {
            return GreyscaleLogic.Snapshot(sdkInt = sdk, hasAccess = false)
        }
        val nm = manager(context)
        val hasAccess = runCatching { nm.isNotificationPolicyAccessGranted }.getOrDefault(false)
        if (!hasAccess) {
            return GreyscaleLogic.Snapshot(sdkInt = sdk, hasAccess = false)
        }
        val found = findRule(context, nm)
        if (found == null) {
            return GreyscaleLogic.Snapshot(sdkInt = sdk, hasAccess = true, ruleExists = false)
        }
        val active = nm.getAutomaticZenRuleState(found.first) == Condition.STATE_TRUE
        return GreyscaleLogic.Snapshot(
            sdkInt = sdk,
            hasAccess = true,
            ruleExists = true,
            ruleEnabled = found.second.isEnabled,
            ruleActive = active
        )
    }

    fun apply(context: Context, plan: GreyscaleLogic.Plan): GreyscaleLogic.Action {
        if (plan.action == GreyscaleLogic.Action.Unsupported ||
            plan.action == GreyscaleLogic.Action.NeedsAccess
        ) {
            return plan.action
        }
        if (Build.VERSION.SDK_INT < Greyscale.MIN_SDK) return GreyscaleLogic.Action.Unsupported
        val nm = manager(context)
        if (!nm.isNotificationPolicyAccessGranted) return GreyscaleLogic.Action.NeedsAccess
        return runCatching {
            when (plan.action) {
                GreyscaleLogic.Action.TurnOn -> {
                    val id = ensureRule(context, nm, plan)
                    if (plan.clearSnooze) {
                        nm.setAutomaticZenRuleState(id, condition(Condition.STATE_FALSE))
                    }
                    nm.setAutomaticZenRuleState(id, condition(Condition.STATE_TRUE))
                    GreyscaleLogic.Action.TurnOn
                }
                GreyscaleLogic.Action.TurnOff -> {
                    val id = findRule(context, nm)?.first ?: return@runCatching GreyscaleLogic.Action.TurnOff
                    nm.setAutomaticZenRuleState(id, condition(Condition.STATE_FALSE))
                    GreyscaleLogic.Action.TurnOff
                }
                else -> plan.action
            }
        }.getOrElse { GreyscaleLogic.Action.NeedsAccess }
    }

    fun toggle(context: Context): GreyscaleLogic.Action {
        val plan = GreyscaleLogic.plan(snapshot(context))
        return apply(context, plan)
    }

    fun accessSettingsIntent(context: Context): Intent {
        val detail = Intent("android.settings.NOTIFICATION_POLICY_ACCESS_DETAIL_SETTINGS")
            .putExtra("android.provider.extra.APP_PACKAGE", context.packageName)
            .setData(Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (detail.resolveActivity(context.packageManager) != null) {
            detail
        } else {
            Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    @RequiresApi(35)
    private fun ensureRule(
        context: Context,
        nm: NotificationManager,
        plan: GreyscaleLogic.Plan
    ): String {
        val existing = findRule(context, nm)
        if (existing != null) {
            if (plan.enableRule && !existing.second.isEnabled) {
                existing.second.isEnabled = true
                nm.updateAutomaticZenRule(existing.first, existing.second)
            }
            return existing.first
        }
        val id = nm.addAutomaticZenRule(buildRule())
            ?: throw IllegalStateException("addAutomaticZenRule returned null")
        prefs(context).edit().putString(KEY_RULE_ID, id).apply()
        return id
    }

    @RequiresApi(35)
    private fun buildRule(): AutomaticZenRule {
        val effects = ZenDeviceEffects.Builder()
            .setShouldDisplayGrayscale(true)
            .build()
        return AutomaticZenRule.Builder(Greyscale.LABEL, CONDITION_ID)
            .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
            .setDeviceEffects(effects)
            .setType(AutomaticZenRule.TYPE_OTHER)
            .setEnabled(true)
            .build()
    }

    @RequiresApi(35)
    private fun findRule(context: Context, nm: NotificationManager): Pair<String, AutomaticZenRule>? {
        val saved = prefs(context).getString(KEY_RULE_ID, null)
        if (saved != null) {
            val rule = runCatching { nm.getAutomaticZenRule(saved) }.getOrNull()
            if (rule != null) return saved to rule
        }
        val match = runCatching { nm.automaticZenRules }.getOrNull()
            ?.entries
            ?.firstOrNull { it.value.conditionId == CONDITION_ID }
            ?: return null
        prefs(context).edit().putString(KEY_RULE_ID, match.key).apply()
        return match.key to match.value
    }

    @RequiresApi(35)
    private fun condition(state: Int): Condition {
        val summary = if (state == Condition.STATE_TRUE) "on" else "off"
        return Condition(CONDITION_ID, summary, state, Condition.SOURCE_USER_ACTION)
    }

    private fun manager(context: Context): NotificationManager {
        return context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
