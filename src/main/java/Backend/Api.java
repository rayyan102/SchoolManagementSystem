package Backend;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** JSON, validation and formatting helpers shared by all API servlets. */
public final class Api {

    private Api() { }

    public static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private static final Pattern EMAIL =
            Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern TIME =
            Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");

    /** Error that is shown to the user with the given HTTP status. */
    public static class ApiException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        public final int status;

        public ApiException(int status, String message) {
            super(message);
            this.status = status;
        }
    }

    public static ApiException bad(String message) {
        return new ApiException(400, message);
    }

    // ---------- response ----------
    public static void write(HttpServletResponse resp, int status, Object body)
            throws IOException {
        resp.setStatus(status);
        resp.getWriter().write(GSON.toJson(body));
    }

    public static Map<String, Object> ok(String message) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("success", true);
        m.put("message", message);
        return m;
    }

    public static Map<String, Object> error(String message) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("success", false);
        m.put("message", message);
        m.put("error", message);
        return m;
    }

    // ---------- parameters ----------
    public static String str(HttpServletRequest r, String name) {
        String v = r.getParameter(name);
        if (v == null) {
            return null;
        }
        v = v.trim();
        return v.isEmpty() ? null : v;
    }

    public static String required(HttpServletRequest r, String name, String label) {
        String v = str(r, name);
        if (v == null) {
            throw bad(label + " is required.");
        }
        return v;
    }

    public static int intParam(HttpServletRequest r, String name, String label) {
        String v = required(r, name, label);
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            throw bad(label + " is not valid.");
        }
    }

    /** 0 when the parameter is missing or blank. */
    public static int optInt(HttpServletRequest r, String name) {
        String v = str(r, name);
        if (v == null) {
            return 0;
        }
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            throw bad("Invalid value for " + name + ".");
        }
    }

    public static LocalDate dateParam(HttpServletRequest r, String name, String label) {
        String v = required(r, name, label);
        try {
            return LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            throw bad(label + " is not a valid date.");
        }
    }

    public static LocalDate optDate(HttpServletRequest r, String name) {
        String v = str(r, name);
        if (v == null) {
            return null;
        }
        try {
            return LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            throw bad("Invalid date for " + name + ".");
        }
    }

    public static List<Map<String, Object>> jsonList(HttpServletRequest r, String name) {
        String v = required(r, name, "Entries");
        try {
            List<Map<String, Object>> list = GSON.fromJson(v,
                    new TypeToken<List<Map<String, Object>>>() { }.getType());
            if (list == null) {
                throw bad("Entries are required.");
            }
            return list;
        } catch (com.google.gson.JsonParseException e) {
            throw bad("Entries are not valid.");
        }
    }

    public static int num(Map<String, Object> m, String key) {
        Object v = m.get(key);
        if (v instanceof Number n) {
            return n.intValue();
        }
        if (v instanceof String s) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException e) {
                // fall through
            }
        }
        throw bad("Invalid value for " + key + ".");
    }

    public static String text(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v == null ? null : String.valueOf(v).trim();
    }

    // ---------- validation ----------
    public static String email(String value) {
        String e = value == null ? "" : value.trim().toLowerCase();
        if (!EMAIL.matcher(e).matches() || e.length() > 100) {
            throw bad("Please enter a valid email address.");
        }
        return e;
    }

    public static String password(String value) {
        if (value == null || value.length() < 6) {
            throw bad("Password must be at least 6 characters.");
        }
        if (value.length() > 100) {
            throw bad("Password is too long.");
        }
        return value;
    }

    public static String name(String value, String label, int max) {
        if (value == null || value.isBlank()) {
            throw bad(label + " is required.");
        }
        String v = value.trim();
        if (v.length() > max) {
            throw bad(label + " must be at most " + max + " characters.");
        }
        return v;
    }

    public static boolean validTime(String t) {
        return t != null && TIME.matcher(t).matches();
    }

    public static String status(String s) {
        if (s == null) {
            throw bad("Status is required.");
        }
        String v = s.trim().toUpperCase();
        if (!v.equals("P") && !v.equals("A") && !v.equals("L")) {
            throw bad("Attendance status must be P, A or L.");
        }
        return v;
    }

    // ---------- phone (column is NUMBER(20), so leading zero is not stored) ----------
    public static String phoneDigits(String value) {
        String digits = value == null ? "" : value.replaceAll("\\D", "");
        if (digits.length() < 10 || digits.length() > 15) {
            throw bad("Phone number must have 10 to 15 digits.");
        }
        return digits;
    }

    public static String phoneText(Object value) {
        if (value == null) {
            return "";
        }
        String digits = String.valueOf(value);
        if (digits.endsWith(".0")) {
            digits = digits.substring(0, digits.length() - 2);
        }
        return digits.length() == 10 ? "0" + digits : digits;
    }

    // ---------- grades ----------
    public static String grade(double obtained, double total) {
        double pct = total <= 0 ? 0 : obtained * 100.0 / total;
        if (pct >= 90) return "A+";
        if (pct >= 80) return "A";
        if (pct >= 70) return "B";
        if (pct >= 60) return "C";
        if (pct >= 50) return "D";
        return "F";
    }

    // ---------- database errors ----------
    public static String friendly(SQLException e) {
        switch (e.getErrorCode()) {
            case 1:     return "This record already exists.";
            case 2291:  return "A related record was not found.";
            case 2292:  return "This record is used by other records and cannot be removed.";
            case 12899: return "A value is too long.";
            case 1722:  return "A number is not valid.";
            case 1438:  return "A number is too large.";
            case 2290:  return "A value is not allowed.";
            default:
                String m = e.getMessage();
                if (m != null && m.contains("Database connection failed")) {
                    return "Database connection failed. Please try again.";
                }
                return "Database error. Please try again.";
        }
    }
}
