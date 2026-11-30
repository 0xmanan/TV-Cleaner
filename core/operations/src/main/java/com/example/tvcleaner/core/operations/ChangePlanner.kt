package com.example.tvcleaner.core.operations

import com.example.tvcleaner.core.model.PackageAction
import com.example.tvcleaner.core.model.PackageItem

data class ChangePlanItem(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val isEnabled: Boolean,
    val requestedAction: PackageAction,
    val isProtected: Boolean,
    val warningNote: String? = null
)

data class ChangePlan(
    val items: List<ChangePlanItem>,
    val totalChangesCount: Int,
    val protectedCount: Int
)

object ChangePlanner {

    fun generateChangePlan(
        packages: List<PackageItem>,
        requestedActions: Map<String, PackageAction>
    ): ChangePlan {
        val planItems = mutableListOf<ChangePlanItem>()
        var changesCount = 0
        var protectedCount = 0

        for (pkg in packages) {
            val isProtected = SafetyPolicy.isProtected(pkg.packageName)
            // DEFAULT IS KEEP. IF NOT IN MAP, NO MUTATION.
            val reqAction = requestedActions[pkg.packageName] ?: PackageAction.KEEP

            if (isProtected) {
                protectedCount++
                if (reqAction == PackageAction.DISABLE) {
                    planItems.add(
                        ChangePlanItem(
                            packageName = pkg.packageName,
                            label = pkg.label,
                            isSystem = pkg.isSystem,
                            isEnabled = pkg.isEnabled,
                            requestedAction = PackageAction.PROTECTED,
                            isProtected = true,
                            warningNote = "CRITICAL: Protected system package cannot be disabled or modified!"
                        )
                    )
                }
                continue
            }

            // KEEP or UNKNOWN means DO NOTHING.
            // We only generate a plan item if we are actually making a change (Disabling an enabled app, or Enabling a disabled app)
            if (reqAction == PackageAction.KEEP || reqAction == PackageAction.UNKNOWN || reqAction == PackageAction.PROTECTED) {
                continue
            }

            if (reqAction == PackageAction.DISABLE && pkg.isEnabled) {
                changesCount++
                planItems.add(
                    ChangePlanItem(
                        packageName = pkg.packageName,
                        label = pkg.label,
                        isSystem = pkg.isSystem,
                        isEnabled = pkg.isEnabled,
                        requestedAction = PackageAction.DISABLE,
                        isProtected = false,
                        warningNote = if (pkg.isSystem) "System application will be disabled for user 0" else null
                    )
                )
            }
        }

        return ChangePlan(
            items = planItems,
            totalChangesCount = changesCount,
            protectedCount = protectedCount
        )
    }
}
