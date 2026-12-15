package cars;

/** Author details shown in the window title, the status bar and the About dialog. */
public final class AppInfo {

    public static final String STUDENT_NAME = "Lyuben Kulishev";
    public static final String FACULTY_NUMBER = "24180042";

    private AppInfo() {
    }

    /** e.g. "Lyuben Kulishev | Faculty No. 24180042" */
    public static String studentLabel() {
        return STUDENT_NAME + "  |  Faculty No. " + FACULTY_NUMBER;
    }
}
