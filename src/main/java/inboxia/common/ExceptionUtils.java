package inboxia.common;

import java.io.PrintWriter;
import java.io.StringWriter;

public class ExceptionUtils {

    public static String toString(Exception e) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        e.printStackTrace(pw);
        return e.getMessage() + System.lineSeparator() + sw;
    }
}
