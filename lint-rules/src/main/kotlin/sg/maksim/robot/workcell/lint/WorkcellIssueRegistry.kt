package sg.maksim.robot.workcell.lint

import com.android.tools.lint.client.api.IssueRegistry
import com.android.tools.lint.client.api.Vendor
import com.android.tools.lint.detector.api.CURRENT_API
import com.android.tools.lint.detector.api.Issue

class WorkcellIssueRegistry : IssueRegistry() {
    override val issues: List<Issue> =
        listOf(
            RestrictedUsageDetector.ANDROID_LOG_RESTRICTION_ISSUE,
            RestrictedUsageDetector.VIEW_MODEL_SCOPE_LAUNCH_RESTRICTION_ISSUE,
        )

    override val api: Int = CURRENT_API

    override val vendor: Vendor =
        Vendor(
            vendorName = "Robot Arm Workcell",
            contact = "maksim",
            feedbackUrl = "https://github.com/maksimandpreeti/Project-1-Robot-Arm-Workcell",
        )
}
