package app.morphe.patches.venice.pro

import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.morphe.patcher.util.returnLate

private val COMPATIBILITY_VENICE = Compatibility(
    name = "Venice AI",
    packageName = "com.ai.venice",
    targets = listOf(
        AppTarget(version = "1.17.25"),
        AppTarget(version = "1.17.27"),
    ),
)

private val TRUE_GETTERS = setOf(
    "isPro", "isPremium", "isPaid", "hasPro", "isProUser", "isProMember",
    "isSubscribed", "isActive", "hasActiveSubscription", "isProOnly",
    "requiresPro", "requiresSubscription", "isEntitled",
)

private val FALSE_GETTERS = setOf(
    "isLocked", "isProLocked", "isPaywalled", "showPaywall",
    "shouldShowPaywall", "requiresUpgrade", "isTrialExpired",
)

private val PRO_STRINGS = setOf(
    "getPlan", "getTier", "getPlanName", "getTierName", "getAccountType",
    "getSubscriptionTier", "getSubscriptionStatus", "getMembership", "getPlanId",
)

private val RELEVANT_CLASSES = setOf(
    "user", "profile", "account", "plan", "tier", "subscri",
    "member", "entitle", "revenuecat", "billing", "paywall", "premium", "model",
)

val unlockVeniceProPatch = patch(
    name = "Unlock Venice Pro",
    description = "Forces the account plan, entitlement and model lock getters to a paid state.",
) {
    compatibleWith(COMPATIBILITY_VENICE)

    execute {
        var hits = 0

        classDefForEach { classDef ->
            val type = classDef.type
            if (RELEVANT_CLASSES.none { type.contains(it, ignoreCase = true) }) return@classDefForEach

            val mutable = mutableClassDefBy(classDef)

            mutable.methods.forEach { method ->
                if (method.implementation == null) return@forEach
                if (method.parameterTypes.isNotEmpty()) return@forEach

                val name = method.name
                when {
                    method.returnType == "Z" && name in TRUE_GETTERS -> {
                        method.returnEarly(true)
                        hits++
                    }

                    method.returnType == "Z" && name in FALSE_GETTERS -> {
                        method.returnEarly(false)
                        hits++
                    }

                    method.returnType == "Ljava/lang/String;" && name in PRO_STRINGS -> {
                        method.returnLate("pro")
                        hits++
                    }
                }
            }
        }

        println("Unlock Venice Pro: forced $hits getter(s)")
        if (hits == 0) throw PatchException("No matching getters found")
    }
}
