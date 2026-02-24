package sg.maksim.robot.workcell.lint

import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import org.jetbrains.uast.UCallExpression
import org.jetbrains.uast.UElement
import java.io.File

class RestrictedUsageDetector : Detector(), Detector.UastScanner {
    override fun getApplicableUastTypes(): List<Class<out UElement>> = listOf(UCallExpression::class.java)

    override fun createUastHandler(context: JavaContext): UElementHandler =
        object : UElementHandler() {
            override fun visitCallExpression(node: UCallExpression) {
                checkAndroidLogCall(context, node)
                checkViewModelScopeLaunchCall(context, node)
            }
        }

    private fun checkAndroidLogCall(
        context: JavaContext,
        node: UCallExpression,
    ) {
        val ownerQualifiedName = node.resolve()?.containingClass?.qualifiedName ?: return
        if (ownerQualifiedName != ANDROID_LOG_CLASS) return
        if (context.file.hasSuffix(APP_LOG_ALLOWED_FILE_SUFFIX)) return

        context.report(
            issue = ANDROID_LOG_RESTRICTION_ISSUE,
            scope = node,
            location = context.getLocation(node.methodIdentifier ?: node),
            message =
                "Calls to android.util.Log are only allowed in AppLog.kt. " +
                    "Use AppLog instead.",
        )
    }

    private fun checkViewModelScopeLaunchCall(
        context: JavaContext,
        node: UCallExpression,
    ) {
        if (node.methodName != LAUNCH_METHOD) return
        val receiverSource = node.receiver?.sourcePsi?.text ?: return
        if (receiverSource != VIEW_MODEL_SCOPE && !receiverSource.endsWith(".$VIEW_MODEL_SCOPE")) return
        if (context.file.hasSuffix(GLOBAL_HANDLER_ALLOWED_FILE_SUFFIX)) return

        context.report(
            issue = VIEW_MODEL_SCOPE_LAUNCH_RESTRICTION_ISSUE,
            scope = node,
            location = context.getLocation(node.methodIdentifier ?: node),
            message =
                "viewModelScope.launch is only allowed in GlobalCoroutineExceptionHandler.kt. " +
                    "Use safeLaunch instead.",
        )
    }

    private fun File.hasSuffix(suffix: String): Boolean = path.replace('\\', '/').endsWith(suffix)

    companion object {
        private const val VIEW_MODEL_SCOPE = "viewModelScope"
        private const val LAUNCH_METHOD = "launch"
        private const val ANDROID_LOG_CLASS = "android.util.Log"
        private const val APP_LOG_ALLOWED_FILE_SUFFIX =
            "/app/src/main/java/sg/maksim/robot/workcell/util/AppLog.kt"
        private const val GLOBAL_HANDLER_ALLOWED_FILE_SUFFIX =
            "/app/src/main/java/sg/maksim/robot/workcell/util/GlobalCoroutineExceptionHandler.kt"

        val ANDROID_LOG_RESTRICTION_ISSUE: Issue =
            Issue.create(
                id = "AndroidLogRestrictedToAppLog",
                briefDescription = "Restrict android.util.Log usage to AppLog",
                explanation =
                    "Direct calls to android.util.Log are restricted to AppLog.kt so " +
                        "logging behavior stays centralized and release-safe.",
                category = Category.CORRECTNESS,
                priority = 8,
                severity = Severity.ERROR,
                implementation = Implementation(RestrictedUsageDetector::class.java, Scope.JAVA_FILE_SCOPE),
            )

        val VIEW_MODEL_SCOPE_LAUNCH_RESTRICTION_ISSUE: Issue =
            Issue.create(
                id = "ViewModelScopeLaunchRestricted",
                briefDescription = "Restrict direct viewModelScope.launch usage",
                explanation =
                    "Direct viewModelScope.launch calls are restricted to " +
                        "GlobalCoroutineExceptionHandler.kt so coroutine exception handling is always applied.",
                category = Category.CORRECTNESS,
                priority = 8,
                severity = Severity.ERROR,
                implementation = Implementation(RestrictedUsageDetector::class.java, Scope.JAVA_FILE_SCOPE),
            )
    }
}
