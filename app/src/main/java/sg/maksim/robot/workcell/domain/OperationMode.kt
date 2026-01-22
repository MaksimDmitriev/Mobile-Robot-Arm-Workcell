package sg.maksim.robot.workcell.domain

enum class OperationMode(val label: String, val description: String) {
    MANUAL("Manual", "Direct control"),
    AUTO("Auto", "Run programs"),
}
